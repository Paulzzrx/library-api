package io.github.paulzzrx.libraryapi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Starts the whole application with the H2 database and the data.sql seed.
 * Seed: book 3 "Effective Java" (2 copies), book 4 "Dom Casmurro" (1 copy),
 * member 3 Carla (no loans), loan 2 is overdue by 6 days.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class LoanFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void borrowAndReturnABook() throws Exception {
        mockMvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\": 3, \"memberId\": 3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.bookTitle").value("Effective Java"));

        mockMvc.perform(get("/api/books/3"))
                .andExpect(jsonPath("$.availableCopies").value(1));

        // Loan 3 is the one we just created (the seed has loans 1 and 2)
        mockMvc.perform(post("/api/loans/3/return"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.lateFee").value(0));

        mockMvc.perform(get("/api/books/3"))
                .andExpect(jsonPath("$.availableCopies").value(2));
    }

    @Test
    void returningAnOverdueLoanShowsTheLateFee() throws Exception {
        mockMvc.perform(get("/api/loans/overdue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(2));

        mockMvc.perform(post("/api/loans/2/return"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lateFee").value(6.0));
    }

    @Test
    void borrowingTheLastCopyTwiceReturns409() throws Exception {
        String body = "{\"bookId\": 4, \"memberId\": 3}";

        mockMvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No copies of 'Dom Casmurro' are available"));
    }

    @Test
    void creatingAMemberWithDuplicateEmailReturns409() throws Exception {
        String body = "{\"name\": \"Another Ana\", \"email\": \"ana.souza@example.com\"}";

        mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }
}
