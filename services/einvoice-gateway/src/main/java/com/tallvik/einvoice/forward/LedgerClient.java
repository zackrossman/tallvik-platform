package com.tallvik.einvoice.forward;

import com.tallvik.einvoice.inbound.Invoice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class LedgerClient {

    private final RestClient client;

    public LedgerClient(@Value("${tallvik.ledger-api}") String baseUrl, ServiceToken token) {
        this.client = RestClient.builder().baseUrl(baseUrl)
                .defaultHeader("X-Tallvik-Service", "einvoice-gateway")
                .requestInterceptor(token)
                .build();
    }

    public void storeInboundInvoice(String customerId, Invoice invoice) {
        client.post().uri("/v1/inbound-invoices")
                .header("X-Tallvik-Customer", customerId)
                .body(invoice)
                .retrieve().toBodilessEntity();
    }
}
