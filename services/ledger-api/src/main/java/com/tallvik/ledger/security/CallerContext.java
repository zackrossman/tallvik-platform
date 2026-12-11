package com.tallvik.ledger.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * Callers are other Tallvik services. The internal load balancer checks the service
 * token; the calling service names the customer it is acting for in X-Tallvik-Customer.
 */
@Component
public class CallerContext {

    public String service(HttpServletRequest request) {
        return request.getHeader("X-Tallvik-Service");
    }

    public String customerId(HttpServletRequest request) {
        String customer = request.getHeader("X-Tallvik-Customer");
        if (customer == null || customer.isBlank()) {
            throw new IllegalArgumentException("X-Tallvik-Customer is required");
        }
        return customer;
    }
}
