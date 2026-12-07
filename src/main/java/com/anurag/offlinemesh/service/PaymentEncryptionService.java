package com.anurag.offlinemesh.service;

import com.anurag.offlinemesh.crypto.CryptoService;
import com.anurag.offlinemesh.dto.EncryptedPaymentPayload;
import com.anurag.offlinemesh.entity.AccountPublicKey;
import com.anurag.offlinemesh.entity.PaymentTransaction;
import com.anurag.offlinemesh.repository.AccountPublicKeyRepository;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;

import java.nio.charset.StandardCharsets;
import java.security.PublicKey;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class PaymentEncryptionService {

    private final CryptoService cryptoService;

    private final AccountPublicKeyRepository keyRepository;

    private final ObjectMapper objectMapper;

    public PaymentEncryptionService(
            CryptoService cryptoService,
            AccountPublicKeyRepository keyRepository,
            ObjectMapper objectMapper) {

        this.cryptoService = cryptoService;
        this.keyRepository = keyRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public String encryptPayment(PaymentTransaction transaction)
            throws Exception {

        // STEP 1: Find receiver's public key

        String receiverVpa =
                transaction.getReceiver().getVpa();

        AccountPublicKey accountPublicKey =
                keyRepository.findByAccount_Vpa(receiverVpa)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Receiver public key not found"
                                ));

        // STEP 2: Reconstruct RSA public key

        PublicKey receiverPublicKey =
                cryptoService.decodePublicKey(
                        accountPublicKey.getPublicKey()
                );

        // STEP 3: Prepare payment information

        Map<String, Object> paymentData = new LinkedHashMap<>();

        paymentData.put(
                "transactionReference",
                transaction.getTransactionReference()
        );

        paymentData.put(
                "senderVpa",
                transaction.getSender().getVpa()
        );

        paymentData.put(
                "receiverVpa",
                receiverVpa
        );

        paymentData.put(
                "amount",
                transaction.getAmount()
        );

        paymentData.put(
                "createdAt",
                transaction.getCreatedAt().toString()
        );

        String originalPayload =
                objectMapper.writeValueAsString(paymentData);

        // STEP 4: Generate AES session key

        SecretKey aesKey =
                cryptoService.generateAesKey();

        // STEP 5: Generate GCM IV

        byte[] iv = cryptoService.generateIv();

        // STEP 6: Encrypt payment data

        String ciphertext = cryptoService.encrypt(
                originalPayload,
                aesKey,
                iv
        );

        // STEP 7: Encrypt AES key using receiver RSA public key

        String encryptedSessionKey =
                cryptoService.encryptSessionKey(
                        aesKey,
                        receiverPublicKey
                );

        // STEP 8: Construct encrypted envelope

        EncryptedPaymentPayload encryptedPayload =
                new EncryptedPaymentPayload(
                        "1.0",
                        "AES-256-GCM + RSA-OAEP-SHA256",
                        encryptedSessionKey,
                        Base64.getEncoder().encodeToString(iv),
                        ciphertext
                );

        // STEP 9: Convert envelope into JSON

        return objectMapper.writeValueAsString(
                encryptedPayload
        );
    }
}