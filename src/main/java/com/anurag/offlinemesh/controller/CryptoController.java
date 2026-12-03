package com.anurag.offlinemesh.controller;

import com.anurag.offlinemesh.crypto.CryptoService;
import org.springframework.web.bind.annotation.*;

import javax.crypto.SecretKey;
import java.security.KeyPair;
import java.util.Base64;
import java.util.Map;

@RestController
@RequestMapping("/api/crypto")
public class CryptoController {

    private final CryptoService cryptoService;

    public CryptoController(CryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    @GetMapping("/test")
    public Map<String, Object> testEncryption() throws Exception {

        KeyPair rsaKeys = cryptoService.generateRsaKeyPair();

        SecretKey aesKey = cryptoService.generateAesKey();

        byte[] iv = cryptoService.generateIv();

        String original = "Offline Mesh Payment: 500 INR";

        String encrypted = cryptoService.encrypt(
                original, aesKey, iv
        );

        String decrypted = cryptoService.decrypt(
                encrypted, aesKey, iv
        );

        String encryptedAesKey = cryptoService.encryptSessionKey(
                aesKey, rsaKeys.getPublic()
        );

        SecretKey recoveredKey = cryptoService.decryptSessionKey(
                encryptedAesKey, rsaKeys.getPrivate()
        );

        String signature = cryptoService.sign(
                original, rsaKeys.getPrivate()
        );

        boolean signatureValid = cryptoService.verify(
                original, signature, rsaKeys.getPublic()
        );

        return Map.of(
                "originalMessage", original,
                "encryptedMessage", encrypted,
                "decryptedMessage", decrypted,
                "rsaKeyTransportSuccessful",
                java.util.Arrays.equals(
                        aesKey.getEncoded(),
                        recoveredKey.getEncoded()
                ),
                "signatureValid", signatureValid,
                "encryptionSuccessful",
                original.equals(decrypted)
        );
    }
}