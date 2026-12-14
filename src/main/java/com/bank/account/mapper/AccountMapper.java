package com.bank.account.mapper;

import com.bank.account.api.model.AccountResponse;
import com.bank.account.model.Account;
import org.springframework.stereotype.Component;
import java.time.ZoneOffset;

/** Converts persisted accounts into API responses. */
@Component
public class AccountMapper {
    public AccountResponse toResponse(Account account) {
        return new AccountResponse(account.id(), account.customerId(), account.accountType(),
            account.profile(), account.balance(), account.holderIds(), account.authorizedSignerIds(),
            account.movementDay(), account.status(), account.createdAt().atOffset(ZoneOffset.UTC),
            account.updatedAt().atOffset(ZoneOffset.UTC));
    }
}
