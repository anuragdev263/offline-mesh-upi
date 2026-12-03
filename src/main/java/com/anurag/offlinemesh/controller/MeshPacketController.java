package com.anurag.offlinemesh.controller;

import com.anurag.offlinemesh.service.MeshPacketService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/mesh/packets")
public class MeshPacketController {

    private final MeshPacketService meshPacketService;

    public MeshPacketController(MeshPacketService meshPacketService) {
        this.meshPacketService = meshPacketService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createPacket(
            @RequestBody Map<String, Object> request) {

        String senderVpa = (String) request.get("senderVpa");
        String receiverVpa = (String) request.get("receiverVpa");
        BigDecimal amount = new BigDecimal(request.get("amount").toString());
        String encryptedPayload = (String) request.get("encryptedPayload");
        int ttl = Integer.parseInt(request.get("ttl").toString());
        String deviceCode = (String) request.get("deviceCode");

        Map<String, Object> response = meshPacketService.createPacket(
                senderVpa,
                receiverVpa,
                amount,
                encryptedPayload,
                ttl,
                deviceCode
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}