package com.anurag.offlinemesh.service;

import com.anurag.offlinemesh.crypto.CryptoService;
import com.anurag.offlinemesh.entity.Account;
import com.anurag.offlinemesh.entity.AccountPublicKey;
import com.anurag.offlinemesh.repository.AccountRepository;
import com.anurag.offlinemesh.repository.AccountPublicKeyRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountPublicKeyRepository keyRepository;
    private final CryptoService cryptoService;

    public AccountService(
            AccountRepository accountRepository,
            AccountPublicKeyRepository keyRepository,
            CryptoService cryptoService) {

        this.accountRepository = accountRepository;
        this.keyRepository = keyRepository;
        this.cryptoService = cryptoService;
    }

    @Transactional
    public Account createAccount(
            String holderName,
            String vpa,
            BigDecimal initialBalance) {

        if (holderName == null || holderName.isBlank()) {
            throw new IllegalArgumentException(
                    "Account holder name is required");
        }

        if (vpa == null || vpa.isBlank()) {
            throw new IllegalArgumentException("VPA is required");
        }

        if (initialBalance == null ||
                initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Initial balance cannot be negative");
        }

        String normalizedVpa = vpa.trim().toLowerCase();

        if (accountRepository.existsByVpa(normalizedVpa)) {
            throw new IllegalArgumentException(
                    "VPA already registered");
        }

        Account account = new Account(
                holderName.trim(),
                normalizedVpa,
                initialBalance
        );

        Account savedAccount = accountRepository.save(account);

        registerPublicKey(savedAccount);

        return savedAccount;
    }

    @Transactional
    public void registerPublicKey(String vpa) {

        Account account = accountRepository
                .findByVpa(vpa.trim().toLowerCase())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Account not found"));

        registerPublicKey(account);
    }

    private void registerPublicKey(Account account) {

        if (keyRepository.existsByAccount_Vpa(account.getVpa())) {
            return;
        }

        try {
            var keyPair = cryptoService.generateRsaKeyPair();

            String encodedPublicKey =
                    cryptoService.encodePublicKey(
                            keyPair.getPublic()
                    );

            AccountPublicKey accountPublicKey =
                    new AccountPublicKey(
                            account,
                            encodedPublicKey
                    );

            keyRepository.save(accountPublicKey);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "RSA key generation failed", e);
        }
    }

    @Transactional(readOnly = true)
    public Account getAccount(String vpa) {

        return accountRepository.findByVpa(
                        vpa.trim().toLowerCase())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Account not found"));
    }

    @Transactional(readOnly = true)
    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }
}