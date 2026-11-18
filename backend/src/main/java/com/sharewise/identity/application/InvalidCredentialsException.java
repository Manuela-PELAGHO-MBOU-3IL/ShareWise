package com.sharewise.identity.application;

// Same message for unknown e-mail and wrong password, so nobody can test which e-mails exist.
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid e-mail or password");
    }
}
