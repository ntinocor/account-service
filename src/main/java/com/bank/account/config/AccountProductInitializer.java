package com.bank.account.config;

import com.bank.account.api.model.AccountType;
import com.bank.account.api.model.AccountProfile;
import com.bank.account.model.AccountProduct;
import com.bank.account.repository.AccountProductRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DuplicateKeyException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

/** Seeds missing products without replacing existing commercial conditions. */
@Configuration
public class AccountProductInitializer {
    @Bean
    ApplicationRunner seedAccountProducts(AccountProductRepository repository) {
        return args -> Flux.fromIterable(List.of(
            product(AccountType.SAVINGS, AccountProfile.STANDARD, 0, 0, 20, 10, 3, 0, false),
            product(AccountType.CURRENT, AccountProfile.STANDARD, 0, 15, null, 8, 4, 0, false),
            product(AccountType.FIXED_TERM, AccountProfile.STANDARD, 500, 0, 1, 1, 0, 0, false),
            product(AccountType.SAVINGS, AccountProfile.VIP, 0, 0, 30, 20, 2, 1000, true),
            product(AccountType.CURRENT, AccountProfile.PYME, 0, 0, null, 30, 2, 0, true)
        )).concatMap(product -> repository.existsById(product.id())
            .flatMap(exists -> exists ? Mono.empty() : repository.insert(product))
            .onErrorResume(DuplicateKeyException.class, error -> Mono.empty()))
            .then().block(Duration.ofSeconds(30));
    }

    private AccountProduct product(AccountType type, AccountProfile profile,
            long opening, long maintenance, Integer limit, int free,
            long fee, long average, boolean card) {
        return new AccountProduct(type.name() + "_" + profile.name(), type, profile, "PEN",
            BigDecimal.valueOf(opening), BigDecimal.valueOf(maintenance), limit, free,
            BigDecimal.valueOf(fee), BigDecimal.valueOf(average), card);
    }
}
