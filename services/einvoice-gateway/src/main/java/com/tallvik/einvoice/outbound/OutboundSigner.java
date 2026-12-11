package com.tallvik.einvoice.outbound;

import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.X509Certificate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Signs outbound AS4 messages with the access-point certificate OpenPeppol issued to
 * Tallvik. The Peppol AS4 profile requires RSA-SHA256 (WS-Security X.509 token).
 */
@Component
public class OutboundSigner {

    public record SignedMessage(byte[] signedInfo, byte[] signatureValue, X509Certificate certificate) {
    }

    private final PrivateKey key;
    private final X509Certificate certificate;

    public OutboundSigner(
            @Value("${tallvik.peppol.keystore}") String keystorePath,
            @Value("${tallvik.peppol.key-alias}") String alias,
            @Value("${PEPPOL_KEYSTORE_PASSWORD}") String password) throws Exception {
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (FileInputStream in = new FileInputStream(keystorePath)) {
            store.load(in, password.toCharArray());
        }
        this.key = (PrivateKey) store.getKey(alias, password.toCharArray());
        this.certificate = (X509Certificate) store.getCertificate(alias);
    }

    public SignedMessage sign(byte[] signedInfo) throws Exception {
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(key);
        signature.update(signedInfo);
        return new SignedMessage(signedInfo, signature.sign(), certificate);
    }
}
