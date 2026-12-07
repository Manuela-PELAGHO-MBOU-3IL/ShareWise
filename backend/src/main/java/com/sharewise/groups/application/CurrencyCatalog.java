package com.sharewise.groups.application;

import java.util.Currency;

/**
 * Port: which currencies a group may use.
 * The groups module only defines this interface; the currency module provides the answer
 * (see groups/infrastructure/currency), so a group can only be created in a currency
 * that the application is able to convert.
 */
public interface CurrencyCatalog {

    /** Throws an IllegalArgumentException (HTTP 400) if the currency cannot be used for a group. */
    void requireSupported(Currency currency);
}
