package com.tallvik.ledger.voucher;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Voucher(
        long id,
        String customerId,
        LocalDate date,
        String counterparty,
        String description,
        String account,
        BigDecimal amount,
        String currency) {
}
