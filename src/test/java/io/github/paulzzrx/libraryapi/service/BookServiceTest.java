package io.github.paulzzrx.libraryapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import io.github.paulzzrx.libraryapi.dto.BookRequest;
import io.github.paulzzrx.libraryapi.dto.BookResponse;
import io.github.paulzzrx.libraryapi.exception.BusinessRuleException;
import io.github.paulzzrx.libraryapi.model.Book;
import io.github.paulzzrx.libraryapi.repository.BookRepository;
import io.github.paulzzrx.libraryapi.repository.LoanRepository;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private LoanRepository loanRepository;

    @InjectMocks
    private BookService bookService;

    @Test
    void createStartsWithAllCopiesAvailable() {
        BookRequest request = new BookRequest("Effective Java", "Joshua Bloch", "9780134685991", 2018, 4);
        when(bookRepository.existsByIsbn("9780134685991")).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookResponse response = bookService.create(request);

        assertThat(response.totalCopies()).isEqualTo(4);
        assertThat(response.availableCopies()).isEqualTo(4);
    }

    @Test
    void createFailsWhenIsbnAlreadyExists() {
        BookRequest request = new BookRequest("Effective Java", "Joshua Bloch", "9780134685991", 2018, 4);
        when(bookRepository.existsByIsbn("9780134685991")).thenReturn(true);

        assertThatThrownBy(() -> bookService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already exists");
        verify(bookRepository, never()).save(any());
    }

    @Test
    void updateCannotSetTotalCopiesBelowCopiesOnLoan() {
        Book book = new Book("Clean Code", "Robert C. Martin", "9780132350884", 2008, 3);
        book.setId(1L);
        book.setAvailableCopies(1); // 2 copies are on loan
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(bookRepository.existsByIsbnAndIdNot("9780132350884", 1L)).thenReturn(false);

        BookRequest request = new BookRequest("Clean Code", "Robert C. Martin", "9780132350884", 2008, 1);

        assertThatThrownBy(() -> bookService.update(1L, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("2 copies currently on loan");
    }
}
