package com.surfing.dto;

import java.time.Instant;

public class ErrorResponse {
    public String code;
    public String message;
    public String timestamp;
    public java.util.Map<String, Object> details;

    public ErrorResponse(String code, String message) {
        this.code = code;
        this.message = message;
        this.timestamp = Instant.now().toString();
    }
}