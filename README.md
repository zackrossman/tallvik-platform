# Tallvik Platform

Backend services for Tallvik Books (accounting), Tallvik Payroll, Tallvik e-Invoice and
Tallvik Pay. Customers are small businesses and accounting firms in Norway, Sweden and
Finland.

| Path | What it is | Owner |
|---|---|---|
| `services/ledger-api` | Vouchers, ledgers, year-end archives, signed annual accounts (Java 21) | Team Ledger |
| `services/einvoice-gateway` | Peppol access point: receives and sends e-invoices (Java 21) | Team Network |
| `services/payroll-filing` | Payslips and monthly payroll reports to the tax authorities (.NET 8, Azure) | Lonnsverk (joined Tallvik in 2023) |
| `services/bank-connect` | Payment files to banks and statements back (Kotlin) | Team Pay |
| `services/assistant` | Bookkeeping assistant: reads invoices, suggests postings, answers questions (Python) | Team Assist |
| `infra/cdk` | AWS infrastructure for everything except payroll-filing (CDK, TypeScript) | Platform |
| `services/payroll-filing/infra` | Azure infrastructure for payroll-filing (Bicep) | Lonnsverk |

Each service has exactly one owning team. Lonnsverk keeps its own cloud subscription and
its own deploy workflow; everything else deploys from `platform-ci.yml`.

The web app and its backend-for-frontend live in `tallvik-web`.

See `docs/architecture.md` for how the services talk to each other and
`docs/partners.md` for the outside parties we connect to.

## Local development

```sh
docker compose -f docker-compose.dev.yml up   # postgres, localstack, azurite
./mvnw -pl services/ledger-api spring-boot:run
```
