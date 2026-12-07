package com.sharewise.expenses.infrastructure.currency;

import com.sharewise.currency.application.Conversion;
import com.sharewise.currency.application.CurrencyService;
import com.sharewise.expenses.application.port.out.CurrencyConversion;
import com.sharewise.shared.Money;
import org.springframework.stereotype.Component;

import java.util.Currency;

/** Adapter for the CurrencyConversion port: delegates to the public service of the currency module. */
@Component
public class CurrencyModuleConversion implements CurrencyConversion {

    private final CurrencyService currencies;

    public CurrencyModuleConversion(CurrencyService currencies) {
        this.currencies = currencies;
    }

    @Override
    public Converted convert(Money amount, Currency target) {
        Conversion conversion = currencies.convertWithRate(amount, target);
        return new Converted(conversion.result(), conversion.rate());
    }
}
