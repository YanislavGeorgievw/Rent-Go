package bg.rentgo.ai.damage;

import bg.rentgo.ai.damage.DamagePhoto.Status;
import bg.rentgo.common.ApiException;
import bg.rentgo.common.FileStorage;
import bg.rentgo.rentals.RentalService;
import bg.rentgo.rentals.RentalStatus;
import jakarta.annotation.PreDestroy;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class DamageService {

    private static final Logger log = LogManager.getLogger(DamageService.class);
    private static final int MAX_PHOTOS = 10;

    private final DamagePhotoRepository photos;
    private final DamageDetector detector;
    private final RentalService rentals;
    private final FileStorage storage;
    private final TransactionTemplate transaction;
    private final Clock clock;
    // Снимките се анализират една по една, за да не се претовари компютърът.
    private final ExecutorService worker = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("damage-", 0).daemon().factory());

    public record SuggestionView(Long id, String part, String description, DamageSuggestion.Status status) {
    }

    public record PhotoView(Long id, Status status, List<SuggestionView> suggestions) {
    }

    public record PhotoList(boolean detectorEnabled, List<PhotoView> photos) {
    }

    @EventListener(ApplicationReadyEvent.class)
    void failUnfinished() {
        photos.failUnfinished();
    }

    @PreDestroy
    void stop() {
        worker.shutdownNow();
    }

    // Връща снимките към отдаване заедно с предположенията.
    public PhotoList list(Long rentalId) {
        rentals.get(rentalId);
        return new PhotoList(detector.isEnabled(), photos.findByRentalIdOrderById(rentalId).stream()
                .map(DamageService::view).toList());
    }

    // Записва снимката и започва анализа във фонов режим.
    public void upload(Long rentalId, MultipartFile file) {
        if (rentals.get(rentalId).getStatus() != RentalStatus.ACTIVE) {
            throw ApiException.conflict("Наемът вече е приключен.");
        }
        if (photos.countByRentalId(rentalId) >= MAX_PHOTOS) {
            throw ApiException.conflict("Може да добавите най-много " + MAX_PHOTOS + " снимки.");
        }
        var stored = storage.saveImage(file);
        DamagePhoto photo = new DamagePhoto();
        photo.setRentalId(rentalId);
        photo.setFileName(stored.fileName());
        photo.setContentType(stored.contentType());
        photo.setCreatedAt(clock.instant());
        photo.setStatus(detector.isEnabled() ? Status.PENDING : Status.DONE);
        Long id = photos.save(photo).getId();
        if (detector.isEnabled()) {
            worker.execute(() -> analyse(id, stored.fileName()));
        }
    }

    // Чете снимка само ако отдаването е на собствената фирма.
    public DamagePhoto photo(Long rentalId, Long photoId) {
        rentals.get(rentalId);
        return photos.findById(photoId).filter(p -> p.getRentalId().equals(rentalId))
                .orElseThrow(() -> ApiException.notFound("Снимката не е намерена."));
    }

    public byte[] content(DamagePhoto photo) {
        return storage.read(photo.getFileName());
    }

    // Записва решението на оператора за едно предположение.
    public void decide(Long suggestionId, boolean confirmed) {
        transaction.executeWithoutResult(t -> {
            DamageSuggestion s = photos.findSuggestion(suggestionId)
                    .orElseThrow(() -> ApiException.notFound("Предположението не е намерено."));
            rentals.get(s.getPhoto().getRentalId());
            s.setStatus(confirmed ? DamageSuggestion.Status.CONFIRMED : DamageSuggestion.Status.REJECTED);
        });
    }

    // Грешка в модела не пречи на връщането на автомобила.
    private void analyse(Long photoId, String fileName) {
        try {
            var findings = detector.detect(storage.read(fileName));
            transaction.executeWithoutResult(t -> {
                DamagePhoto photo = photos.findById(photoId).orElseThrow();
                for (var f : findings) {
                    DamageSuggestion s = new DamageSuggestion();
                    s.setPhoto(photo);
                    s.setPart(f.part());
                    s.setDescription(f.description());
                    photo.getSuggestions().add(s);
                }
                photo.setStatus(Status.DONE);
            });
            log.info("Снимка {}: {} възможни щети", photoId, findings.size());
        } catch (RuntimeException e) {
            log.warn("Анализът на снимка {} не успя: {}", photoId, e.getMessage());
            transaction.executeWithoutResult(t -> photos.findById(photoId).ifPresent(p -> p.setStatus(Status.FAILED)));
        }
    }

    private static PhotoView view(DamagePhoto p) {
        return new PhotoView(p.getId(), p.getStatus(), p.getSuggestions().stream()
                .map(s -> new SuggestionView(s.getId(), s.getPart(), s.getDescription(), s.getStatus())).toList());
    }
}
