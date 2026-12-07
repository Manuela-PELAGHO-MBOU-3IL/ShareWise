# Currency and Notification modules

## currency (`backend/.../currency`)

```
api/             CurrencyController, CurrencyExceptionHandler
application/     CurrencyService (public service), Conversion, port/out/ExchangeRateProvider (the PORT)
domain/          ExchangeRateTable (our own model), UnsupportedCurrencyException
infrastructure/  AclExchangeRateProvider (adapter of the port)
  external/      ExternalRatesResponse (THEIR format), ExternalRatesClient,
                 FixedRatesClient (fixed rates), ExchangeRateTranslator (THE translation layer / ACL)
```

- The application layer only knows the `ExchangeRateProvider` port.
- `ExchangeRateTranslator` is the Anti-Corruption Layer: the third-party format (`base_code`, `conversion_rates`, `"success"`...) stops there. Unknown codes and nonsense values are dropped; a failed answer becomes `ExchangeRateUnavailableException` (HTTP 503).
- Rates are fixed (per 1 EUR) in `FixedRatesClient`. To use a real API: write an `ExternalRatesClient` that calls it over HTTP and returns an `ExternalRatesResponse`. Nothing else changes.

Endpoints (login required):

| Method | Path | Answer |
|---|---|---|
| GET | `/currency/supported` | `[{code, name}]` |
| GET | `/currency/rates?base=EUR` | `{base, asOf, rates:[{code, name, rate}]}` |
| GET | `/currency/convert?amount=100.00&from=EUR&to=USD` | `{amount, from, to, rate, result, asOf}` |

Other modules should call `CurrencyService.convert(Money, Currency)`; the result is rounded to the cent (HALF_EVEN).

### How the other modules use it

**The currency of a group is mandatory and fixed at creation.** Balances, debt simplification, settlements and card payments all work in one currency per group; it is the *group currency*.

- **Groups** (`groups/application/CurrencyCatalog`, adapter `groups/infrastructure/currency/CurrencyModuleCatalog`): a group can only be created in a currency the currency module supports (otherwise HTTP 400 with the list). The "New group" form loads its list from `GET /currency/supported`.
- **Expenses** (`expenses/application/port/out/CurrencyConversion`, adapter `expenses/infrastructure/currency/CurrencyModuleConversion`): an expense may be entered in another currency (`currency` field of the request, default = group currency). The total is converted into the group currency when the expense is recorded or corrected. The expense is stored in the group currency (so the balances never change with the rates) and keeps the original amount and the rate (`original: {amount, currency, rate}` in the response; `null` when entered in the group currency).
- Limits of a foreign-currency expense, to avoid rounding differences between total, payments and shares: **one payer, no "exact amounts" split** (equal, percentage and weights work). For anything else, enter the expense in the group currency.
- A rate source that is down gives HTTP 503 everywhere (`CurrencyExceptionHandler` is global).
- Balances, settlements and notifications are unchanged: they only see amounts in the group currency.

## notification (`backend/.../notification`)

```
api/             ActivityController      GET /groups/{groupId}/activity   (members only)
application/     ActivityNotifier        listens to the events of groups, expenses and balances
                 ActivityQuery           read side
                 port/out/ActivityChannel  (the PORT: one way of delivering an activity)
domain/          ActivityRecord
infrastructure/  StdoutJsonChannel       one JSON line per event on standard output (12-factor, factor XI)
                 RecentActivityChannel   last 1000 events in memory (for the "Group activity" panel)
                 JsonLine                tiny dependency-free JSON writer
```

- The module only listens: it publishes nothing, nobody depends on it.
- Listeners are `@TransactionalEventListener(AFTER_COMMIT, fallbackExecution = true)`: a rolled-back action leaves no trace, and a failing channel never breaks the business action.
- Adding e-mail or push later = one more bean implementing `ActivityChannel`.
- It does not replace the in-app notifications of the Balances module (the bell and the "Your notifications" list): those are stored per member in the database.

Example log line (see it with `docker compose logs -f backend`):

```json
{"timestamp":"2026-12-07T10:15:30Z","level":"INFO","service":"sharewise-backend","module":"notification","event":"expense.recorded","groupId":"...","details":{"expenseId":"...","version":1,"memberCount":3,"amount":60.00,"currency":"EUR"}}
```

## Frontend

- Navigation: new **Currency** entry in `app/_components/AppShell.tsx`.
- `app/currency/page.tsx`: converter + rate table.
- `app/_components/ActivityLog.tsx`: "Group activity" panel at the bottom of the Notifications page.
- `lib/api.ts`: `apiGet` / `apiPost`, to be reused by every page. `lib/currency.ts` and `lib/activity.ts` use it.
- No new `app/api/...` route is needed: the existing `app/api/[...path]/route.ts` forwards `/api/currency/...` and `/api/groups/{id}/activity`.
