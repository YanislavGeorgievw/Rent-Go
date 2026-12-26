package bg.rentgo.ai.damage;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class DamageController {

    private final DamageService service;

    public record Decision(boolean confirmed) {
    }

    @GetMapping("/rentals/{rentalId}/photos")
    public DamageService.PhotoList list(@PathVariable Long rentalId) {
        return service.list(rentalId);
    }

    @PostMapping("/rentals/{rentalId}/photos")
    @ResponseStatus(HttpStatus.CREATED)
    public void upload(@PathVariable Long rentalId, @RequestParam MultipartFile file) {
        service.upload(rentalId, file);
    }

    @GetMapping("/rentals/{rentalId}/photos/{photoId}")
    public ResponseEntity<byte[]> photo(@PathVariable Long rentalId, @PathVariable Long photoId) {
        var photo = service.photo(rentalId, photoId);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate()).body(service.content(photo));
    }

    @PostMapping("/damage-suggestions/{id}/decision")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decide(@PathVariable Long id, @RequestBody Decision decision) {
        service.decide(id, decision.confirmed());
    }
}
