package com.anurag.offlinemesh.mesh;

import com.anurag.offlinemesh.entity.MeshDevice;
import com.anurag.offlinemesh.entity.MeshPacket;
import com.anurag.offlinemesh.entity.MeshPacketCopy;
import com.anurag.offlinemesh.repository.MeshDeviceRepository;
import com.anurag.offlinemesh.repository.MeshPacketCopyRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GossipService {

    private final MeshDeviceRepository deviceRepository;
    private final MeshPacketCopyRepository copyRepository;

    @Value("${app.mesh.max-packet-age-seconds:86400}")
    private long maxPacketAgeSeconds;

    public GossipService(
            MeshDeviceRepository deviceRepository,
            MeshPacketCopyRepository copyRepository
    ) {
        this.deviceRepository = deviceRepository;
        this.copyRepository = copyRepository;
    }

    @Transactional
    public Map<String, Object> propagate(
            String sourceCode,
            String targetCode
    ) {

        MeshDevice source = deviceRepository.findByDeviceCode(sourceCode)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Source device not found"
                        ));

        MeshDevice target = deviceRepository.findByDeviceCode(targetCode)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Target device not found"
                        ));

        if (source.getId().equals(target.getId())) {
            throw new IllegalArgumentException(
                    "Source and target must be different devices"
            );
        }

        if (!source.isOnline() || !target.isOnline()) {
            throw new IllegalStateException(
                    "Both devices must be active in the mesh"
            );
        }

        List<MeshPacketCopy> sourceCopies =
                copyRepository.findByDevice_DeviceCode(sourceCode);

        int transferred = 0;
        int duplicates = 0;
        int expired = 0;
        int stalePackets = 0;

        Instant now = Instant.now();

        for (MeshPacketCopy copy : sourceCopies) {

            MeshPacket packet = copy.getPacket();

            String packetId = packet.getPacketId();

            // STEP 1: Check remaining TTL

            if (copy.getTtlRemaining() <= 0) {
                expired++;
                continue;
            }

            // STEP 2: Check packet creation time

            Instant createdAt = packet.getCreatedAt();

            if (createdAt == null
                    || createdAt.isAfter(now)
                    || Duration.between(createdAt, now).getSeconds()
                    > maxPacketAgeSeconds) {

                stalePackets++;
                continue;
            }

            // STEP 3: Prevent duplicate packet delivery

            if (copyRepository.existsByPacket_PacketIdAndDevice_DeviceCode(
                    packetId,
                    targetCode
            )) {

                duplicates++;
                continue;
            }

            // STEP 4: Decrease TTL before forwarding

            int remainingTtl = copy.getTtlRemaining() - 1;

            // STEP 5: Create packet copy for target device

            MeshPacketCopy receivedCopy = new MeshPacketCopy(
                    packet,
                    target,
                    remainingTtl
            );

            copyRepository.save(receivedCopy);

            // STEP 6: Update target device packet count

            target.setPacketCount(
                    target.getPacketCount() + 1
            );

            transferred++;
        }

        Map<String, Object> result = new HashMap<>();

        result.put("source", sourceCode);
        result.put("target", targetCode);

        result.put("transferred", transferred);
        result.put("duplicatesSkipped", duplicates);
        result.put("expiredSkipped", expired);
        result.put("stalePacketsSkipped", stalePackets);

        result.put("message", "Gossip propagation completed");

        return result;
    }
}