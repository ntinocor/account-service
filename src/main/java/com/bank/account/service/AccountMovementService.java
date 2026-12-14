package com.bank.account.service;

import com.bank.account.api.model.*;
import com.bank.account.model.Account;
import com.bank.account.model.AccountTransaction;
import com.bank.account.model.TransactionType;
import com.bank.account.repository.AccountRepository;
import com.bank.account.repository.AccountTransactionRepository;
import com.bank.account.mapper.AccountMapper;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Flux;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.UUID;

/** Processes monetary operations and ledger entries atomically. */
@Service
public class AccountMovementService {
    private static final ZoneId ZONE = ZoneId.of("America/Lima");
    private static final List<TransactionType> COUNTED = List.of(TransactionType.DEPOSIT,
        TransactionType.WITHDRAWAL, TransactionType.TRANSFER_IN, TransactionType.TRANSFER_OUT);
    private final AccountRepository accounts;
    private final AccountTransactionRepository ledger;
    private final AccountProductService products;
    private final TransactionPolicy policy;
    private final TransactionalOperator transactions;
    private final AccountMapper mapper;

    public AccountMovementService(AccountRepository accounts, AccountTransactionRepository ledger,
            AccountProductService products, TransactionPolicy policy,
            TransactionalOperator transactions, AccountMapper mapper) {
        this.accounts = accounts;
        this.ledger = ledger;
        this.products = products;
        this.policy = policy;
        this.transactions = transactions;
        this.mapper = mapper;
    }

    public Mono<AccountResponse> deposit(String id, BigDecimal amount) {
        return Mono.defer(() -> apply(id, policy.validateAmount(amount), TransactionType.DEPOSIT,
            null, null, Instant.now())).as(transactions::transactional).map(mapper::toResponse);
    }

    public Mono<AccountResponse> withdraw(String id, BigDecimal amount) {
        return Mono.defer(() -> apply(id, policy.validateAmount(amount), TransactionType.WITHDRAWAL,
            null, null, Instant.now())).as(transactions::transactional).map(mapper::toResponse);
    }

    public Mono<TransferResponse> transfer(TransferRequest request) {
        return Mono.defer(() -> {
            if (request.sourceAccountId().equals(request.destinationAccountId()))
                return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Accounts must differ"));
            BigDecimal amount = policy.validateAmount(request.amount());
            Instant now = Instant.now();
            String transferId = UUID.randomUUID().toString();
            return apply(request.sourceAccountId(), amount, TransactionType.TRANSFER_OUT,
                request.destinationAccountId(), transferId, now)
                .flatMap(source -> apply(request.destinationAccountId(), amount, TransactionType.TRANSFER_IN,
                    source.id(), transferId, now)
                    .map(destination -> new TransferResponse(transferId, mapper.toResponse(source),
                        mapper.toResponse(destination))));
        }).as(transactions::transactional);
    }

    public Flux<TransactionResponse> history(String id) {
        return find(id).flatMapMany(account -> ledger.findByAccountIdOrderByCreatedAtDesc(id))
            .map(t -> new TransactionResponse(t.id(), t.accountId(), t.type().name(), t.amount(),
                t.fee(), t.balanceAfter(), t.relatedAccountId(), t.transferId(), t.createdAt().atOffset(ZoneOffset.UTC)));
    }

    public Mono<BalanceResponse> balance(String id) {
        return find(id).map(account -> new BalanceResponse(account.id(), account.balance(), "PEN"));
    }

    private Mono<Account> apply(String id, BigDecimal amount, TransactionType type,
            String related, String transferId, Instant now) {
        LocalDate date = now.atZone(ZONE).toLocalDate();
        Instant start = date.withDayOfMonth(1).atStartOfDay(ZONE).toInstant();
        Instant end = date.withDayOfMonth(1).plusMonths(1).atStartOfDay(ZONE).toInstant();
        return find(id).flatMap(account -> products.find(account.accountType(), account.profile())
            .flatMap(product -> ledger.countByAccountIdAndTypeInAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                id, COUNTED, start, end).flatMap(count -> {
                    BigDecimal fee = policy.calculateFee(account, product, count, date);
                    boolean debit = type == TransactionType.WITHDRAWAL || type == TransactionType.TRANSFER_OUT;
                    BigDecimal balance = policy.calculateBalance(account.balance(), amount, fee, debit);
                    Account updated = new Account(account.id(), account.customerId(), account.accountType(),
                        account.profile(), balance, account.holderIds(), account.authorizedSignerIds(),
                        account.movementDay(), account.status(), account.createdAt(), now, account.version());
                    return accounts.save(updated).flatMap(saved -> ledger.insert(new AccountTransaction(
                        UUID.randomUUID().toString(), id, type, amount, fee, balance, related, transferId, now))
                        .thenReturn(saved));
                })));
    }

    private Mono<Account> find(String id) {
        return accounts.findById(id).switchIfEmpty(Mono.error(
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found")));
    }
}
