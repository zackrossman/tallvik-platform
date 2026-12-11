# payroll-filing

Payslips and monthly payroll reports. Built by Lonnsverk, part of Tallvik since 2023.
Runs on AKS in the Lonnsverk Azure subscription behind `payroll.tallvik.example`.

- `src/Archive` stores payslip batches in Blob Storage, encrypted per customer.
- `src/Filing` builds, signs and submits the monthly report for each country.
- `src/Auth` issues the service tokens other Tallvik services use to call us.
- `infra` is the Bicep for Key Vault, the Application Gateway and storage.

Deploys run from `.github/workflows/payroll-filing.yml`.
