package com.sharewise.balances.application;

import com.sharewise.balances.domain.Settlement;

import java.time.Instant;

/** A settlement with the date it was created (null for old rows), used for the payment history. */
public record SettlementView(Settlement settlement, Instant createdAt) {}
