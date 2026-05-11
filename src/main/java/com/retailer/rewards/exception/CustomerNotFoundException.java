package com.retailer.rewards.exception;

/**
 * Exception thrown when a requested customer cannot be found in the system.
 *
 * <p>This is a runtime exception that is mapped to an HTTP 404 Not Found response
 * by {@link GlobalExceptionHandler}
 */
public class CustomerNotFoundException extends RuntimeException {
    public CustomerNotFoundException(String message) {
        super(message);
    }
}
