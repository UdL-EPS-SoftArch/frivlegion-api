package com.frivlegion.platform.config;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.rest.webmvc.support.ETagDoesntMatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Stale updates answer {@code 409 Conflict} with a JSON {@code message} (#62).
 * <ul>
 *   <li>{@code If-Match} carries an ETag (entity {@code @Version}) older than the stored one:
 *       Spring Data REST would answer {@code 412}; the API contract uses {@code 409}.</li>
 *   <li>Two writes race past the ETag check: JPA optimistic locking fails on commit.</li>
 * </ul>
 * Runs before Spring Data REST's own {@code RepositoryRestExceptionHandler}.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ConcurrencyExceptionHandler {

    static final String STALE_UPDATE_MESSAGE =
        "The resource was modified by another request; reload it and retry with its current ETag";

    @ExceptionHandler({ETagDoesntMatchException.class, OptimisticLockingFailureException.class})
    public ResponseEntity<Map<String, String>> handleStaleUpdate(Exception e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(Map.of("message", STALE_UPDATE_MESSAGE));
    }
}
