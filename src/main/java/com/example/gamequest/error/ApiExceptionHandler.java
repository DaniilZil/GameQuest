package com.example.gamequest.error;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    @ExceptionHandler({BadRequestException.class, NotFoundException.class, ConflictException.class,
            ForbiddenException.class, UnauthorizedException.class})
    public ResponseEntity<ApiError> serviceError(RuntimeException ex, HttpServletRequest request) {
        HttpStatus status = switch (ex) {
            case BadRequestException ignored -> HttpStatus.BAD_REQUEST;
            case NotFoundException ignored -> HttpStatus.NOT_FOUND;
            case ConflictException ignored -> HttpStatus.CONFLICT;
            case ForbiddenException ignored -> HttpStatus.FORBIDDEN;
            case UnauthorizedException ignored -> HttpStatus.UNAUTHORIZED;
            default -> throw ex;
        };
        return ResponseEntity.status(status).body(ApiError.of(status, ex.getMessage(), request.getRequestURI()));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                              HttpStatusCode status, WebRequest request) {
        String message = HttpStatus.valueOf(status.value()).getReasonPhrase();
        List<ApiError.FieldMessage> fields = List.of();
        if (ex instanceof MethodArgumentNotValidException invalid) {
            message = "request has invalid fields";
            fields = invalid.getBindingResult().getFieldErrors().stream()
                    .map(field -> new ApiError.FieldMessage(field.getField(), field.getDefaultMessage()))
                    .toList();
        } else if (ex instanceof HttpMessageNotReadableException) {
            message = "invalid request body";
        } else if (ex instanceof TypeMismatchException) {
            message = "invalid parameter value";
        } else if (ex instanceof ResponseStatusException failure && failure.getReason() != null) {
            message = failure.getReason();
        }

        String path = ((ServletWebRequest) request).getRequest().getRequestURI();
        return new ResponseEntity<>(ApiError.of(status, message, path, fields), headers, status);
    }
}
