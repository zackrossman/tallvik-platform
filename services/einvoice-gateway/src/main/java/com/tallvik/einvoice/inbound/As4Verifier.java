package com.tallvik.einvoice.inbound;

import java.security.KeyStore;
import java.security.Signature;
import java.security.cert.CertPathValidator;
import java.security.cert.CertificateFactory;
import java.security.cert.PKIXParameters;
import java.security.cert.X509Certificate;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Checks that an inbound AS4 message was signed by an access point holding a
 * certificate from the Peppol PKI. This identifies the sending access point, not the
 * supplier whose invoice it carries.
 */
@Component
public class As4Verifier {

    private final KeyStore peppolTrustStore;

    public As4Verifier(KeyStore peppolTrustStore) {
        this.peppolTrustStore = peppolTrustStore;
    }

    public void verify(X509Certificate senderCertificate, byte[] signedInfo, byte[] signatureValue) throws Exception {
        PKIXParameters parameters = new PKIXParameters(peppolTrustStore);
        parameters.setRevocationEnabled(true);
        CertPathValidator.getInstance("PKIX").validate(
                CertificateFactory.getInstance("X.509").generateCertPath(List.of(senderCertificate)), parameters);

        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initVerify(senderCertificate.getPublicKey());
        signature.update(signedInfo);
        if (!signature.verify(signatureValue)) {
            throw new SecurityException("AS4 signature does not match the sender certificate");
        }
    }
}
