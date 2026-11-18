package com.sharewise.groups.api;

import com.sharewise.groups.application.GroupNotFoundException;
import com.sharewise.groups.application.InvitationNotFoundException;
import com.sharewise.groups.domain.NotAllowedException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** Turns groups errors into HTTP answers, for the controllers of this module only. */
@RestControllerAdvice(basePackageClasses = GroupController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GroupsExceptionHandler {

    @ExceptionHandler({GroupNotFoundException.class, InvitationNotFoundException.class})
    public ResponseEntity<Map<String, String>> notFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(NotAllowedException.class)
    public ResponseEntity<Map<String, String>> forbidden(NotAllowedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> conflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
}
