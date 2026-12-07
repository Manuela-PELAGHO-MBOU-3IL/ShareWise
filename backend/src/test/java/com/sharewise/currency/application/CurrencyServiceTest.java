package com.sharewise.currency.application;

import com.sharewise.currency.api.CurrencyController;
import com.sharewise.currency.domain.UnsupportedCurrencyException;
import com.sharewise.currency.infrastructure.AclExchangeRateProvider;
import com.sharewise.currency.infrastructure.external.FixedRatesClient;
import com.sharewise.shared.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static org.junit.jupiter.api.Assertions.*;

/** The service is tested with the real ACL and the fixed rates (no Spring needed). */
class CurrencyServiceTest {

    private final CurrencyService service = new CurrencyService(new AclExchangeRateProvider(new FixedRatesClient()));

    @Test
    void convertsFromTheBaseCurrency() {
        Money result = service.convert(Money.of("100.00", "EUR"), Currency.getInstance("USD"));
        assertEquals(Money.of("108.00", "USD"), result);
    }

    @Test
    void convertsBackAndForthWithoutLosingACent() {
        Money usd = service.convert(Money.of("100.00", "EUR"), Currency.getInstance("USD"));
        Money eur = service.convert(usd, Currency.getInstance("EUR"));
        assertEquals(Money.of("100.00", "EUR"), eur);
    }

    @Test
    void sameCurrencyIsUnchanged() {
        assertEquals(Money.of("42.50", "CHF"), service.convert(Money.of("42.50", "CHF"), Currency.getInstance("CHF")));
    }

    @Test
    void roundsToTheCentHalfEven() {
        // 0.05 EUR * 10.80 = 0.54 MAD ; 0.01 EUR * 0.85 = 0.0085 -> 0.01 GBP
        assertEquals(Money.of("0.54", "MAD"), service.convert(Money.of("0.05", "EUR"), Currency.getInstance("MAD")));
        assertEquals(Money.of("0.01", "GBP"), service.convert(Money.of("0.01", "EUR"), Currency.getInstance("GBP")));
    }

    @Test
    void negativeBalancesCanBeConverted() {
        assertEquals(Money.of("-16200.00", "JPY"), service.convert(Money.of("-100.00", "EUR"), Currency.getInstance("JPY")));
    }

    @Test
    void unsupportedOrUnknownCurrenciesAreRejectedWithAClearMessage() {
        // A valid ISO currency without a rate
        assertThrows(UnsupportedCurrencyException.class,
                () -> service.convert(Money.of("1.00", "EUR"), Currency.getInstance("BRL")));
        UnsupportedCurrencyException unknown = assertThrows(UnsupportedCurrencyException.class,
                () -> service.parseCurrency("XXXX"));
        assertTrue(unknown.getMessage().contains("XXXX"));
        assertThrows(UnsupportedCurrencyException.class, () -> service.parseCurrency(" "));
    }

    @Test
    void parsingIsCaseInsensitive() {
        assertEquals(Currency.getInstance("USD"), service.parseCurrency(" usd "));
    }

    @Test
    void rawRequestValuesAreValidated() {
        assertThrows(IllegalArgumentException.class, () -> service.convert(new BigDecimal("1.005"), "EUR", "USD"));
        assertThrows(IllegalArgumentException.class, () -> service.convert(null, "EUR", "USD"));
        assertEquals(0, new BigDecimal("108.00").compareTo(
                service.convert(new BigDecimal("100"), "eur", "usd").result().amount()));
    }

    @Test
    void controllerReturnsSortedSupportedCurrenciesAndRatesFromTheRequestedBase() {
        CurrencyController controller = new CurrencyController(service);

        var supported = controller.supported();
        assertEquals("AUD", supported.get(0).code());
        assertTrue(supported.stream().anyMatch(c -> c.code().equals("EUR")));

        var rates = controller.rates("USD");
        assertEquals("USD", rates.base());
        var usd = rates.rates().stream().filter(r -> r.code().equals("USD")).findFirst().orElseThrow();
        assertEquals(0, BigDecimal.ONE.compareTo(usd.rate()));
        assertEquals(supported.size(), rates.rates().size());

        var conversion = controller.convert(new BigDecimal("10.00"), "EUR", "GBP");
        assertEquals(0, new BigDecimal("8.50").compareTo(conversion.result()));
    }
}
