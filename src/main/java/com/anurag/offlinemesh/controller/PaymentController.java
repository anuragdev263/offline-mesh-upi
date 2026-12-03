package com.anurag.offlinemesh.controller;

import com.anurag.offlinemesh.entity.PaymentTransaction;
import com.anurag.offlinemesh.service.PaymentService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Create an offline payment
    @PostMapping
    public ResponseEntity<PaymentTransaction> createPayment(
            @RequestBody CreatePaymentRequest request) {

        PaymentTransaction transaction =
                paymentService.createOfflinePayment(
                        request.senderVpa(),
                        request.receiverVpa(),
                        request.amount(),
                        request.idempotencyKey()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(transaction);
    }

    // Settle a pending payment
    @PostMapping("/{reference}/settle")
    public ResponseEntity<PaymentTransaction> settlePayment(
            @PathVariable String reference) {

        PaymentTransaction transaction =
                paymentService.settlePayment(reference);

        return ResponseEntity.ok(transaction);
    }

    // Request data structure
    public record CreatePaymentRequest(
            String senderVpa,
            String receiverVpa,
            BigDecimal amount,
            String idempotencyKey
    ) {
    }
}