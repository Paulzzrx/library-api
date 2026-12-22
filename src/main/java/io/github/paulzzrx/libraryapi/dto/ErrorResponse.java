package io.github.paulzzrx.libraryapi.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Standard error body returned by GlobalExceptionHandler. */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        List<String> details) {
}
