package com.anurag.offlinemesh.dto;

public record EncryptedPaymentPayload(

        String version,

        String algorithm,

        String encryptedSessionKey,

        String iv,

        String ciphertext

) {
}