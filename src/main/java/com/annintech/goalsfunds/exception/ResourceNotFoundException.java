package com.annintech.goalsfunds.exception;

/** Thrown when an id does not exist. Turned into HTTP 404 by GlobalExceptionHandler. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
