package com.eventplatform.exception;

/**
 * Thrown when attempting to register an organization with an email that already exists.
 */
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String message) {
        super(message);
    }
}
