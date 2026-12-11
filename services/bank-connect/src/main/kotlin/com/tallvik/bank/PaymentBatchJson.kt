package com.tallvik.bank

import com.typesafe.config.ConfigFactory
import java.time.LocalDate

/** Batches arrive from ledger-api as JSON; HOCON reads plain JSON. */
object PaymentBatchJson {
    fun parse(json: String): PaymentBatch {
        val c = ConfigFactory.parseString(json)
        return PaymentBatch(
            batchId = c.getString("batchId"),
            customerId = c.getString("customerId"),
            bank = c.getString("bank"),
            debtorName = c.getString("debtorName"),
            debtorIban = c.getString("debtorIban"),
            payments = c.getConfigList("payments").map {
                Payment(
                    endToEndId = it.getString("endToEndId"),
                    creditorName = it.getString("creditorName"),
                    creditorIban = it.getString("creditorIban"),
                    amount = it.getString("amount").toBigDecimal(),
                    currency = it.getString("currency"),
                    remittance = it.getString("remittance"),
                    executionDate = LocalDate.parse(it.getString("executionDate")),
                )
            },
        )
    }
}
