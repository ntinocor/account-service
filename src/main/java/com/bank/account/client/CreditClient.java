package com.bank.account.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.Duration;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/** Checks credit card eligibility using the credit service API. */
@Component
public class CreditClient {
    private final WebClient client;
    private final ReactiveCircuitBreakerFactory<?, ?> breakers;

    public CreditClient(@Value("${bank.credit-url}") String url, ReactiveCircuitBreakerFactory<?, ?> breakers) {
        this.breakers = breakers;
        client = WebClient.builder().baseUrl(url).build();
    }

    public Mono<Boolean> hasCreditCard(String customerId) {
        Mono<Boolean> request = client.get().uri("/api/v1/credit-cards/customer/{id}", customerId)
            .retrieve().bodyToFlux(CreditCardInfo.class)
            .any(card -> "ACTIVE".equals(card.status())).timeout(Duration.ofSeconds(2));
        return breakers.create("credit-service").run(request,
            e -> Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Credit service unavailable", e)));
    }

    public record CreditCardInfo(String id, String status) {}
}
