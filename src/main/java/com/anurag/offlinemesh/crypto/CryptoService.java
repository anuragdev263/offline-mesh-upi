package com.anurag.offlinemesh.crypto;

import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.security.spec.MGF1ParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import java.util.Base64;

import java.security.spec.X509EncodedKeySpec;
import java.security.spec.PKCS8EncodedKeySpec;

@Service
public class CryptoService {

    private static final String AES = "AES";
    private static final String RSA = "RSA";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private final SecureRandom secureRandom = new SecureRandom();

    // Generate RSA key pair
    public KeyPair generateRsaKeyPair() throws Exception {

        KeyPairGenerator generator = KeyPairGenerator.getInstance(RSA);

        generator.initialize(2048);

        return generator.generateKeyPair();
    }

    // Generate AES-256 session key
    public SecretKey generateAesKey() throws Exception {

        KeyGenerator generator = KeyGenerator.getInstance(AES);

        generator.init(256);

        return generator.generateKey();
    }

    // Encrypt payment data using AES-GCM
    public String encrypt(String data, SecretKey key, byte[] iv)
            throws Exception {

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);

        GCMParameterSpec spec = new GCMParameterSpec(128, iv);

        cipher.init(Cipher.ENCRYPT_MODE, key, spec);

        byte[] encrypted = cipher.doFinal(data.getBytes());

        return Base64.getEncoder().encodeToString(encrypted);
    }

    // Decrypt payment data
    public String decrypt(String encryptedData, SecretKey key, byte[] iv)
            throws Exception {

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);

        GCMParameterSpec spec = new GCMParameterSpec(128, iv);

        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        byte[] decoded = Base64.getDecoder().decode(encryptedData);

        byte[] decrypted = cipher.doFinal(decoded);

        return new String(decrypted);
    }

    // Encrypt AES session key using RSA-OAEP
    public String encryptSessionKey(
            SecretKey aesKey,
            PublicKey publicKey
    ) throws Exception {

        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");

        OAEPParameterSpec oaepSpec = new OAEPParameterSpec(
                "SHA-256",
                "MGF1",
                MGF1ParameterSpec.SHA256,
                PSource.PSpecified.DEFAULT
        );

        cipher.init(Cipher.ENCRYPT_MODE, publicKey, oaepSpec);

        byte[] encrypted = cipher.doFinal(aesKey.getEncoded());

        return Base64.getEncoder().encodeToString(encrypted);
    }

    // Decrypt AES session key
    public SecretKey decryptSessionKey(
            String encryptedKey,
            PrivateKey privateKey
    ) throws Exception {

        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");

        OAEPParameterSpec oaepSpec = new OAEPParameterSpec(
                "SHA-256",
                "MGF1",
                MGF1ParameterSpec.SHA256,
                PSource.PSpecified.DEFAULT
        );

        cipher.init(Cipher.DECRYPT_MODE, privateKey, oaepSpec);

        byte[] decrypted = cipher.doFinal(
                Base64.getDecoder().decode(encryptedKey)
        );

        return new SecretKeySpec(decrypted, AES);
    }

    // Generate a unique 12-byte GCM IV
    public byte[] generateIv() {

        byte[] iv = new byte[12];

        secureRandom.nextBytes(iv);

        return iv;
    }

    // Sign payment packet
    public String sign(String data, PrivateKey privateKey)
            throws Exception {

        Signature signature = Signature.getInstance("SHA256withRSA");

        signature.initSign(privateKey);

        signature.update(data.getBytes());

        return Base64.getEncoder().encodeToString(
                signature.sign()
        );
    }

    // Verify packet signature
    public boolean verify(
            String data,
            String signedData,
            PublicKey publicKey
    ) throws Exception {

        Signature signature = Signature.getInstance("SHA256withRSA");

        signature.initVerify(publicKey);

        signature.update(data.getBytes());

        return signature.verify(
                Base64.getDecoder().decode(signedData)
        );
    }


    // Convert public key into Base64
    public String encodePublicKey(PublicKey publicKey) {

        return Base64.getEncoder()
                .encodeToString(publicKey.getEncoded());
    }

    // Convert private key into Base64
    public String encodePrivateKey(PrivateKey privateKey) {

        return Base64.getEncoder()
                .encodeToString(privateKey.getEncoded());
    }

    // Reconstruct public key
    public PublicKey decodePublicKey(String encodedKey)
            throws Exception {

        byte[] decoded = Base64.getDecoder().decode(encodedKey);

        KeyFactory factory = KeyFactory.getInstance(RSA);

        return factory.generatePublic(
                new X509EncodedKeySpec(decoded)
        );
    }

    // Reconstruct private key
    public PrivateKey decodePrivateKey(String encodedKey)
            throws Exception {

        byte[] decoded = Base64.getDecoder().decode(encodedKey);

        KeyFactory factory = KeyFactory.getInstance(RSA);

        return factory.generatePrivate(
                new PKCS8EncodedKeySpec(decoded)
        );
    }
}