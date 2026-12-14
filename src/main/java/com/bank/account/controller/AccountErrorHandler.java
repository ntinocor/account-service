package com.bank.account.controller;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.reactive.function.client.WebClientException;
import java.time.Instant;

/** Maps expected failures to consistent HTTP responses. */
@RestControllerAdvice
public class AccountErrorHandler {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorBody> handleStatus(ResponseStatusException error, ServerWebExchange exchange) {
        return ResponseEntity.status(error.getStatusCode()).body(new ErrorBody(error.getStatusCode().value(),
            error.getReason(), Instant.now(), exchange.getRequest().getPath().value()));
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, DuplicateKeyException.class})
    public ResponseEntity<ErrorBody> handleConflict(Exception error, ServerWebExchange exchange) {
        return response(HttpStatus.CONFLICT, "Concurrent or duplicate account update", exchange);
    }

    @ExceptionHandler(WebClientException.class)
    public ResponseEntity<ErrorBody> handleDependency(WebClientException error, ServerWebExchange exchange) {
        return response(HttpStatus.SERVICE_UNAVAILABLE, "Dependent service unavailable", exchange);
    }

    private ResponseEntity<ErrorBody> response(HttpStatus status, String message, ServerWebExchange exchange) {
        return ResponseEntity.status(status).body(new ErrorBody(status.value(), message,
            Instant.now(), exchange.getRequest().getPath().value()));
    }

    public record ErrorBody(int status, String message, Instant timestamp, String path) {}
}
