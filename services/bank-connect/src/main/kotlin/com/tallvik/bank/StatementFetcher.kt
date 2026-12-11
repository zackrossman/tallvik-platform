package com.tallvik.bank

import com.typesafe.config.Config
import org.slf4j.LoggerFactory
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.services.s3.S3Client
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Pulls camt.053 end-of-day statements from each bank every 30 minutes. */
class StatementFetcher(
    private val config: Config,
    private val transport: SftpTransport,
    private val s3: S3Client = S3Client.create(),
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun schedule() {
        Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(::fetchAll, 1, 30, TimeUnit.MINUTES)
    }

    private fun fetchAll() {
        for (bank in config.getObject("banks").keys) {
            runCatching {
                transport.downloadAll(bank).forEach { (name, bytes) ->
                    s3.putObject(
                        { it.bucket(config.getString("archive.bucket")).key("statements/$bank/$name") },
                        RequestBody.fromBytes(bytes),
                    )
                }
            }.onFailure { log.warn("statement fetch failed for {}", bank, it) }
        }
    }
}
