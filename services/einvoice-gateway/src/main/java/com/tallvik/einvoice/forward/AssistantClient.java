package com.tallvik.einvoice.forward;

import com.tallvik.einvoice.inbound.Invoice;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AssistantClient {

    private final RestClient client;

    public AssistantClient(@Value("${tallvik.assistant}") String baseUrl, ServiceToken token) {
        this.client = RestClient.builder().baseUrl(baseUrl)
                .defaultHeader("X-Tallvik-Service", "einvoice-gateway")
                .requestInterceptor(token)
                .build();
    }

    public void requestPostingSuggestion(String customerId, Invoice invoice) {
        client.post().uri("/internal/invoices/suggest")
                .body(Map.of("customer_id", customerId, "invoice", invoice))
                .retrieve().toBodilessEntity();
    }
}
