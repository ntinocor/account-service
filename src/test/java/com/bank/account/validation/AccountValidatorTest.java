package com.bank.account.validation;
import com.bank.account.api.model.*;
import com.bank.account.client.CustomerClient.CustomerInfo;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AccountValidatorTest {
    private final AccountValidator validator = new AccountValidator();
    private AccountRequest request(AccountType type, AccountProfile profile) {
        return new AccountRequest("c", type, profile, List.of("c"), List.of(), BigDecimal.TEN, null);
    }
    @Test void customerPersonalSavings() {
        assertDoesNotThrow(() -> validator.validate(request(AccountType.SAVINGS, AccountProfile.STANDARD),
            new CustomerInfo("c", "PERSONAL", "ACTIVE")));
    }
    @Test void businessCannotOpenSavings() {
        assertThrows(ResponseStatusException.class, () -> validator.validate(
            request(AccountType.SAVINGS, AccountProfile.STANDARD), new CustomerInfo("c", "BUSINESS", "ACTIVE")));
    }
    @Test void vipRequiresSavings() {
        assertThrows(ResponseStatusException.class, () -> validator.validate(
            request(AccountType.CURRENT, AccountProfile.VIP), new CustomerInfo("c", "PERSONAL", "ACTIVE")));
    }
    @Test void holderRequired() {
        assertThrows(ResponseStatusException.class, () -> validator.validateParties(true, "c", List.of(), List.of()));
    }
    @Test void duplicateParties() {
        assertThrows(ResponseStatusException.class, () -> validator.validateParties(false, "c", List.of("c","c"), List.of()));
    }
}
