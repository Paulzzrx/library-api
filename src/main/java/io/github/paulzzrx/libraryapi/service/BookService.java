package io.github.paulzzrx.libraryapi.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.paulzzrx.libraryapi.dto.BookRequest;
import io.github.paulzzrx.libraryapi.dto.BookResponse;
import io.github.paulzzrx.libraryapi.exception.BusinessRuleException;
import io.github.paulzzrx.libraryapi.exception.ResourceNotFoundException;
import io.github.paulzzrx.libraryapi.model.Book;
import io.github.paulzzrx.libraryapi.repository.BookRepository;
import io.github.paulzzrx.libraryapi.repository.LoanRepository;

@Service
public class BookService {

    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;

    public BookService(BookRepository bookRepository, LoanRepository loanRepository) {
        this.bookRepository = bookRepository;
        this.loanRepository = loanRepository;
    }

    @Transactional(readOnly = true)
    public List<BookResponse> findAll() {
        return bookRepository.findAll().stream()
                .map(BookResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookResponse findById(Long id) {
        return BookResponse.from(getBook(id));
    }

    @Transactional
    public BookResponse create(BookRequest request) {
        if (bookRepository.existsByIsbn(request.isbn())) {
            throw new BusinessRuleException("A book with ISBN " + request.isbn() + " already exists");
        }

        Book book = new Book(request.title(), request.author(), request.isbn(),
                request.year(), request.totalCopies());
        return BookResponse.from(bookRepository.save(book));
    }

    @Transactional
    public BookResponse update(Long id, BookRequest request) {
        Book book = getBook(id);

        if (bookRepository.existsByIsbnAndIdNot(request.isbn(), id)) {
            throw new BusinessRuleException("A book with ISBN " + request.isbn() + " already exists");
        }

        // Copies that are out on loan cannot disappear.
        int borrowed = book.getBorrowedCopies();
        if (request.totalCopies() < borrowed) {
            throw new BusinessRuleException("totalCopies cannot be lower than the "
                    + borrowed + " copies currently on loan");
        }

        book.setTitle(request.title());
        book.setAuthor(request.author());
        book.setIsbn(request.isbn());
        book.setPublicationYear(request.year());
        book.setTotalCopies(request.totalCopies());
        book.setAvailableCopies(request.totalCopies() - borrowed);
        return BookResponse.from(bookRepository.save(book));
    }

    @Transactional
    public void delete(Long id) {
        Book book = getBook(id);
        if (loanRepository.existsByBookId(id)) {
            throw new BusinessRuleException("Book has loan history and cannot be deleted");
        }
        bookRepository.delete(book);
    }

    private Book getBook(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book " + id + " not found"));
    }
}
