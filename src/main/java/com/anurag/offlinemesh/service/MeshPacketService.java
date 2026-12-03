package com.anurag.offlinemesh.service;

import com.anurag.offlinemesh.entity.MeshDevice;
import com.anurag.offlinemesh.entity.MeshPacket;
import com.anurag.offlinemesh.entity.MeshPacketCopy;
import com.anurag.offlinemesh.repository.MeshDeviceRepository;
import com.anurag.offlinemesh.repository.MeshPacketRepository;
import com.anurag.offlinemesh.repository.MeshPacketCopyRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
public class MeshPacketService {

    private final MeshPacketRepository packetRepository;
    private final MeshPacketCopyRepository copyRepository;
    private final MeshDeviceRepository deviceRepository;

    public MeshPacketService(
            MeshPacketRepository packetRepository,
            MeshPacketCopyRepository copyRepository,
            MeshDeviceRepository deviceRepository) {

        this.packetRepository = packetRepository;
        this.copyRepository = copyRepository;
        this.deviceRepository = deviceRepository;
    }

    @Transactional
    public Map<String, Object> createPacket(
            String senderVpa,
            String receiverVpa,
            BigDecimal amount,
            String encryptedPayload,
            int ttl,
            String deviceCode) {

        MeshDevice device = deviceRepository.findByDeviceCode(deviceCode)
                .orElseThrow(() ->
                        new IllegalArgumentException("Device not found"));

        if (!device.isOnline()) {
            throw new IllegalArgumentException("Device is offline");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Invalid amount");
        }

        if (ttl <= 0) {
            throw new IllegalArgumentException("TTL must be positive");
        }

        MeshPacket packet = new MeshPacket(
                senderVpa,
                receiverVpa,
                amount,
                encryptedPayload,
                ttl
        );

        MeshPacket savedPacket = packetRepository.save(packet);

        MeshPacketCopy packetCopy =
                new MeshPacketCopy(savedPacket, device);

        copyRepository.save(packetCopy);

        device.setPacketCount(device.getPacketCount() + 1);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Packet created and stored successfully");
        response.put("packetId", savedPacket.getPacketId());
        response.put("deviceCode", deviceCode);
        response.put("packetCount", device.getPacketCount());

        return response;
    }
}