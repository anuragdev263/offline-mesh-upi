package com.anurag.offlinemesh.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "mesh_devices",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_mesh_device_code",
                columnNames = "device_code"
        )
)
public class MeshDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "device_code", nullable = false, unique = true)
    private String deviceCode;

    @Column(nullable = false)
    private String deviceName;

    @Column(nullable = false)
    private boolean bridge;

    @Column(nullable = false)
    private boolean online;

    @Column(nullable = false)
    private int packetCount;

    private Instant lastSeen;

    protected MeshDevice() {
    }

    public MeshDevice(String deviceCode, String deviceName, boolean bridge) {
        this.deviceCode = deviceCode;
        this.deviceName = deviceName;
        this.bridge = bridge;
        this.online = false;
        this.packetCount = 0;
    }

    @PrePersist
    protected void onCreate() {
        lastSeen = Instant.now();
    }

    public Long getId() { return id; }
    public String getDeviceCode() { return deviceCode; }
    public String getDeviceName() { return deviceName; }
    public boolean isBridge() { return bridge; }
    public boolean isOnline() { return online; }
    public int getPacketCount() { return packetCount; }
    public Instant getLastSeen() { return lastSeen; }

    public void setOnline(boolean online) {
        this.online = online;
        this.lastSeen = Instant.now();
    }

    public void setPacketCount(int packetCount) {
        this.packetCount = packetCount;
    }
}