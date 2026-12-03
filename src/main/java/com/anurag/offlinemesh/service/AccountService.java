package com.anurag.offlinemesh.service;

import com.anurag.offlinemesh.entity.Account;
import com.anurag.offlinemesh.repository.AccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountService {

    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional
    public Account createAccount(String holderName, String vpa, BigDecimal initialBalance) {

        if (holderName == null || holderName.isBlank()) {
            throw new IllegalArgumentException("Account holder name is required");
        }

        if (vpa == null || vpa.isBlank()) {
            throw new IllegalArgumentException("VPA is required");
        }

        if (initialBalance == null || initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Initial balance cannot be negative");
        }

        String normalizedVpa = vpa.trim().toLowerCase();

        if (accountRepository.existsByVpa(normalizedVpa)) {
            throw new IllegalArgumentException("VPA already registered");
        }

        Account account = new Account(
                holderName.trim(),
                normalizedVpa,
                initialBalance
        );

        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public Account getAccount(String vpa) {

        return accountRepository.findByVpa(vpa.trim().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    @Transactional(readOnly = true)
    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }
}