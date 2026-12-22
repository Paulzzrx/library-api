package io.github.paulzzrx.libraryapi.dto;

import io.github.paulzzrx.libraryapi.model.Book;

/** What the API returns for a book. */
public record BookResponse(
        Long id,
        String title,
        String author,
        String isbn,
        Integer year,
        int totalCopies,
        int availableCopies) {

    public static BookResponse from(Book book) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getIsbn(),
                book.getPublicationYear(),
                book.getTotalCopies(),
                book.getAvailableCopies());
    }
}
