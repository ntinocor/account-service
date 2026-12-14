package com.bank.account.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;
import java.math.BigDecimal;
import java.time.Instant;

/** Immutable monetary movement and its resulting account balance. */
@Document("transactions")
public record AccountTransaction(
    @Id String id, String accountId, TransactionType type,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal amount,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal fee,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal balanceAfter,
    String relatedAccountId, String transferId, Instant createdAt
) {}
