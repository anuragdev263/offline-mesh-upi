package com.anurag.offlinemesh.dto;

import com.anurag.offlinemesh.entity.PaymentTransaction;
import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        String transactionReference,
        String senderVpa,
        String receiverVpa,
        BigDecimal amount,
        String status,
        Instant createdAt,
        Instant settledAt
) {
    public static PaymentResponse from(PaymentTransaction transaction) {

        return new PaymentResponse(
                transaction.getTransactionReference(),
                transaction.getSender().getVpa(),
                transaction.getReceiver().getVpa(),
                transaction.getAmount(),
                transaction.getStatus().name(),
                transaction.getCreatedAt(),
                transaction.getSettledAt()
        );
    }
}