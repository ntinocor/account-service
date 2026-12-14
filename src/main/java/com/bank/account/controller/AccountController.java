package com.bank.account.controller;

import com.bank.account.api.AccountsApi;
import com.bank.account.api.model.*;
import com.bank.account.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.net.URI;

/** Exposes the contract-first account lifecycle API. */
@RestController
public class AccountController implements AccountsApi {
    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    @Override
    public Mono<ResponseEntity<Flux<AccountResponse>>> findAllAccounts(ServerWebExchange exchange) {
        return Mono.just(ResponseEntity.ok(service.findAllAccounts()));
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> findAccountById(String id, ServerWebExchange exchange) {
        return service.findAccountById(id).map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> createAccount(Mono<AccountRequest> request,
            ServerWebExchange exchange) {
        return request.flatMap(service::createAccount)
            .map(account -> ResponseEntity.created(URI.create("/api/v1/accounts/" + account.id())).body(account));
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> updateAccount(String id, Mono<AccountUpdate> request,
            ServerWebExchange exchange) {
        return request.flatMap(body -> service.updateAccount(id, body)).map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<Void>> deleteAccount(String id, ServerWebExchange exchange) {
        return service.deleteAccount(id).thenReturn(ResponseEntity.noContent().<Void>build());
    }
}
