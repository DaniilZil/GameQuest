package com.example.gamequest.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import java.util.List;

public record ApiError(int status, String error, String message, String path,
                       List<FieldMessage> fieldErrors) {
    public record FieldMessage(String field, String message) {}

    public static ApiError of(HttpStatusCode status, String message, String path) {
        return of(status, message, path, List.of());
    }

    public static ApiError of(HttpStatusCode status, String message, String path,
                              List<FieldMessage> fieldErrors) {
        return new ApiError(status.value(), HttpStatus.valueOf(status.value()).getReasonPhrase(),
                message, path, fieldErrors);
    }
}
