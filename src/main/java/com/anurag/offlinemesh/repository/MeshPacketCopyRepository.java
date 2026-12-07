package com.anurag.offlinemesh.repository;

import com.anurag.offlinemesh.entity.MeshPacketCopy;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MeshPacketCopyRepository
        extends JpaRepository<MeshPacketCopy, Long> {

    List<MeshPacketCopy> findByPacket_PacketId(String packetId);

    List<MeshPacketCopy> findByDevice_DeviceCode(String deviceCode);

    boolean existsByPacket_PacketIdAndDevice_DeviceCode(
            String packetId,
            String deviceCode
    );
}