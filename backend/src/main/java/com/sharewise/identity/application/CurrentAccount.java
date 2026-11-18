package com.sharewise.identity.application;

import com.sharewise.shared.AccountId;

/**
 * Public view of the logged-in account, available to every module.
 * The authentication filter stores it in the HTTP request under REQUEST_ATTRIBUTE.
 */
public record CurrentAccount(AccountId accountId, String email, String displayName) {

    public static final String REQUEST_ATTRIBUTE = "sharewise.currentAccount";
}
