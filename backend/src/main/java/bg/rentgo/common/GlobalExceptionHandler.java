package bg.rentgo.common;

import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Превръща изключенията в единния формат за грешки. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LogManager.getLogger(GlobalExceptionHandler.class);

    // Очаквани грешки от бизнес логиката.
    @ExceptionHandler(ApiException.class)
    ResponseEntity<Object> handleApi(ApiException e) {
        return body(e.getStatus(), e.getMessage(), e.getFields());
    }

    // Нарушено ограничение в базата, което не е хванато по-рано.
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Object> handleIntegrity(DataIntegrityViolationException e) {
        log.warn("Нарушено ограничение в базата: {}", e.getMostSpecificCause().getMessage());
        return body(HttpStatus.CONFLICT, "Записът противоречи на вече съществуващи данни.", Map.of());
    }

    // Грешките за достъп се обработват от Spring Security.
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    void handleSecurity(RuntimeException e) {
        throw e;
    }

    // Неочаквана грешка: подробностите остават само в журнала.
    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception e) {
        log.error("Неочаквана грешка", e);
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "Възникна неочаквана грешка. Опитайте отново.", Map.of());
    }

    // Невалидни полета в заявката.
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return body(HttpStatus.BAD_REQUEST, "Проверете маркираните полета.", fields);
    }

    // Всички останали стандартни грешки на Spring MVC.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String message = switch (status.value()) {
            case 404 -> "Адресът не съществува.";
            case 405 -> "Методът не се поддържа.";
            case 413 -> "Файлът е твърде голям. Максималният размер е 5 MB.";
            default -> "Заявката е невалидна.";
        };
        return body(status, message, Map.of());
    }

    // Създава отговор в единния формат.
    private ResponseEntity<Object> body(HttpStatusCode status, String message, Map<String, String> fields) {
        return ResponseEntity.status(status).body(new ApiError(status.value(), message, fields));
    }
}
