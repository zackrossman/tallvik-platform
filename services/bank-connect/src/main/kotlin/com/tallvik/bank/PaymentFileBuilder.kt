package com.tallvik.bank

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

data class Payment(
    val endToEndId: String,
    val creditorName: String,
    val creditorIban: String,
    val amount: BigDecimal,
    val currency: String,
    val remittance: String,
    val executionDate: LocalDate,
)

data class PaymentBatch(
    val batchId: String,
    val customerId: String,
    val bank: String,
    val debtorName: String,
    val debtorIban: String,
    val payments: List<Payment>,
)

/** Builds an ISO 20022 pain.001.001.09 credit transfer file. */
class PaymentFileBuilder {

    fun build(batch: PaymentBatch): ByteArray {
        val total = batch.payments.fold(BigDecimal.ZERO) { sum, p -> sum + p.amount }
        val xml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8"?>""")
            append("""<Document xmlns="urn:iso:std:iso:20022:tech:xsd:pain.001.001.09"><CstmrCdtTrfInitn>""")
            append("<GrpHdr><MsgId>${esc(batch.batchId)}</MsgId><CreDtTm>${Instant.now()}</CreDtTm>")
            append("<NbOfTxs>${batch.payments.size}</NbOfTxs><CtrlSum>$total</CtrlSum>")
            append("<InitgPty><Nm>${esc(batch.debtorName)}</Nm></InitgPty></GrpHdr>")
            append("<PmtInf><PmtInfId>${esc(batch.batchId)}-1</PmtInfId><PmtMtd>TRF</PmtMtd>")
            append("<Dbtr><Nm>${esc(batch.debtorName)}</Nm></Dbtr>")
            append("<DbtrAcct><Id><IBAN>${esc(batch.debtorIban)}</IBAN></Id></DbtrAcct>")
            for (p in batch.payments) {
                append("<CdtTrfTxInf><PmtId><EndToEndId>${esc(p.endToEndId)}</EndToEndId></PmtId>")
                append("""<Amt><InstdAmt Ccy="${esc(p.currency)}">${p.amount}</InstdAmt></Amt>""")
                append("<Cdtr><Nm>${esc(p.creditorName)}</Nm></Cdtr>")
                append("<CdtrAcct><Id><IBAN>${esc(p.creditorIban)}</IBAN></Id></CdtrAcct>")
                append("<RmtInf><Ustrd>${esc(p.remittance)}</Ustrd></RmtInf></CdtTrfTxInf>")
            }
            append("</PmtInf></CstmrCdtTrfInitn></Document>")
        }
        return xml.toByteArray(Charsets.UTF_8)
    }

    private fun esc(value: String) = value
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
