package com.bank.account.model;

import com.bank.account.api.model.AccountType;
import com.bank.account.api.model.AccountProfile;
import com.bank.account.api.model.AccountStatus;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Bank account aggregate; version prevents lost updates. */
@Document("accounts")
public record Account(
    @Id String id, String customerId, AccountType accountType,
    AccountProfile profile, @Field(targetType = FieldType.DECIMAL128) BigDecimal balance,
    List<String> holderIds, List<String> authorizedSignerIds, Integer movementDay,
    AccountStatus status, Instant createdAt, Instant updatedAt, @Version Long version
) {}
