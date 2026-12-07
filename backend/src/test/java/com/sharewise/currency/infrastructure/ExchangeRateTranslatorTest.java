package com.sharewise.currency.infrastructure;

import com.sharewise.currency.application.ExchangeRateUnavailableException;
import com.sharewise.currency.domain.ExchangeRateTable;
import com.sharewise.currency.infrastructure.external.ExchangeRateTranslator;
import com.sharewise.currency.infrastructure.external.ExternalRatesResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ExchangeRateTranslatorTest {

    private static final Currency USD = Currency.getInstance("USD");

    @Test
    void translatesTheExternalFormatIntoTheDomainModel() {
        ExternalRatesResponse external = new ExternalRatesResponse("success", "EUR", 1_700_000_000L,
                Map.of("EUR", 1.0, "USD", 1.08));

        ExchangeRateTable table = ExchangeRateTranslator.toDomain(external);

        assertEquals(Currency.getInstance("EUR"), table.base());
        assertEquals(0, new BigDecimal("1.08").compareTo(table.unitsPerBase().get(USD)));
        assertEquals(1_700_000_000L, table.asOf().getEpochSecond());
    }

    @Test
    void ignoresUnknownCodesAndNonsenseValues() {
        Map<String, Double> rates = new LinkedHashMap<>();
        rates.put("USD", 1.08);
        rates.put("ZZZ-NOT-A-CURRENCY", 5.0);
        rates.put("GBP", -3.0);
        rates.put("CHF", Double.NaN);
        rates.put("JPY", null);

        ExchangeRateTable table = ExchangeRateTranslator.toDomain(
                new ExternalRatesResponse("success", "EUR", 0L, rates));

        assertTrue(table.supports(USD));
        assertFalse(table.supports(Currency.getInstance("GBP")));
        assertFalse(table.supports(Currency.getInstance("CHF")));
        assertFalse(table.supports(Currency.getInstance("JPY")));
    }

    @Test
    void anErrorStatusIsReportedAsUnavailable() {
        assertThrows(ExchangeRateUnavailableException.class, () -> ExchangeRateTranslator.toDomain(
                new ExternalRatesResponse("error", "EUR", 0L, Map.of())));
        assertThrows(ExchangeRateUnavailableException.class, () -> ExchangeRateTranslator.toDomain(null));
    }

    @Test
    void anUnknownBaseOrNoUsableRateIsReportedAsUnavailable() {
        assertThrows(ExchangeRateUnavailableException.class, () -> ExchangeRateTranslator.toDomain(
                new ExternalRatesResponse("success", "???", 0L, Map.of("USD", 1.0))));
        assertThrows(ExchangeRateUnavailableException.class, () -> ExchangeRateTranslator.toDomain(
                new ExternalRatesResponse("success", "EUR", 0L, Map.of())));
    }
}
