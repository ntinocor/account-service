package com.bank.account.controller;

import com.bank.account.api.AccountsApi;
import com.bank.account.api.model.*;
import com.bank.account.service.AccountService;
import com.bank.account.service.AccountMovementService;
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

    private final AccountMovementService movements;

    public AccountController(AccountService service, AccountMovementService movements) {
        this.service = service;
        this.movements = movements;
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

    @Override
    public Mono<ResponseEntity<Flux<AccountResponse>>> findAccountsByCustomer(String customerId, ServerWebExchange exchange) {
        return Mono.just(ResponseEntity.ok(service.findAccountsByCustomer(customerId)));
    }

    @Override
    public Mono<ResponseEntity<BalanceResponse>> getBalance(String id, ServerWebExchange exchange) {
        return movements.balance(id).map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<Flux<TransactionResponse>>> getTransactions(String id, ServerWebExchange exchange) {
        return Mono.just(ResponseEntity.ok(movements.history(id)));
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> deposit(String id, Mono<MovementRequest> request, ServerWebExchange exchange) {
        return request.flatMap(body -> movements.deposit(id, body.amount())).map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> withdraw(String id, Mono<MovementRequest> request, ServerWebExchange exchange) {
        return request.flatMap(body -> movements.withdraw(id, body.amount())).map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<TransferResponse>> transfer(Mono<TransferRequest> request, ServerWebExchange exchange) {
        return request.flatMap(movements::transfer).map(ResponseEntity::ok);
    }
}
