package io.github.paulzzrx.libraryapi.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Data the client sends to create or update a book. */
public record BookRequest(
        @NotBlank(message = "title is required")
        @Size(max = 200, message = "title must have at most 200 characters")
        String title,

        @NotBlank(message = "author is required")
        @Size(max = 150, message = "author must have at most 150 characters")
        String author,

        @NotBlank(message = "isbn is required")
        @Size(min = 10, max = 20, message = "isbn must have between 10 and 20 characters")
        String isbn,

        @Min(value = 1000, message = "year must be a valid year")
        @Max(value = 2100, message = "year must be a valid year")
        Integer year,

        @NotNull(message = "totalCopies is required")
        @Min(value = 1, message = "totalCopies must be at least 1")
        Integer totalCopies) {
}
