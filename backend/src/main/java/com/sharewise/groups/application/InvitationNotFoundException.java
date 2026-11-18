package com.sharewise.groups.application;

public class InvitationNotFoundException extends RuntimeException {

    public InvitationNotFoundException() {
        super("This invitation link does not exist");
    }
}
