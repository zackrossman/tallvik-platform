package com.tallvik.ledger.archive;

import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Public keys that accounting firms enrolled from the Tallvik desktop tool. */
@Component
public class AccountantKeyDirectory {

    private final JdbcTemplate jdbc;

    public AccountantKeyDirectory(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public PublicKey currentKey(String accountantFirmId) throws Exception {
        String pem = jdbc.queryForObject(
                "SELECT public_key_b64 FROM accountant_keys WHERE firm_id = ? AND revoked_at IS NULL "
                        + "ORDER BY enrolled_at DESC LIMIT 1",
                String.class, accountantFirmId);
        byte[] der = Base64.getDecoder().decode(pem);
        return KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(der));
    }
}
