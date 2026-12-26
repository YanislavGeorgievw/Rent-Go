package bg.rentgo.common;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/** Пази качените снимки в папка извън Git. */
@Component
public class FileStorage {

    private static final long MAX_PIXELS = 50_000_000;

    public record StoredImage(String fileName, String contentType) {
    }

    private final Path folder;

    public FileStorage(@Value("${rentgo.uploads}") String folder) {
        this.folder = Path.of(folder).toAbsolutePath().normalize();
    }

    // Проверява истинското съдържание и записва снимката с генерирано име.
    public StoredImage saveImage(MultipartFile file) {
        try {
            byte[] content = file.getBytes();
            String format = readFormat(content);
            boolean png = "png".equalsIgnoreCase(format);
            if (!png && !"jpeg".equalsIgnoreCase(format)) {
                throw ApiException.invalid("file", "Качете снимка във формат JPEG или PNG.");
            }
            String name = UUID.randomUUID() + (png ? ".png" : ".jpg");
            Files.createDirectories(folder);
            Files.write(folder.resolve(name), content);
            return new StoredImage(name, png ? "image/png" : "image/jpeg");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Чете файл по името, записано в базата.
    public byte[] read(String fileName) {
        try {
            return Files.readAllBytes(folder.resolve(fileName));
        } catch (IOException e) {
            throw ApiException.notFound("Файлът не е намерен.");
        }
    }

    // Изтрива файл, ако съществува.
    public void delete(String fileName) {
        try {
            Files.deleteIfExists(folder.resolve(fileName));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Разпознава формата по съдържанието, а не по името на файла.
    private String readFormat(byte[] content) throws IOException {
        try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                return "";
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    throw ApiException.invalid("file", "Снимката е с твърде голяма резолюция.");
                }
                return reader.getFormatName();
            } catch (IOException | IllegalArgumentException e) {
                return "";
            } finally {
                reader.dispose();
            }
        }
    }
}
