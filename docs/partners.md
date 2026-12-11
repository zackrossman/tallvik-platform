# Outside parties

| Party | Link | Who sets the rules |
|---|---|---|
| Peppol network (other access points) | AS4 over HTTPS to and from `einvoice-gateway` | OpenPeppol. The AS4 profile fixes the signature algorithm (RSA with SHA-256) and the access-point certificates come from the Peppol PKI. We cannot choose another algorithm on our own. |
| Tax authorities (Skatteetaten, Skatteverket, Vero) | HTTPS from `payroll-filing`; reports signed with our enterprise certificate | Each authority issues the certificate and names the signature algorithm in its interface specification. Today all three require RSA. |
| Business registries | Customers upload the signed annual accounts themselves | The registries verify our signature with the public key we publish at `https://keys.tallvik.example/accounts`. We choose the algorithm; verifiers follow the published key set. |
| Banks (DNB, Nordea, Danske Bank, Swedbank) | SFTP from `bank-connect` to each bank's file gateway | Each bank runs its own SFTP server and decides which key exchanges it offers. We are the client. |
| Accounting firms | Download year-end archives; decrypt in the Tallvik desktop tool | We ship the desktop tool, so we control both ends. About 2,300 firms have a key pair registered; a new key type needs a desktop tool release and each firm to enrol a new key. |
| Integrators (ERP add-ons, webshops) | `partners.tallvik.example` REST API | About 400 integrators. Several large ones run on-premises middleware that is updated once a year; the 2024 TLS 1.0 switch-off took four months of notices. |
| LLM provider | HTTPS from `assistant` | Contracted EU region, no training on our data. |

## Contacts

Changes that touch a partner link go through #partner-changes two weeks ahead.
