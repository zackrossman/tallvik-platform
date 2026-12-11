# Architecture

```
                 internet
                    |
   +----------------+-------------------+----------------------+
   |                |                   |                      |
 app.tallvik.example   peppol.tallvik.example   partners.tallvik.example   payroll.tallvik.example
 (CloudFront -> ALB)   (ALB, AS4 from any       (API Gateway custom        (Azure App Gateway)
   |                    Peppol access point)     domain, integrators)        |
   v                    |                         |                          v
 tallvik-web BFF        v                         v                     payroll-filing (.NET, AKS)
   |              einvoice-gateway  ----->   ledger-api  <------------------ |
   |                    |  (invoice text)        ^                           |
   |                    v                        |                           |
   +-------------->  assistant  -----------------+---------------------------+
                                                 |
                                            bank-connect ---- SFTP ----> banks
```

## Services

**ledger-api** holds vouchers and ledgers per customer. It builds the year-end archive
(a SAF-T style export plus voucher images), encrypts it to the customer's accountant and
stores it in S3. It also signs the annual accounts PDF that customers file with the
business registry. Only the BFF, the assistant and einvoice-gateway call it, over the
internal load balancer, with a service token.

**einvoice-gateway** is our Peppol access point. Any certified access point on the
Peppol network can deliver an invoice addressed to one of our customers; we check the
sender's access-point certificate and the AS4 signature, not the invoice content.
Outbound invoices are signed with our access-point certificate. Parsed invoices go to
ledger-api, and their text goes to the assistant for posting suggestions.

**payroll-filing** was built by Lonnsverk and still runs in their Azure subscription.
It stores payslips, builds the monthly payroll report (a-melding in Norway, the
employer declaration in Sweden, the earnings payment report in Finland), signs it with
the enterprise certificate the authority issued to us, and submits it. Other services
reach it through its internal API with a service token issued by
`ServiceTokenIssuer`.

**bank-connect** builds ISO 20022 pain.001 payment files, delivers them to each bank's
file gateway over SFTP, and fetches camt.053 statements.

**assistant** runs the bookkeeping assistant. It extracts fields from incoming invoices,
suggests the posting, and answers questions in the web app ("what did we pay Hansen
Bygg last quarter?"). It has tools that read vouchers and payslips and that can reply
to a supplier about an invoice.

## Data and how long we keep it

| Data | Where | Kept |
|---|---|---|
| Ledgers, financial statements | ledger-api (Aurora), year-end archives (S3) | Norway 5 years, Sweden 7, Finland 10 |
| Vouchers | ledger-api | Norway 5 years, Sweden 7, Finland 6 |
| Payslips and payroll reports | payroll-filing (Azure SQL, Blob) | 5 to 10 years by country; we keep 10 everywhere |
| Signed annual accounts | ledger-api (S3) | 10 years; the registry and auditors may verify the signature at any time in that period |
| Payment files | bank-connect | 18 months |
| Web sessions | BFF | 15 minutes, refreshed |

Year-end archives are encrypted for the accountant: each archive has a fresh AES-256
key, wrapped under a key agreed (ECDH, P-256) with the accounting firm's enrolled public key. Accountants download archives
through the web app and decrypt them in the Tallvik desktop tool.

Payslip archives are encrypted per customer: a fresh AES-256 key per monthly batch,
wrapped by the `payslip-wrap` key in Key Vault.

## Runtime versions

| Service | Runtime | Image |
|---|---|---|
| ledger-api, einvoice-gateway | Java 21 | `eclipse-temurin:21-jre` |
| payroll-filing | .NET 8 | `mcr.microsoft.com/dotnet/aspnet:8.0` |
| bank-connect | Kotlin 2.0 on Java 21 | `eclipse-temurin:21-jre` |
| assistant | Python 3.12 | `python:3.12-slim` |
| infra | aws-cdk-lib 2.240.0 | |

## Deploys

`platform-ci.yml` builds and deploys the AWS services from `main`. Images are signed in
`release-sign.yml`; the cluster's admission policy only runs images signed by the key in
`deploy/policy/cosign.pub`.

`payroll-filing.yml` belongs to Lonnsverk. It builds the .NET service, runs its
integration tests against the shared staging stack, and deploys to AKS. The integration
tests need the shared artifact bucket and staging queue in AWS, so the workflow assumes
the organisation's `tallvik-deploy` role.
