package com.bookit.Api.services.dto;

import org.springframework.http.HttpStatus;

public class SuccessResponse {
    private int status;
    private String message;
    private long timestamp;

    public SuccessResponse(String message) {
        this.status = HttpStatus.OK.value();
        this.message = message;
        this.timestamp = System.currentTimeMillis();
    }

    public int getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public long getTimestamp() {
        return timestamp;
    }
}