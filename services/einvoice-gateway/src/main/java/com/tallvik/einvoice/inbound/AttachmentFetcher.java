package com.tallvik.einvoice.inbound;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Suppliers may reference the invoice PDF or a delivery note by URL instead of
 * embedding it. We fetch it once so the customer sees it next to the invoice.
 */
@Component
public class AttachmentFetcher {

    private final HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.ALWAYS)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final S3Client s3;
    private final String bucket;
    private final long maxBytes;

    public AttachmentFetcher(
            S3Client s3,
            @Value("${tallvik.attachments.bucket}") String bucket,
            @Value("${tallvik.attachments.max-bytes}") long maxBytes) {
        this.s3 = s3;
        this.bucket = bucket;
        this.maxBytes = maxBytes;
    }

    public String fetchAndStore(String customerId, String invoiceId, String uri) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(uri)).timeout(Duration.ofSeconds(20)).GET().build();
        HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
        byte[] body = response.body();
        if (body.length > maxBytes) {
            throw new IllegalArgumentException("attachment too large");
        }
        String key = customerId + "/" + invoiceId + "/" + Integer.toHexString(uri.hashCode());
        s3.putObject(b -> b.bucket(bucket).key(key)
                .contentType(response.headers().firstValue("content-type").orElse("application/octet-stream")),
                RequestBody.fromBytes(body));
        return key;
    }
}
