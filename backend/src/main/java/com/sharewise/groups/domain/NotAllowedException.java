package com.sharewise.groups.domain;

/**
 * Thrown when a member tries an action that their role in the group does not allow.
 */
public class NotAllowedException extends RuntimeException {

    public NotAllowedException(String message) {
        super(message);
    }
}
