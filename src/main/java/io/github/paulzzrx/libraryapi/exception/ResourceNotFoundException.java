package io.github.paulzzrx.libraryapi.exception;

/** Thrown when an entity does not exist. Becomes HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
