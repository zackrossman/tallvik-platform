package com.tallvik.bank

import com.typesafe.config.ConfigFactory

fun main() {
    val config = ConfigFactory.load()
    val transport = SftpTransport(config)
    val worker = PaymentBatchWorker(config, transport, PaymentFileBuilder())
    StatementFetcher(config, transport).schedule()
    worker.run()
}
