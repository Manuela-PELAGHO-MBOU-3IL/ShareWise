package com.sharewise.balances.api;

import com.sharewise.balances.application.PaymentDeclinedException;
import com.sharewise.groups.application.GroupNotFoundException;
import com.sharewise.groups.domain.NotAllowedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String,String>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
    @ExceptionHandler(GroupNotFoundException.class)
    public ResponseEntity<Map<String,String>> notFound(GroupNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }
    // Raised when the logged-in user is not a member of the group.
    @ExceptionHandler(NotAllowedException.class)
    public ResponseEntity<Map<String,String>> forbidden(NotAllowedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", ex.getMessage()));
    }
    // The bank refused the card: 402 Payment Required, nothing was recorded.
    @ExceptionHandler(PaymentDeclinedException.class)
    public ResponseEntity<Map<String,String>> paymentDeclined(PaymentDeclinedException ex) {
        return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(Map.of("error", ex.getMessage()));
    }
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String,String>> conflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }
}
