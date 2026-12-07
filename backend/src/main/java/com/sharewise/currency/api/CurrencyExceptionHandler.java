package com.sharewise.currency.api;

import com.sharewise.currency.application.ExchangeRateUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Rate source down: 503 Service Unavailable (bad input is handled as 400 by the existing global handler).
 * Applies to every controller, because other modules (e.g. expenses in a foreign currency) use the rates too.
 */
@RestControllerAdvice
public class CurrencyExceptionHandler {

    @ExceptionHandler(ExchangeRateUnavailableException.class)
    public ResponseEntity<Map<String, String>> unavailable(ExchangeRateUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", ex.getMessage()));
    }
}
