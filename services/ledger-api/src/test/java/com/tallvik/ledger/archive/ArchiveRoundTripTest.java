package com.tallvik.ledger.archive;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;
import javax.crypto.KeyAgreement;
import org.junit.jupiter.api.Test;

class ArchiveRoundTripTest {

    @Test
    void bothSidesAgreeOnTheSameSecret() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair accountant = generator.generateKeyPair();
        KeyPair ephemeral = generator.generateKeyPair();

        KeyAgreement sender = KeyAgreement.getInstance("ECDH");
        sender.init(ephemeral.getPrivate());
        sender.doPhase(accountant.getPublic(), true);

        KeyAgreement receiver = KeyAgreement.getInstance("ECDH");
        receiver.init(accountant.getPrivate());
        receiver.doPhase(ephemeral.getPublic(), true);

        assertArrayEquals(sender.generateSecret(), receiver.generateSecret());
    }
}
