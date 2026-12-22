package io.github.paulzzrx.libraryapi.exception;

/** Thrown when a business rule is broken (duplicate ISBN, no copies, ...). Becomes HTTP 409. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
