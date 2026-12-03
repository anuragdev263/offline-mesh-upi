package com.anurag.offlinemesh.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "mesh_packet_copies",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_packet_device",
                columnNames = {"packet_id", "device_id"}
        )
)
public class MeshPacketCopy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "packet_id", nullable = false)
    private MeshPacket packet;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "device_id", nullable = false)
    private MeshDevice device;

    @Column(nullable = false)
    private Instant receivedAt;

    protected MeshPacketCopy() {
    }

    public MeshPacketCopy(MeshPacket packet, MeshDevice device) {
        this.packet = packet;
        this.device = device;
        this.receivedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public MeshPacket getPacket() {
        return packet;
    }

    public MeshDevice getDevice() {
        return device;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}