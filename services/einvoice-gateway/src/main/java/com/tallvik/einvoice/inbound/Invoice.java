package com.tallvik.einvoice.inbound;

import java.math.BigDecimal;
import java.util.List;

public record Invoice(
        String invoiceId,
        String receiverParticipantId,
        String supplierName,
        String supplierContactEmail,
        BigDecimal payableAmount,
        String currency,
        String note,
        List<Line> lines,
        List<String> attachmentUris) {

    public record Line(String description, BigDecimal amount, String vatCategory) {
    }
}
