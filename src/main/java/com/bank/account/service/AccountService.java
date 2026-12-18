package com.bank.account.service;

import com.bank.account.api.model.*;
import com.bank.account.client.CustomerClient;
import com.bank.account.client.CreditClient;
import com.bank.account.mapper.AccountMapper;
import com.bank.account.model.Account;
import com.bank.account.model.AccountTransaction;
import com.bank.account.model.TransactionType;
import com.bank.account.repository.AccountTransactionRepository;
import org.springframework.transaction.reactive.TransactionalOperator;
import com.bank.account.repository.AccountRepository;
import com.bank.account.validation.AccountValidator;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Coordinates account lifecycle and eligibility rules. */
@Service
public class AccountService {
    private final AccountRepository repository;
    private final CustomerClient customers;
    private final CreditClient credits;
    private final AccountValidator validator;
    private final AccountMapper mapper;
    private final AccountProductService products;
    private final AccountTransactionRepository ledger;
    private final TransactionalOperator transactions;

    public AccountService(AccountRepository repository, CustomerClient customers,
            CreditClient credits, AccountValidator validator, AccountMapper mapper,
            AccountProductService products, AccountTransactionRepository ledger, TransactionalOperator transactions) {
        this.repository = repository;
        this.customers = customers;
        this.credits = credits;
        this.validator = validator;
        this.mapper = mapper;
        this.products = products;
        this.ledger = ledger;
        this.transactions = transactions;
    }

    public Flux<AccountResponse> findAllAccounts() {
        return repository.findAll().map(mapper::toResponse);
    }

    public Flux<AccountResponse> findAccountsByCustomer(String customerId) {
        return repository.findByCustomerId(customerId).map(mapper::toResponse);
    }

    public Mono<AccountResponse> findAccountById(String id) {
        return find(id).map(mapper::toResponse);
    }

    /** Validates eligibility, participants and duplicate limits before opening. */
    public Mono<AccountResponse> createAccount(AccountRequest request) {
        return Mono.defer(() -> customers.findActive(request.customerId())
            .flatMap(customer -> prepareOpening(request, customer))
            .map(mapper::toResponse));
    }

    private Mono<Account> prepareOpening(AccountRequest request, CustomerClient.CustomerInfo customer) {
        List<String> holders = request.holderIds() == null || request.holderIds().isEmpty()
            ? List.of(request.customerId()) : request.holderIds();
        List<String> signers = request.authorizedSignerIds() == null
            ? List.of() : request.authorizedSignerIds();
        AccountRequest normalized = new AccountRequest(request.customerId(), request.accountType(),
            request.profile(), holders, signers, request.openingAmount(), request.movementDay());
        validator.validate(normalized, customer);
        BigDecimal amount = request.openingAmount() == null ? BigDecimal.ZERO : request.openingAmount();
        return validateProduct(normalized, amount)
            .then(validateParticipants(holders, signers, customer.id()))
            .then(Mono.defer(() -> persistOpening(normalized, customer, amount))
                .as(transactions::transactional));
    }

    private Mono<Void> validateProduct(AccountRequest request, BigDecimal amount) {
        return products.find(request.accountType(), request.profile()).flatMap(product -> {
            if (amount.compareTo(product.minimumOpeningAmount()) < 0) {
                return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum opening amount not met"));
            }
            return product.requiresCreditCard() ? credits.hasCreditCard(request.customerId()) : Mono.just(true);
        }).flatMap(eligible -> eligible ? Mono.empty() : Mono.error(new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "An active credit card is required")));
    }

    private Mono<Void> validateParticipants(List<String> holders, List<String> signers, String owner) {
        return Flux.fromIterable(java.util.stream.Stream.concat(holders.stream(), signers.stream())
            .distinct().filter(id -> !id.equals(owner)).toList())
            .concatMap(customers::findActive).then();
    }

    private Mono<Account> persistOpening(AccountRequest request, CustomerClient.CustomerInfo customer, BigDecimal amount) {
        boolean limited = "PERSONAL".equals(customer.customerType())
            && request.accountType() != AccountType.FIXED_TERM;
        Mono<Boolean> exists = limited
            ? repository.existsByCustomerIdAndAccountTypeAndStatus(request.customerId(),
                request.accountType(), AccountStatus.ACTIVE)
            : Mono.just(false);
        return exists.flatMap(duplicate -> {
            if (duplicate) {
                return Mono.error(conflict("An active account of this type already exists"));
            }
            Instant now = Instant.now();
            return repository.save(new Account(UUID.randomUUID().toString(), request.customerId(),
                request.accountType(), request.profile(), amount, List.copyOf(request.holderIds()),
                List.copyOf(request.authorizedSignerIds()), request.movementDay(), AccountStatus.ACTIVE,
                now, now, null)).flatMap(saved -> ledger.insert(new AccountTransaction(
                    UUID.randomUUID().toString(), saved.id(), TransactionType.OPENING, amount,
                    BigDecimal.ZERO, amount, null, null, now)).thenReturn(saved));
        });
    }

    public Mono<AccountResponse> updateAccount(String id, AccountUpdate request) {
        return find(id).flatMap(account -> {
            requireActive(account);
            return customers.findActive(account.customerId()).flatMap(customer -> {
                List<String> holders = request.holderIds() == null ? account.holderIds() : request.holderIds();
                List<String> signers = request.authorizedSignerIds() == null
                    ? account.authorizedSignerIds() : request.authorizedSignerIds();
                validator.validateParties("PERSONAL".equals(customer.customerType()),
                    account.customerId(), holders, signers);
                return repository.save(new Account(account.id(), account.customerId(), account.accountType(),
                    account.profile(), account.balance(), List.copyOf(holders), List.copyOf(signers),
                    account.movementDay(), account.status(), account.createdAt(), Instant.now(), account.version()));
            });
        }).map(mapper::toResponse);
    }

    public Mono<Void> deleteAccount(String id) {
        return find(id).flatMap(account -> {
            if (account.status() == AccountStatus.CLOSED) return Mono.empty();
            if (account.balance().signum() != 0) return Mono.error(conflict("Account balance must be zero"));
            return repository.save(new Account(account.id(), account.customerId(), account.accountType(),
                account.profile(), account.balance(), account.holderIds(), account.authorizedSignerIds(),
                account.movementDay(), AccountStatus.CLOSED, account.createdAt(), Instant.now(), account.version()));
        }).then();
    }

    private Mono<Account> find(String id) {
        return repository.findById(id).switchIfEmpty(Mono.error(
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found")));
    }

    private void requireActive(Account account) {
        if (account.status() != AccountStatus.ACTIVE) throw conflict("Account is closed");
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
