package com.anurag.offlinemesh.mesh;

import com.anurag.offlinemesh.entity.MeshDevice;
import com.anurag.offlinemesh.entity.MeshPacketCopy;
import com.anurag.offlinemesh.repository.MeshDeviceRepository;
import com.anurag.offlinemesh.repository.MeshPacketCopyRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GossipService {

    private final MeshDeviceRepository deviceRepository;
    private final MeshPacketCopyRepository copyRepository;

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
                        new IllegalArgumentException("Source device not found"));

        MeshDevice target = deviceRepository.findByDeviceCode(targetCode)
                .orElseThrow(() ->
                        new IllegalArgumentException("Target device not found"));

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

        for (MeshPacketCopy copy : sourceCopies) {

            String packetId = copy.getPacket().getPacketId();

            // Check TTL of this particular copy
            if (copy.getTtlRemaining() <= 0) {
                expired++;
                continue;
            }

            // Check duplicate packet
            if (copyRepository.existsByPacket_PacketIdAndDevice_DeviceCode(
                    packetId,
                    targetCode
            )) {
                duplicates++;
                continue;
            }

            // Decrease TTL before forwarding
            int remainingTtl = copy.getTtlRemaining() - 1;

            // Create the new packet copy with decreased TTL
            MeshPacketCopy receivedCopy = new MeshPacketCopy(
                    copy.getPacket(),
                    target,
                    remainingTtl
            );

            copyRepository.save(receivedCopy);

            target.setPacketCount(target.getPacketCount() + 1);

            transferred++;
        }

        Map<String, Object> result = new HashMap<>();

        result.put("source", sourceCode);
        result.put("target", targetCode);
        result.put("transferred", transferred);
        result.put("duplicatesSkipped", duplicates);
        result.put("expiredSkipped", expired);

        return result;
    }
}