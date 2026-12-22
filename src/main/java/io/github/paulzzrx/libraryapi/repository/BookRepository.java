package io.github.paulzzrx.libraryapi.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import io.github.paulzzrx.libraryapi.model.Book;

public interface BookRepository extends JpaRepository<Book, Long> {

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);
}
