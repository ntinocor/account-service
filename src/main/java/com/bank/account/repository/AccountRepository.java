package com.bank.account.repository;

import com.bank.account.model.Account;
import com.bank.account.api.model.AccountType;
import com.bank.account.api.model.AccountStatus;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Reactive account persistence. */
public interface AccountRepository extends ReactiveMongoRepository<Account, String> {
    Flux<Account> findByCustomerId(String customerId);
    Mono<Boolean> existsByCustomerIdAndAccountTypeAndStatus(
        String customerId, AccountType accountType, AccountStatus status);
}
