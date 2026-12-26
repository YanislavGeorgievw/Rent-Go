package bg.rentgo.common;

import java.util.Map;

/** Единен формат за всички грешки на API. */
public record ApiError(int status, String message, Map<String, String> fields) {
}
