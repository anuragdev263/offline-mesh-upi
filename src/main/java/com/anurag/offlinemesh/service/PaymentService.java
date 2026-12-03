package com.anurag.offlinemesh.service;

import com.anurag.offlinemesh.entity.Account;
import com.anurag.offlinemesh.entity.PaymentTransaction;
import com.anurag.offlinemesh.entity.TransactionStatus;
import com.anurag.offlinemesh.repository.AccountRepository;
import com.anurag.offlinemesh.repository.TransactionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class PaymentService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public PaymentService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository
    ) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    // STEP 1: Create an offline payment
    @Transactional
    public PaymentTransaction createOfflinePayment(
            String senderVpa,
            String receiverVpa,
            BigDecimal amount,
            String idempotencyKey
    ) {

        // Validate input
        if (senderVpa == null || receiverVpa == null ||
                senderVpa.isBlank() || receiverVpa.isBlank()) {
            throw new IllegalArgumentException("Sender and receiver VPA are required");
        }

        if (senderVpa.equalsIgnoreCase(receiverVpa)) {
            throw new IllegalArgumentException("Sender and receiver cannot be the same");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency key is required");
        }

        // Check duplicate payment request
        var existingTransaction =
                transactionRepository.findByIdempotencyKey(idempotencyKey);

        if (existingTransaction.isPresent()) {
            return existingTransaction.get();
        }

        // Find sender
        Account sender = accountRepository.findByVpa(
                senderVpa.trim().toLowerCase()
        ).orElseThrow(() ->
                new IllegalArgumentException("Sender account not found"));

        // Find receiver
        Account receiver = accountRepository.findByVpa(
                receiverVpa.trim().toLowerCase()
        ).orElseThrow(() ->
                new IllegalArgumentException("Receiver account not found"));

        // Check account status
        if (!sender.isActive() || !receiver.isActive()) {
            throw new IllegalStateException("Both accounts must be active");
        }

        // Check sender balance at initiation
        if (sender.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException("Insufficient balance");
        }

        // Create transaction without transferring money yet
        PaymentTransaction transaction = new PaymentTransaction(
                sender,
                receiver,
                amount,
                idempotencyKey
        );

        return transactionRepository.save(transaction);
    }

    // STEP 2: Settle the payment when connectivity is available
    @Transactional
    public PaymentTransaction settlePayment(String transactionReference) {

        PaymentTransaction transaction = transactionRepository
                .findByTransactionReference(transactionReference)
                .orElseThrow(() ->
                        new IllegalArgumentException("Transaction not found"));

        // Prevent duplicate settlement
        if (transaction.getStatus() == TransactionStatus.SETTLED) {
            return transaction;
        }

        if (transaction.getStatus() != TransactionStatus.PENDING) {
            throw new IllegalStateException("Transaction cannot be settled");
        }

        Account sender = transaction.getSender();
        Account receiver = transaction.getReceiver();

        if (!sender.isActive() || !receiver.isActive()) {
            throw new IllegalStateException("Account is inactive");
        }

        BigDecimal amount = transaction.getAmount();

        // Check balance again during settlement
        if (sender.getBalance().compareTo(amount) < 0) {
            transaction.setStatus(TransactionStatus.REJECTED);
            throw new IllegalStateException("Insufficient balance at settlement");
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