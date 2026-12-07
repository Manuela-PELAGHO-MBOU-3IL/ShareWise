package com.sharewise.currency.application;

import com.sharewise.shared.Money;

import java.math.BigDecimal;
import java.time.Instant;

/** Result of a conversion: what was asked, what it is worth, and the rate that was used. */
public record Conversion(Money source, Money result, BigDecimal rate, Instant asOf) {
}
