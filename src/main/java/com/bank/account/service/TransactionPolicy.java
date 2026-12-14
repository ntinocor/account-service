package com.bank.account.service;

import com.bank.account.model.Account;
import com.bank.account.model.AccountProduct;
import com.bank.account.api.model.AccountType;
import com.bank.account.api.model.AccountStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Pure business rules for monetary movements. */
@Component
public class TransactionPolicy {
    public BigDecimal validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive");
        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must have at most two decimal places");
        }
    }

    public BigDecimal calculateFee(Account account, AccountProduct product, long monthlyCount, LocalDate date) {
        if (account.status() != AccountStatus.ACTIVE) reject("Account is closed");
        if (account.accountType() == AccountType.FIXED_TERM &&
                (account.movementDay() == null || date.getDayOfMonth() != account.movementDay()))
            reject("Movement is not allowed on this day");
        if (product.monthlyMovementLimit() != null && monthlyCount >= product.monthlyMovementLimit())
            reject("Monthly movement limit reached");
        return monthlyCount >= product.freeMonthlyTransactions()
            ? product.extraTransactionFee() : BigDecimal.ZERO;
    }

    public BigDecimal calculateBalance(BigDecimal previous, BigDecimal amount, BigDecimal fee, boolean debit) {
        BigDecimal balance = (debit ? previous.subtract(amount) : previous.add(amount)).subtract(fee);
        if (balance.signum() < 0) reject("Insufficient balance");
        return balance;
    }

    private void reject(String message) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
