package com.retailer.rewards.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Data Transfer Object used to return a structured error payload to API callers.
 *
 * <p>Every error response includes the HTTP status code, a human-readable message,
 * and the timestamp at which the error occurred so that client-side debugging is easier.
 *
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErrorResponse {

    /**
     * HTTP status code (e.g., 400, 404, 500).
     */
    private int status;

    /**
     * Human-readable description of the error.
     */
    private String message;

    /**
     * The date and time at which the error was generated.
     */
    private LocalDateTime timestamp;
}
