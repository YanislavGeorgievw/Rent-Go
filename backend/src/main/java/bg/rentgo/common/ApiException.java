package bg.rentgo.common;

import java.util.Map;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Очаквана грешка, чието съобщение се показва на потребителя. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final Map<String, String> fields;

    public ApiException(HttpStatus status, String message, Map<String, String> fields) {
        super(message);
        this.status = status;
        this.fields = fields;
    }

    // Записът липсва или принадлежи на друга фирма.
    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, message, Map.of());
    }

    // Операцията противоречи на текущото състояние.
    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message, Map.of());
    }

    // Стойността на конкретно поле вече се използва.
    public static ApiException conflict(String field, String message) {
        return new ApiException(HttpStatus.CONFLICT, message, Map.of(field, message));
    }

    // Стойността на конкретно поле е невалидна.
    public static ApiException invalid(String field, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message, Map.of(field, message));
    }
}
