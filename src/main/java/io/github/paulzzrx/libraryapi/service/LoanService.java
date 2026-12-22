package io.github.paulzzrx.libraryapi.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

/** All loan business rules live here. */
@Service
public class LoanService {

    public static final int LOAN_PERIOD_DAYS = 14;
    public static final int MAX_ACTIVE_LOANS_PER_MEMBER = 3;
    public static final BigDecimal LATE_FEE_PER_DAY = new BigDecimal("1.00");

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final Clock clock;

    public LoanService(LoanRepository loanRepository, BookRepository bookRepository,
                       MemberRepository memberRepository, Clock clock) {
        this.loanRepository = loanRepository;
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
        this.clock = clock;
    }

    @Transactional
    public LoanResponse borrow(LoanRequest request) {
        Book book = bookRepository.findById(request.bookId())
                .orElseThrow(() -> new ResourceNotFoundException("Book " + request.bookId() + " not found"));
        Member member = memberRepository.findById(request.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member " + request.memberId() + " not found"));

        // Rule 1: there must be a copy available
        if (book.getAvailableCopies() <= 0) {
            throw new BusinessRuleException("No copies of '" + book.getTitle() + "' are available");
        }

        // Rule 2: a member can have at most 3 active loans
        long activeLoans = loanRepository.countByMemberIdAndReturnDateIsNull(member.getId());
        if (activeLoans >= MAX_ACTIVE_LOANS_PER_MEMBER) {
            throw new BusinessRuleException("Member already has " + MAX_ACTIVE_LOANS_PER_MEMBER + " active loans");
        }

        // Rule 3: due date is 14 days after the loan date
        LocalDate today = today();
        Loan loan = new Loan(book, member, today, today.plusDays(LOAN_PERIOD_DAYS));

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookRepository.save(book);

        return LoanResponse.from(loanRepository.save(loan), today);
    }

    @Transactional
    public LoanResponse returnBook(Long loanId) {
        Loan loan = getLoan(loanId);
        if (loan.isReturned()) {
            throw new BusinessRuleException("Loan " + loanId + " was already returned");
        }

        LocalDate today = today();
        loan.setReturnDate(today);
        // Rule 4: R$ 1,00 for each day after the due date
        loan.setLateFee(calculateLateFee(loan.getDueDate(), today));

        Book book = loan.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookRepository.save(book);

        return LoanResponse.from(loanRepository.save(loan), today);
    }

    /** Zero when returned on time, otherwise LATE_FEE_PER_DAY x days late. */
    public BigDecimal calculateLateFee(LocalDate dueDate, LocalDate returnDate) {
        long daysLate = ChronoUnit.DAYS.between(dueDate, returnDate);
        if (daysLate <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return LATE_FEE_PER_DAY.multiply(BigDecimal.valueOf(daysLate));
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> findAll() {
        LocalDate today = today();
        return loanRepository.findAll().stream()
                .map(loan -> LoanResponse.from(loan, today))
                .toList();
    }

    @Transactional(readOnly = true)
    public LoanResponse findById(Long id) {
        return LoanResponse.from(getLoan(id), today());
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> findActive() {
        LocalDate today = today();
        return loanRepository.findByReturnDateIsNullOrderByDueDateAsc().stream()
                .map(loan -> LoanResponse.from(loan, today))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> findOverdue() {
        LocalDate today = today();
        return loanRepository.findByReturnDateIsNullAndDueDateBeforeOrderByDueDateAsc(today).stream()
                .map(loan -> LoanResponse.from(loan, today))
                .toList();
    }

    private Loan getLoan(Long id) {
        return loanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan " + id + " not found"));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
