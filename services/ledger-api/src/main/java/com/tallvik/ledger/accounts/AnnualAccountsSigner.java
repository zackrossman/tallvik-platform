package com.tallvik.ledger.accounts;

import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.Signature;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Signs the annual accounts PDF a customer files with the business registry. The
 * registry, the customer's auditor and the tax authority check this signature against
 * the keys published at tallvik.accounts.published-keys-url, for as long as the
 * accounts must be kept.
 */
@Service
public class AnnualAccountsSigner {

    public record SignedAccounts(byte[] pdf, String signatureB64, String keyId, String algorithm) {
    }

    private final KeyStore keyStore;
    private final String keyAlias;

    public AnnualAccountsSigner(
            KeyStore accountsKeyStore, @Value("${tallvik.accounts.signing-key-alias}") String keyAlias) {
        this.keyStore = accountsKeyStore;
        this.keyAlias = keyAlias;
    }

    public SignedAccounts sign(byte[] pdf) throws Exception {
        PrivateKey key = (PrivateKey) keyStore.getKey(keyAlias, null);
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(key);
        signature.update(pdf);
        String encoded = Base64.getEncoder().encodeToString(signature.sign());
        return new SignedAccounts(pdf, encoded, keyAlias, "SHA256withRSA");
    }
}
