package com.anurag.offlinemesh.controller;

import com.anurag.offlinemesh.dto.PaymentResponse;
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

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @RequestBody CreatePaymentRequest request) {

        PaymentTransaction transaction =
                paymentService.createOfflinePayment(
                        request.senderVpa(),
                        request.receiverVpa(),
                        request.amount(),
                        request.idempotencyKey(),
                        request.deviceCode()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(PaymentResponse.from(transaction));
    }

    @PostMapping("/{reference}/settle")
    public ResponseEntity<PaymentResponse> settlePayment(
            @PathVariable String reference) {

        PaymentTransaction transaction =
                paymentService.settlePayment(reference);

        return ResponseEntity.ok(
                PaymentResponse.from(transaction)
        );
    }

    public record CreatePaymentRequest(
            String senderVpa,
            String receiverVpa,
            BigDecimal amount,
            String idempotencyKey,
            String deviceCode
    ) {
    }
}