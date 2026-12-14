package com.bank.account.model;

import com.bank.account.api.model.AccountType;
import com.bank.account.api.model.AccountProfile;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;
import java.math.BigDecimal;

/** Configurable commercial conditions for an account product. */
@Document("account_products")
public record AccountProduct(
    @Id String id, AccountType accountType, AccountProfile profile,
    String currency,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal minimumOpeningAmount,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal monthlyMaintenanceFee,
    Integer monthlyMovementLimit, int freeMonthlyTransactions,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal extraTransactionFee,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal minimumMonthlyAverageBalance,
    boolean requiresCreditCard
) {}
