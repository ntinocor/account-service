package com.bank.account.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

/** Retrieves customer identity without accessing its database. */
@Component
public class CustomerClient {
    private final WebClient client;

    public CustomerClient(@Value("${bank.customer-url}") String url) {
        client = WebClient.builder().baseUrl(url).build();
    }

    public Mono<CustomerInfo> findActive(String id) {
        return client.get().uri("/api/v1/customers/{id}", id)
            .retrieve().bodyToMono(CustomerInfo.class)
            .onErrorMap(WebClientResponseException.NotFound.class,
                e -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer not found"))
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer not found")))
            .filter(customer -> "ACTIVE".equals(customer.status()))
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer is not active")));
    }

    public record CustomerInfo(String id, String customerType, String status) {}
}
