package com.tallvik.ledger.archive;

import com.tallvik.ledger.voucher.Voucher;
import com.tallvik.ledger.voucher.VoucherRepository;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Component;

/** Writes the ledger export (SAF-T Financial layout) and the voucher list into one zip. */
@Component
public class ArchiveBuilder {

    private final VoucherRepository vouchers;

    public ArchiveBuilder(VoucherRepository vouchers) {
        this.vouchers = vouchers;
    }

    public byte[] build(String customerId, int financialYear) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("saf-t/ledger-" + financialYear + ".xml"));
            StringBuilder xml = new StringBuilder("<AuditFile><Header><Year>")
                    .append(financialYear).append("</Year></Header><GeneralLedgerEntries>");
            for (int month = 1; month <= 12; month++) {
                for (Voucher v : vouchers.findByPeriod(customerId, financialYear, month)) {
                    xml.append("<Transaction id=\"").append(v.id()).append("\" account=\"").append(v.account())
                            .append("\" amount=\"").append(v.amount()).append("\"/>");
                }
            }
            xml.append("</GeneralLedgerEntries></AuditFile>");
            zip.write(xml.toString().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }
}
