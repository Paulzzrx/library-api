package io.github.paulzzrx.libraryapi.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.paulzzrx.libraryapi.dto.LoanRequest;
import io.github.paulzzrx.libraryapi.dto.LoanResponse;
import io.github.paulzzrx.libraryapi.service.LoanService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @GetMapping
    public List<LoanResponse> findAll() {
        return loanService.findAll();
    }

    @GetMapping("/active")
    public List<LoanResponse> findActive() {
        return loanService.findActive();
    }

    @GetMapping("/overdue")
    public List<LoanResponse> findOverdue() {
        return loanService.findOverdue();
    }

    @GetMapping("/{id}")
    public LoanResponse findById(@PathVariable Long id) {
        return loanService.findById(id);
    }

    /** Borrow a book. */
    @PostMapping
    public ResponseEntity<LoanResponse> borrow(@Valid @RequestBody LoanRequest request) {
        LoanResponse loan = loanService.borrow(request);
        return ResponseEntity.created(URI.create("/api/loans/" + loan.id())).body(loan);
    }

    /** Return a borrowed book. The response shows the late fee, if any. */
    @PostMapping("/{id}/return")
    public LoanResponse returnBook(@PathVariable Long id) {
        return loanService.returnBook(id);
    }
}
