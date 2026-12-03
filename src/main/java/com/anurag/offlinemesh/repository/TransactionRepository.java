package com.anurag.offlinemesh.repository;

import com.anurag.offlinemesh.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TransactionRepository
        extends JpaRepository<PaymentTransaction, Long> {

    Optional<PaymentTransaction> findByTransactionReference(
            String transactionReference
    );

    Optional<PaymentTransaction> findByIdempotencyKey(
            String idempotencyKey
    );

    List<PaymentTransaction> findBySenderVpaOrReceiverVpaOrderByCreatedAtDesc(
            String senderVpa,
            String receiverVpa
    );
}