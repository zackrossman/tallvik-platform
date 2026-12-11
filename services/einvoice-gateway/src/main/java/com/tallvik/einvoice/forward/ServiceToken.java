package com.tallvik.einvoice.forward;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

/** Adds the projected service-account token the internal load balancer checks. */
@Component
public class ServiceToken implements ClientHttpRequestInterceptor {

    private static final Path TOKEN = Path.of("/var/run/secrets/tallvik/token");

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        request.getHeaders().setBearerAuth(Files.readString(TOKEN).trim());
        return execution.execute(request, body);
    }
}
