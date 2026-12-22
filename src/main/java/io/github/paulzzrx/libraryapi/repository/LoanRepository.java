package io.github.paulzzrx.libraryapi.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import io.github.paulzzrx.libraryapi.model.Loan;

/**
 * Spring Data creates the SQL from the method names.
 * "ReturnDateIsNull" means "the book has not been returned yet" (an active loan).
 */
public interface LoanRepository extends JpaRepository<Loan, Long> {

    long countByMemberIdAndReturnDateIsNull(Long memberId);

    List<Loan> findByReturnDateIsNullOrderByDueDateAsc();

    List<Loan> findByReturnDateIsNullAndDueDateBeforeOrderByDueDateAsc(LocalDate date);

    boolean existsByBookId(Long bookId);

    boolean existsByMemberId(Long memberId);
}
