package com.bookit.Api.adapters.DTOs;

public class UsernameCheckResponse {
    private boolean exists;
    private String username;

    public UsernameCheckResponse(boolean exists, String username) {
        this.exists = exists;
        this.username = username;
    }

    public boolean isExists() {
        return exists;
    }

    public void setExists(boolean exists) {
        this.exists = exists;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}