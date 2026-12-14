package com.bank.account.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/** Checks credit card eligibility using the credit service API. */
@Component
public class CreditClient {
    private final WebClient client;

    public CreditClient(@Value("${bank.credit-url}") String url) {
        client = WebClient.builder().baseUrl(url).build();
    }

    public Mono<Boolean> hasCreditCard(String customerId) {
        return client.get().uri("/api/v1/credit-cards/customer/{id}", customerId)
            .retrieve().bodyToFlux(CreditCardInfo.class)
            .any(card -> "ACTIVE".equals(card.status()));
    }

    public record CreditCardInfo(String id, String status) {}
}
