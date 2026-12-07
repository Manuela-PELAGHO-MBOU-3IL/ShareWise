# ShareWise

ShareWise helps groups of people share costs (a flat, a trip, a dinner), in the spirit of Splitwise:
record who paid what, see who owes whom, and settle up in as few transfers as possible.

Course project for **Advanced Topics in Distributed Systems**, Hochschule Hannover, Fakultät IV – Wirtschaft und Informatik (WS 2026/27).
Team: Manuela Pelagho Mbou, Sarah Gouaffo, Mathieu Brunerie, Ömer Alkan.

## Features

- **Accounts**: sign-up, login, logout, profile (passwords hashed with BCrypt, session in an HttpOnly cookie).
- **Groups**: create a group in a supported currency, add members, administrator and member roles, rename, leave.
- **Invitations**: invitation links (7 days, single use); a guest added by name can take over their place with an account.
- **Expenses**: record, correct and delete; split equally, by exact amounts, percentages or weights; several payers; expenses in another currency are converted into the group currency.
- **Balances and settlements**: net balance per member, fewest transfers, repayment in cash (declared by the debtor, confirmed by the creditor) or by card (simulated payment).
- **Notifications**: in-app notifications per member and a group activity log (one JSON line per event on standard output).
- **Currency**: supported currencies, rate table and converter, behind an anti-corruption layer.

## Architecture: a modular monolith

```
Browser ──> Next.js frontend + BFF (app/api routes) ──> Spring Boot backend ──> PostgreSQL
```

The backend is **one deployable application** split into modules (one Java package each, own tables,
communication through interfaces and in-process domain events):

| Module | Responsibility |
|---|---|
| `identity` | Accounts, passwords, sessions, authentication filter |
| `groups` | Group aggregate: members, roles, invitations |
| `expenses` | Expenses and the four split methods (ports and adapters) |
| `balances` | Ledger, balances, debt simplification, settlements, card payments, member notifications |
| `currency` | Exchange rates and conversion, anti-corruption layer |
| `notification` | Activity log: listens to the events of the other modules |
| `shared` | Shared kernel: `Money`, `MemberId`, `GroupId`, `AccountId` |

More details: [MODULES.md](MODULES.md) (currency and notification) and [GUIDE.md](GUIDE.md) (PostgreSQL, Docker, CI/CD).

## Run the application

**With Docker (recommended)**, from the repository root:

```powershell
docker compose up --build
```

Then open http://localhost:3000. Stop with `docker compose down` (add `-v` to also delete the database).

**For development**, in two terminals:

```powershell
cd backend
.\mvnw spring-boot:run        # H2 database in backend/data (no installation needed)
```

```powershell
cd frontend
npm install
npm run dev                   # http://localhost:3000
```

## Demo data

With the backend running (for example `docker compose up`), fill an empty database with the demo data
(accounts Sarah, Chloe and Ben, groups "Trip Milan" and "Flat Hannover", a few expenses):

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\seed-demo.ps1
```

The logins are printed at the end. To start again: `docker compose down -v`, `docker compose up`, then run the script again.

## Tests and CI/CD

- Backend: `cd backend` then `.\mvnw test` (tests use an in-memory H2 database).
- Frontend: `npm run lint` and `npm run build`.
- GitHub Actions (`.github/workflows/ci-cd.yml`) runs both on every pull request; on `main` it also builds the two Docker images and pushes them to the GitHub Container Registry.

## Ubiquitous Language

The words below are used with exactly this meaning in discussions, documentation and code.

| Term | Meaning | In the code |
|---|---|---|
| Account | A person who can log in (e-mail, name, password) | `Account`, `AccountId` |
| Group | People who share costs, with one currency | `Group`, `GroupId` |
| Member | A person in a group: linked to an account, or a guest | `Membership`, `MemberId` |
| Guest | A member added by name, without an account yet | `Membership.hasAccount() == false` |
| Administrator | A member who can change roles and remove others; a group always keeps one | `Role.ADMIN` |
| Invitation | A single-use link (7 days) to join a group or take over a guest's place | `Invitation` |
| Group currency | The currency all balances of a group are kept in | `Group.getCurrency()` |
| Expense | A purchase paid by one or more members for several participants | `Expense` |
| Payer / Participant | Who advanced the money / who benefits from it | `Payment`, participants of `SplitMethod` |
| Split method | How an expense is divided: equally, exact amounts, percentages or weights | `SplitMethod`, `SplitType` |
| Share | The amount one participant owes for one expense | `Share` |
| Balance | Net position of a member: positive = is owed, negative = owes; a group's balances add up to zero | `GroupLedger`, `BalanceService` |
| Debt simplification | Finding the fewest transfers that settle the whole group | `DebtSimplifier` |
| Settlement | A repayment between two members that clears a debt (cash or card) | `Settlement` |
| Notification | A message for one member about a change that concerns them | `NotificationService` |
| Activity | A logged event of a group (expense recorded, member joined...) | `ActivityRecord` |

A settlement is **not** an expense: an expense is shared between several participants, a settlement only concerns two members.
