package com.tallvik.bank

import com.typesafe.config.Config
import org.slf4j.LoggerFactory
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.sqs.SqsClient

class PaymentBatchWorker(
    private val config: Config,
    private val transport: SftpTransport,
    private val builder: PaymentFileBuilder,
    private val sqs: SqsClient = SqsClient.create(),
    private val s3: S3Client = S3Client.create(),
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val queueUrl = config.getString("queue.paymentBatches")

    fun run() {
        while (true) {
            val messages = sqs.receiveMessage { it.queueUrl(queueUrl).waitTimeSeconds(20).maxNumberOfMessages(5) }
            for (message in messages.messages()) {
                val batch = PaymentBatchJson.parse(message.body())
                val file = builder.build(batch)
                val name = "TLV-${batch.batchId}.xml"
                s3.putObject(
                    { it.bucket(config.getString("archive.bucket")).key("${batch.customerId}/$name") },
                    RequestBody.fromBytes(file),
                )
                transport.upload(batch.bank, name, file)
                sqs.deleteMessage { it.queueUrl(queueUrl).receiptHandle(message.receiptHandle()) }
                log.info("delivered batch {} to {}", batch.batchId, batch.bank)
            }
        }
    }
}
