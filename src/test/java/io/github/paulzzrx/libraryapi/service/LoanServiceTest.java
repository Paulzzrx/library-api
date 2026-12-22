package io.github.paulzzrx.libraryapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import io.github.paulzzrx.libraryapi.dto.LoanRequest;
import io.github.paulzzrx.libraryapi.dto.LoanResponse;
import io.github.paulzzrx.libraryapi.exception.BusinessRuleException;
import io.github.paulzzrx.libraryapi.exception.ResourceNotFoundException;
import io.github.paulzzrx.libraryapi.model.Book;
import io.github.paulzzrx.libraryapi.model.Loan;
import io.github.paulzzrx.libraryapi.model.Member;
import io.github.paulzzrx.libraryapi.repository.BookRepository;
import io.github.paulzzrx.libraryapi.repository.LoanRepository;
import io.github.paulzzrx.libraryapi.repository.MemberRepository;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 20);

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private MemberRepository memberRepository;

    private LoanService loanService;

    private Book book;
    private Member member;

    @BeforeEach
    void setUp() {
        // A fixed clock makes "today" always 2026-03-20 in these tests.
        Clock fixedClock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault());
        loanService = new LoanService(loanRepository, bookRepository, memberRepository, fixedClock);

        book = new Book("Clean Code", "Robert C. Martin", "9780132350884", 2008, 2);
        book.setId(1L);
        member = new Member("Ana Souza", "ana@example.com");
        member.setId(10L);
    }

    @Test
    void borrowCreatesLoanDueIn14DaysAndDecreasesAvailableCopies() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(memberRepository.findById(10L)).thenReturn(Optional.of(member));
        when(loanRepository.countByMemberIdAndReturnDateIsNull(10L)).thenReturn(0L);
        when(loanRepository.save(any(Loan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LoanResponse response = loanService.borrow(new LoanRequest(1L, 10L));

        assertThat(response.loanDate()).isEqualTo(TODAY);
        assertThat(response.dueDate()).isEqualTo(TODAY.plusDays(14));
        assertThat(response.status()).isEqualTo("ACTIVE");
        assertThat(book.getAvailableCopies()).isEqualTo(1);
    }

    @Test
    void borrowFailsWhenNoCopiesAreAvailable() {
        book.setAvailableCopies(0);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(memberRepository.findById(10L)).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> loanService.borrow(new LoanRequest(1L, 10L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("No copies");
        verify(loanRepository, never()).save(any());
    }

    @Test
    void borrowFailsWhenMemberAlreadyHasThreeActiveLoans() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(memberRepository.findById(10L)).thenReturn(Optional.of(member));
        when(loanRepository.countByMemberIdAndReturnDateIsNull(10L)).thenReturn(3L);

        assertThatThrownBy(() -> loanService.borrow(new LoanRequest(1L, 10L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("3 active loans");
        assertThat(book.getAvailableCopies()).isEqualTo(2);
    }

    @Test
    void borrowFailsWhenBookDoesNotExist() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> loanService.borrow(new LoanRequest(99L, 10L)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Book 99 not found");
    }

    @Test
    void borrowFailsWhenMemberDoesNotExist() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(memberRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> loanService.borrow(new LoanRequest(1L, 99L)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Member 99 not found");
    }

    @Test
    void returnOnTimeHasNoLateFeeAndGivesTheCopyBack() {
        book.setAvailableCopies(1);
        Loan loan = loanWithDueDate(TODAY.plusDays(2));
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loan));
        when(loanRepository.save(any(Loan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LoanResponse response = loanService.returnBook(5L);

        assertThat(response.status()).isEqualTo("RETURNED");
        assertThat(response.returnDate()).isEqualTo(TODAY);
        assertThat(response.lateFee()).isEqualByComparingTo("0.00");
        assertThat(book.getAvailableCopies()).isEqualTo(2);
    }

    @Test
    void returnFiveDaysLateChargesFiveReais() {
        Loan loan = loanWithDueDate(TODAY.minusDays(5));
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loan));
        when(loanRepository.save(any(Loan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LoanResponse response = loanService.returnBook(5L);

        assertThat(response.lateFee()).isEqualByComparingTo("5.00");
    }

    @Test
    void returnFailsWhenLoanWasAlreadyReturned() {
        Loan loan = loanWithDueDate(TODAY);
        loan.setReturnDate(TODAY.minusDays(1));
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loan));

        assertThatThrownBy(() -> loanService.returnBook(5L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already returned");
    }

    @Test
    void lateFeeIsZeroOnDueDateAndOneRealPerDayAfter() {
        LocalDate due = LocalDate.of(2026, 1, 10);

        assertThat(loanService.calculateLateFee(due, due)).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(loanService.calculateLateFee(due, due.minusDays(3))).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(loanService.calculateLateFee(due, due.plusDays(1))).isEqualByComparingTo("1.00");
        assertThat(loanService.calculateLateFee(due, due.plusDays(12))).isEqualByComparingTo("12.00");
    }

    @Test
    void findOverdueSearchesLoansDueBeforeToday() {
        Loan overdue = loanWithDueDate(TODAY.minusDays(1));
        when(loanRepository.findByReturnDateIsNullAndDueDateBeforeOrderByDueDateAsc(TODAY))
                .thenReturn(List.of(overdue));

        List<LoanResponse> result = loanService.findOverdue();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).status()).isEqualTo("OVERDUE");
    }

    private Loan loanWithDueDate(LocalDate dueDate) {
        Loan loan = new Loan(book, member, dueDate.minusDays(14), dueDate);
        loan.setId(5L);
        return loan;
    }
}
