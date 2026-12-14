package com.bank.account.validation;

import com.bank.account.api.model.*;
import com.bank.account.client.CustomerClient.CustomerInfo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.List;

/** Validates product eligibility and immutable account conditions. */
@Component
public class AccountValidator {
    public void validate(AccountRequest request, CustomerInfo customer) {
        boolean personal = "PERSONAL".equals(customer.customerType());
        boolean business = "BUSINESS".equals(customer.customerType());
        if (!personal && !business) reject("Unsupported customer type");
        if (request.accountType() == null || request.profile() == null) reject("Account type and profile are required");
        if (business && request.accountType() != AccountType.CURRENT) reject("Business customers require current accounts");
        if (request.profile() == AccountProfile.VIP && (!personal || request.accountType() != AccountType.SAVINGS))
            reject("VIP requires a personal savings account");
        if (request.profile() == AccountProfile.PYME && (!business || request.accountType() != AccountType.CURRENT))
            reject("PYME requires a business current account");
        if (request.accountType() == AccountType.FIXED_TERM) {
            if (request.movementDay() == null || request.movementDay() < 1 || request.movementDay() > 31)
                reject("Fixed term requires a valid movement day");
        } else if (request.movementDay() != null) reject("Movement day only applies to fixed term accounts");
        BigDecimal amount = request.openingAmount();
        if (amount != null && (amount.signum() < 0 || amount.stripTrailingZeros().scale() > 2))
            reject("Opening amount must be nonnegative with at most two decimals");
        validateParties(personal, customer.id(), request.holderIds(), request.authorizedSignerIds());
    }

    public void validateParties(boolean personal, String customerId, List<String> holders, List<String> signers) {
        if (holders == null || holders.isEmpty()) reject("At least one holder is required");
        if (!holders.contains(customerId)) reject("The owner must be a holder");
        if (holders.stream().anyMatch(id -> id == null || id.isBlank()) ||
            (signers != null && signers.stream().anyMatch(id -> id == null || id.isBlank())))
            reject("Invalid participant identifier");
        if (holders.stream().distinct().count() != holders.size() ||
            (signers != null && signers.stream().distinct().count() != signers.size()))
            reject("Duplicate participant identifier");
        if (personal && (holders.size() != 1 || (signers != null && !signers.isEmpty())))
            reject("Personal accounts require a single owner and no authorized signers");
    }

    private void reject(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
