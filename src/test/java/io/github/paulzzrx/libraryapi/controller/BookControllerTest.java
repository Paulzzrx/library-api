package io.github.paulzzrx.libraryapi.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import io.github.paulzzrx.libraryapi.dto.BookRequest;
import io.github.paulzzrx.libraryapi.dto.BookResponse;
import io.github.paulzzrx.libraryapi.exception.BusinessRuleException;
import io.github.paulzzrx.libraryapi.exception.ResourceNotFoundException;
import io.github.paulzzrx.libraryapi.service.BookService;

/** Loads only the web layer; the service is replaced by a Mockito mock. */
@WebMvcTest(BookController.class)
class BookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookService bookService;

    private static final String VALID_BOOK = """
            {"title": "Clean Code", "author": "Robert C. Martin",
             "isbn": "9780132350884", "year": 2008, "totalCopies": 2}
            """;

    @Test
    void createReturns201WithLocationHeader() throws Exception {
        BookResponse created = new BookResponse(7L, "Clean Code", "Robert C. Martin",
                "9780132350884", 2008, 2, 2);
        when(bookService.create(any(BookRequest.class))).thenReturn(created);

        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(VALID_BOOK))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/books/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.availableCopies").value(2));
    }

    @Test
    void createWithInvalidBodyReturns400WithFieldErrors() throws Exception {
        String invalid = """
                {"title": "", "author": "Someone", "isbn": "123", "totalCopies": 0}
                """;

        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details.length()").value(3));
    }

    @Test
    void createWithDuplicateIsbnReturns409() throws Exception {
        when(bookService.create(any(BookRequest.class)))
                .thenThrow(new BusinessRuleException("A book with ISBN 9780132350884 already exists"));

        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(VALID_BOOK))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getUnknownBookReturns404() throws Exception {
        when(bookService.findById(99L)).thenThrow(new ResourceNotFoundException("Book 99 not found"));

        mockMvc.perform(get("/api/books/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Book 99 not found"));
    }
}
