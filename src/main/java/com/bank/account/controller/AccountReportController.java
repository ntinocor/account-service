package com.bank.account.controller;

import com.bank.account.model.Account;
import com.bank.account.model.AccountTransaction;
import com.bank.account.repository.AccountRepository;
import com.bank.account.repository.AccountTransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import java.math.BigDecimal;
import java.time.Instant;

/** Reports movement volume and fees by account product over a half-open interval. */
@RestController
public class AccountReportController {
    private final AccountRepository accounts;
    private final AccountTransactionRepository ledger;

    public AccountReportController(AccountRepository accounts, AccountTransactionRepository ledger) {
        this.accounts = accounts;
        this.ledger = ledger;
    }

    @GetMapping("/api/v1/accounts/reports/products")
    public Flux<ProductReport> report(@RequestParam Instant from, @RequestParam Instant to) {
        if (!from.isBefore(to)) {
            return Flux.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid date interval"));
        }
        return accounts.findAll().concatMap(account ->
            ledger.findByAccountIdOrderByCreatedAtDesc(account.id())
                .filter(m -> !m.createdAt().isBefore(from) && m.createdAt().isBefore(to))
                .reduce(new ProductReport(key(account), 1, 0, BigDecimal.ZERO, BigDecimal.ZERO),
                    (r, m) -> r.plusMovement(m)))
            .groupBy(ProductReport::product)
            .flatMap(group -> group.reduce(ProductReport::merge));
    }

    private String key(Account account) {
        return account.accountType().name() + "_" + account.profile().name();
    }

    public record ProductReport(String product, long accounts, long movements,
                                BigDecimal movementAmount, BigDecimal totalFees) {
        ProductReport plusMovement(AccountTransaction movement) {
            return new ProductReport(product, accounts, movements + 1,
                movementAmount.add(movement.amount()), totalFees.add(movement.fee()));
        }

        ProductReport merge(ProductReport other) {
            return new ProductReport(product, accounts + other.accounts, movements + other.movements,
                movementAmount.add(other.movementAmount), totalFees.add(other.totalFees));
        }
    }
}
