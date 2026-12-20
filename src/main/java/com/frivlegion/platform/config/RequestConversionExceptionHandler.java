package com.frivlegion.platform.config;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.convert.ConversionFailedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;

/**
 * Malformed repository ids (e.g. /players/abc) must answer a 4xx, not 500 (#73).
 * Runs before Spring Data REST's RepositoryRestExceptionHandler so it also applies
 * to exported repository endpoints.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestConversionExceptionHandler {

    static final String MALFORMED_ID_MESSAGE = "Malformed resource id";

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, ConversionFailedException.class})
    public ResponseEntity<Map<String, String>> handleMalformedId(Exception e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(Map.of("message", MALFORMED_ID_MESSAGE));
    }
}
