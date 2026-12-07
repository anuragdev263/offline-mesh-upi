package com.anurag.offlinemesh.service;

import com.anurag.offlinemesh.crypto.CryptoService;
import com.anurag.offlinemesh.entity.Account;
import com.anurag.offlinemesh.entity.AccountPublicKey;
import com.anurag.offlinemesh.repository.AccountRepository;
import com.anurag.offlinemesh.repository.AccountPublicKeyRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.KeyPair;
import java.util.HashMap;
import java.util.Map;

@Service
public class KeyManagementService {

    private final AccountRepository accountRepository;
    private final AccountPublicKeyRepository keyRepository;
    private final CryptoService cryptoService;

    public KeyManagementService(
            AccountRepository accountRepository,
            AccountPublicKeyRepository keyRepository,
            CryptoService cryptoService) {

        this.accountRepository = accountRepository;
        this.keyRepository = keyRepository;
        this.cryptoService = cryptoService;
    }

    @Transactional
    public Map<String, Object> generateAccountKeys(String vpa)
            throws Exception {

        if (vpa == null || vpa.isBlank()) {
            throw new IllegalArgumentException("VPA is required");
        }

        String normalizedVpa = vpa.trim().toLowerCase();

        Account account = accountRepository.findByVpa(normalizedVpa)
                .orElseThrow(() ->
                        new IllegalArgumentException("Account not found"));

        if (keyRepository.existsByAccount_Vpa(normalizedVpa)) {
            throw new IllegalStateException(
                    "Keys already exist for this account"
            );
        }

        KeyPair keyPair = cryptoService.generateRsaKeyPair();

        String publicKey = cryptoService.encodePublicKey(
                keyPair.getPublic()
        );

        String privateKey = cryptoService.encodePrivateKey(
                keyPair.getPrivate()
        );

        AccountPublicKey accountPublicKey =
                new AccountPublicKey(account, publicKey);

        keyRepository.save(accountPublicKey);

        Map<String, Object> response = new HashMap<>();

        response.put("message", "RSA keys generated successfully");
        response.put("vpa", normalizedVpa);
        response.put("publicKey", publicKey);
        response.put("privateKey", privateKey);

        return response;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPublicKey(String vpa) {

        if (vpa == null || vpa.isBlank()) {
            throw new IllegalArgumentException("VPA is required");
        }

        AccountPublicKey key = keyRepository
                .findByAccount_Vpa(vpa.trim().toLowerCase())
                .orElseThrow(() ->
                        new IllegalArgumentException("Public key not found"));

        return Map.of(
                "vpa", key.getAccount().getVpa(),
                "publicKey", key.getPublicKey()
        );
    }
}