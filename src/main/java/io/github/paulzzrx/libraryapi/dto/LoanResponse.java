package io.github.paulzzrx.libraryapi.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import io.github.paulzzrx.libraryapi.model.Loan;

/** What the API returns for a loan. Status is ACTIVE, OVERDUE or RETURNED. */
public record LoanResponse(
        Long id,
        Long bookId,
        String bookTitle,
        Long memberId,
        String memberName,
        LocalDate loanDate,
        LocalDate dueDate,
        LocalDate returnDate,
        String status,
        BigDecimal lateFee) {

    public static LoanResponse from(Loan loan, LocalDate today) {
        String status;
        if (loan.isReturned()) {
            status = "RETURNED";
        } else if (loan.isOverdue(today)) {
            status = "OVERDUE";
        } else {
            status = "ACTIVE";
        }

        return new LoanResponse(
                loan.getId(),
                loan.getBook().getId(),
                loan.getBook().getTitle(),
                loan.getMember().getId(),
                loan.getMember().getName(),
                loan.getLoanDate(),
                loan.getDueDate(),
                loan.getReturnDate(),
                status,
                loan.getLateFee());
    }
}
