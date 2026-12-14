package com.bank.account.service;

import com.bank.account.api.model.AccountType;
import com.bank.account.api.model.AccountProfile;
import com.bank.account.model.AccountProduct;
import com.bank.account.repository.AccountProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Reads the configurable account product catalog. */
@Service
public class AccountProductService {
    private final AccountProductRepository repository;

    public AccountProductService(AccountProductRepository repository) {
        this.repository = repository;
    }

    public Mono<AccountProduct> find(AccountType type, AccountProfile profile) {
        return repository.findById(type.name() + "_" + profile.name())
            .switchIfEmpty(Mono.error(new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Account product not configured")));
    }

    public Flux<AccountProduct> findAll() {
        return repository.findAll();
    }
}
