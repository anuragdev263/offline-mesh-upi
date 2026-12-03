package com.anurag.offlinemesh.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "mesh_packets",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_mesh_packet_id",
                columnNames = "packet_id"
        )
)
public class MeshPacket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "packet_id", nullable = false, unique = true)
    private String packetId;

    @Column(nullable = false)
    private String senderVpa;

    @Column(nullable = false)
    private String receiverVpa;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 5000)
    private String encryptedPayload;

    @Column(nullable = false)
    private int ttl;

    @Column(nullable = false)
    private Instant createdAt;

    protected MeshPacket() {
    }

    public MeshPacket(
            String senderVpa,
            String receiverVpa,
            BigDecimal amount,
            String encryptedPayload,
            int ttl
    ) {
        this.packetId = UUID.randomUUID().toString();
        this.senderVpa = senderVpa;
        this.receiverVpa = receiverVpa;
        this.amount = amount;
        this.encryptedPayload = encryptedPayload;
        this.ttl = ttl;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getPacketId() {
        return packetId;
    }

    public String getSenderVpa() {
        return senderVpa;
    }

    public String getReceiverVpa() {
        return receiverVpa;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getEncryptedPayload() {
        return encryptedPayload;
    }

    public int getTtl() {
        return ttl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void decreaseTtl() {
        if (ttl > 0) {
            ttl--;
        }
    }
}