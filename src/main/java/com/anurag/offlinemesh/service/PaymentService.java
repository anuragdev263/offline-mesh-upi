package com.anurag.offlinemesh.service;

import com.anurag.offlinemesh.entity.Account;
import com.anurag.offlinemesh.entity.PaymentTransaction;
import com.anurag.offlinemesh.entity.TransactionStatus;
import com.anurag.offlinemesh.repository.AccountRepository;
import com.anurag.offlinemesh.repository.TransactionRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Service
public class PaymentService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final PaymentEncryptionService paymentEncryptionService;
    private final MeshPacketService meshPacketService;

    @Value("${app.mesh.packet-ttl:5}")
    private int packetTtl;

    public PaymentService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            PaymentEncryptionService paymentEncryptionService,
            MeshPacketService meshPacketService
    ) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.paymentEncryptionService = paymentEncryptionService;
        this.meshPacketService = meshPacketService;
    }

    // STEP 1: Create an offline payment
    @Transactional
    public PaymentTransaction createOfflinePayment(
            String senderVpa,
            String receiverVpa,
            BigDecimal amount,
            String idempotencyKey,
            String deviceCode
    ) {

        // Validate input
        if (senderVpa == null || receiverVpa == null ||
                senderVpa.isBlank() || receiverVpa.isBlank()) {
            throw new IllegalArgumentException(
                    "Sender and receiver VPA are required"
            );
        }

        if (senderVpa.trim().equalsIgnoreCase(receiverVpa.trim())) {
            throw new IllegalArgumentException(
                    "Sender and receiver cannot be the same"
            );
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be greater than zero"
            );
        }

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Idempotency key is required"
            );
        }

        if (deviceCode == null || deviceCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Originating device code is required"
            );
        }

        String normalizedSender = senderVpa.trim().toLowerCase();
        String normalizedReceiver = receiverVpa.trim().toLowerCase();

        // Check duplicate payment request
        var existingTransaction =
                transactionRepository.findByIdempotencyKey(idempotencyKey);

        if (existingTransaction.isPresent()) {
            return existingTransaction.get();
        }

        // Find sender
        Account sender = accountRepository.findByVpa(normalizedSender)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Sender account not found"
                        ));

        // Find receiver
        Account receiver = accountRepository.findByVpa(normalizedReceiver)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Receiver account not found"
                        ));

        // Check account status
        if (!sender.isActive() || !receiver.isActive()) {
            throw new IllegalStateException(
                    "Both accounts must be active"
            );
        }

        // Check sender balance
        if (sender.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException(
                    "Insufficient balance"
            );
        }

        // Create pending transaction
        PaymentTransaction transaction = new PaymentTransaction(
                sender,
                receiver,
                amount,
                idempotencyKey
        );

        // Save transaction first
        PaymentTransaction savedTransaction =
                transactionRepository.saveAndFlush(transaction);

        try {

            // Encrypt payment information
            String encryptedPayload =
                    paymentEncryptionService.encryptPayment(
                            savedTransaction
                    );

            // Create mesh packet and store on originating device
            Map<String, Object> packetResponse =
                    meshPacketService.createPacket(
                            normalizedSender,
                            normalizedReceiver,
                            amount,
                            encryptedPayload,
                            packetTtl,
                            deviceCode.trim()
                    );

            System.out.println(
                    "Payment packet created: "
                            + packetResponse.get("packetId")
            );

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Payment encryption or packet creation failed",
                    exception
            );
        }

        return savedTransaction;
    }

    // STEP 2: Settle payment when connectivity is available
    @Transactional
    public PaymentTransaction settlePayment(String transactionReference) {

        PaymentTransaction transaction =
                transactionRepository
                        .findByTransactionReference(transactionReference)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Transaction not found"
                                ));

        // Prevent duplicate settlement
        if (transaction.getStatus() == TransactionStatus.SETTLED) {
            return transaction;
        }

        if (transaction.getStatus() != TransactionStatus.PENDING) {
            throw new IllegalStateException(
                    "Transaction cannot be settled"
            );
        }

        Account sender = transaction.getSender();
        Account receiver = transaction.getReceiver();

        if (!sender.isActive() || !receiver.isActive()) {
            throw new IllegalStateException(
                    "Account is inactive"
            );
        }

        BigDecimal amount = transaction.getAmount();

        if (sender.getBalance().compareTo(amount) < 0) {

            transaction.setStatus(TransactionStatus.REJECTED);

            return transactionRepository.save(transaction);
        }

        // Transfer money
        sender.setBalance(sender.getBalance().subtract(amount));
        receiver.setBalance(receiver.getBalance().add(amount));

        // Update transaction
        transaction.setStatus(TransactionStatus.SETTLED);
        transaction.setSettledAt(Instant.now());

        accountRepository.save(sender);
        accountRepository.save(receiver);

        return transactionRepository.save(transaction);
    }
}