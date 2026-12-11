package com.tallvik.ledger.archive;

import java.io.ByteArrayOutputStream;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Builds the year-end archive for one customer and financial year, encrypted so that
 * only the customer's accounting firm can open it: a fresh AES-256 content key, wrapped
 * under a key agreed with the firm's enrolled P-256 key. The archive stays in S3 for the
 * bookkeeping retention period of the customer's country.
 */
@Service
public class YearEndArchiveService {

    private final S3Client s3;
    private final ArchiveBuilder builder;
    private final AccountantKeyDirectory keys;
    private final ArchiveIndex index;
    private final String bucket;
    private final SecureRandom random = new SecureRandom();

    public YearEndArchiveService(
            S3Client s3,
            ArchiveBuilder builder,
            AccountantKeyDirectory keys,
            ArchiveIndex index,
            @Value("${tallvik.archive.bucket}") String bucket) {
        this.s3 = s3;
        this.builder = builder;
        this.keys = keys;
        this.index = index;
        this.bucket = bucket;
    }

    public ArchiveIndex.Entry create(String customerId, String accountantFirmId, int financialYear) throws Exception {
        byte[] plain = builder.build(customerId, financialYear);

        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(256);
        SecretKey contentKey = generator.generateKey();

        byte[] iv = new byte[12];
        random.nextBytes(iv);
        Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
        aes.init(Cipher.ENCRYPT_MODE, contentKey, new GCMParameterSpec(128, iv));
        byte[] sealed = aes.doFinal(plain);

        PublicKey accountantKey = keys.currentKey(accountantFirmId);
        KeyPairGenerator ephemeralGenerator = KeyPairGenerator.getInstance("EC");
        ephemeralGenerator.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair ephemeral = ephemeralGenerator.generateKeyPair();

        KeyAgreement agreement = KeyAgreement.getInstance("ECDH");
        agreement.init(ephemeral.getPrivate());
        agreement.doPhase(accountantKey, true);
        byte[] sharedSecret = agreement.generateSecret();

        byte[] ephemeralPublic = ephemeral.getPublic().getEncoded();
        MessageDigest kdf = MessageDigest.getInstance("SHA-256");
        kdf.update(sharedSecret);
        kdf.update(ephemeralPublic);
        SecretKey wrappingKey = new SecretKeySpec(kdf.digest(), "AES");

        Cipher wrap = Cipher.getInstance("AESWrap");
        wrap.init(Cipher.WRAP_MODE, wrappingKey);
        byte[] wrappedKey = wrap.wrap(contentKey);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[] {'T', 'V', 'A', 2});
        out.write(ephemeralPublic.length);
        out.write(ephemeralPublic);
        out.write(wrappedKey.length);
        out.write(wrappedKey);
        out.write(iv);
        out.write(sealed);

        String archiveId = UUID.randomUUID().toString();
        String objectKey = "archives/" + financialYear + "/" + archiveId + ".tva";
        s3.putObject(b -> b.bucket(bucket).key(objectKey), RequestBody.fromBytes(out.toByteArray()));
        return index.record(archiveId, customerId, accountantFirmId, financialYear, objectKey);
    }

    public byte[] read(String archiveId) {
        ArchiveIndex.Entry entry = index.get(archiveId);
        return s3.getObjectAsBytes(b -> b.bucket(bucket).key(entry.objectKey())).asByteArray();
    }
}
