package com.anurag.offlinemesh.controller;

import com.anurag.offlinemesh.service.KeyManagementService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/keys")
public class KeyManagementController {

    private final KeyManagementService keyManagementService;

    public KeyManagementController(
            KeyManagementService keyManagementService) {

        this.keyManagementService = keyManagementService;
    }

    @PostMapping("/generate/{vpa}")
    public ResponseEntity<Map<String, Object>> generateKeys(
            @PathVariable String vpa) throws Exception {

        return ResponseEntity.ok(
                keyManagementService.generateAccountKeys(vpa)
        );
    }

    @GetMapping("/{vpa}")
    public ResponseEntity<Map<String, Object>> getPublicKey(
            @PathVariable String vpa) {

        return ResponseEntity.ok(
                keyManagementService.getPublicKey(vpa)
        );
    }
}