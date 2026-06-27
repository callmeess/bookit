package com.bookit.Api.services.dto;

import org.springframework.http.HttpStatus;

public class ErrorResponse {
    private int status;
    private String error;
    private String message;
    private long timestamp;

    /**
     * Full constructor with explicit HTTP status info.
     */
    public ErrorResponse(HttpStatus httpStatus, String message) {
        this.status = httpStatus.value();
        this.error = httpStatus.getReasonPhrase();
        this.message = message;
        this.timestamp = System.currentTimeMillis();
    }

    /**
     * Convenience constructor — defaults to 400 Bad Request.
     * Prefer the (HttpStatus, String) constructor when the status is known.
     */
    public ErrorResponse(String message) {
        this(HttpStatus.BAD_REQUEST, message);
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public long getTimestamp() {
        return timestamp;
    }
}