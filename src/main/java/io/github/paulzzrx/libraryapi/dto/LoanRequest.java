package io.github.paulzzrx.libraryapi.dto;

import jakarta.validation.constraints.NotNull;

/** Data the client sends to borrow a book. */
public record LoanRequest(
        @NotNull(message = "bookId is required")
        Long bookId,

        @NotNull(message = "memberId is required")
        Long memberId) {
}
