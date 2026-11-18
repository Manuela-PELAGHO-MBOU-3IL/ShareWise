package com.sharewise.identity.application;

/** Result of a successful sign-up or login: the session token and the account. */
public record LoginResult(String token, CurrentAccount account) {
}
