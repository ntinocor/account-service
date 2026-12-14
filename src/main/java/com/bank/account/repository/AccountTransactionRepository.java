package com.bank.account.repository;

import com.bank.account.model.AccountTransaction;
import com.bank.account.model.TransactionType;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.time.Instant;
import java.util.Collection;

/** Reactive ledger queries for account movement limits and history. */
public interface AccountTransactionRepository extends ReactiveMongoRepository<AccountTransaction, String> {
    Flux<AccountTransaction> findByAccountIdOrderByCreatedAtDesc(String accountId);
    Mono<Long> countByAccountIdAndTypeInAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
        String accountId, Collection<TransactionType> types, Instant start, Instant end);
}
