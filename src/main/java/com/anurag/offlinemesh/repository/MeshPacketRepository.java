package com.anurag.offlinemesh.repository;

import com.anurag.offlinemesh.entity.MeshPacket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MeshPacketRepository
        extends JpaRepository<MeshPacket, Long> {

    Optional<MeshPacket> findByPacketId(String packetId);

}