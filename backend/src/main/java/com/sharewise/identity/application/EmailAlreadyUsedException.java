package com.sharewise.identity.application;

public class EmailAlreadyUsedException extends RuntimeException {

    public EmailAlreadyUsedException() {
        super("An account already exists with this e-mail address");
    }
}
