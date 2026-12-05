package com.example.gamequest.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

public record ApiError(int status, String error, String message, String path) {
    public static ApiError of(HttpStatusCode status, String message, String path) {
        return new ApiError(status.value(), HttpStatus.valueOf(status.value()).getReasonPhrase(), message, path);
    }
}
