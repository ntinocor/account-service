package com.bank.account.repository;

import com.bank.account.model.AccountProduct;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

/** Stores commercial product conditions independently of accounts. */
public interface AccountProductRepository extends ReactiveMongoRepository<AccountProduct, String> {}
