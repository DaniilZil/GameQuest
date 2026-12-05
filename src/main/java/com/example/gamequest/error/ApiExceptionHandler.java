package com.example.gamequest.error;

import org.springframework.beans.TypeMismatchException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                              HttpStatusCode status, WebRequest request) {
        String message = HttpStatus.valueOf(status.value()).getReasonPhrase();
        if (ex instanceof MethodArgumentNotValidException invalid) {
            var field = invalid.getBindingResult().getFieldErrors().getFirst();
            message = field.getField() + " " + field.getDefaultMessage();
        } else if (ex instanceof HttpMessageNotReadableException) {
            message = "invalid request body";
        } else if (ex instanceof TypeMismatchException) {
            message = "invalid parameter value";
        } else if (ex instanceof ResponseStatusException failure && failure.getReason() != null) {
            message = failure.getReason();
        }

        String path = ((ServletWebRequest) request).getRequest().getRequestURI();
        return new ResponseEntity<>(ApiError.of(status, message, path), headers, status);
    }
}
