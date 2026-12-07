package com.sharewise.currency.application.port.out;

import com.sharewise.currency.domain.ExchangeRateTable;

/**
 * Outgoing port: where the exchange rates come from.
 * The application layer only knows this interface; the real source (fixed values today,
 * an HTTP API tomorrow) is an adapter in infrastructure, behind an Anti-Corruption Layer.
 */
public interface ExchangeRateProvider {

    /** The latest known rates, already translated into our own model. */
    ExchangeRateTable latest();
}
