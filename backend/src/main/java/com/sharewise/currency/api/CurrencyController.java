package com.sharewise.currency.api;

import com.sharewise.currency.application.Conversion;
import com.sharewise.currency.application.CurrencyService;
import com.sharewise.currency.domain.ExchangeRateTable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Locale;

/** Currency endpoints. Login is required (the authentication filter covers every path except the public ones). */
@RestController
@RequestMapping("/currency")
public class CurrencyController {

    private final CurrencyService currencies;

    public CurrencyController(CurrencyService currencies) {
        this.currencies = currencies;
    }

    public record CurrencyResponse(String code, String name) {
        static CurrencyResponse from(Currency c) {
            return new CurrencyResponse(c.getCurrencyCode(), c.getDisplayName(Locale.ENGLISH));
        }
    }

    public record RateResponse(String code, String name, BigDecimal rate) {
    }

    public record RatesResponse(String base, String asOf, List<RateResponse> rates) {
    }

    public record ConversionResponse(BigDecimal amount, String from, String to, BigDecimal rate,
                                     BigDecimal result, String asOf) {
    }

    @GetMapping("/supported")
    public List<CurrencyResponse> supported() {
        return currencies.supportedCurrencies().stream().map(CurrencyResponse::from).toList();
    }

    /** How much of each currency is worth 1 unit of "base" (default EUR). */
    @GetMapping("/rates")
    public RatesResponse rates(@RequestParam(defaultValue = "EUR") String base) {
        Currency baseCurrency = currencies.parseCurrency(base);
        ExchangeRateTable table = currencies.rates();
        List<RateResponse> rates = currencies.supportedCurrencies().stream()
                .map(c -> new RateResponse(c.getCurrencyCode(), c.getDisplayName(Locale.ENGLISH),
                        table.rate(baseCurrency, c)))
                .toList();
        return new RatesResponse(baseCurrency.getCurrencyCode(), table.asOf().toString(), rates);
    }

    @GetMapping("/convert")
    public ConversionResponse convert(@RequestParam BigDecimal amount,
                                      @RequestParam String from,
                                      @RequestParam String to) {
        Conversion c = currencies.convert(amount, from, to);
        return new ConversionResponse(c.source().amount(), c.source().currency().getCurrencyCode(),
                c.result().currency().getCurrencyCode(), c.rate(), c.result().amount(), c.asOf().toString());
    }
}
