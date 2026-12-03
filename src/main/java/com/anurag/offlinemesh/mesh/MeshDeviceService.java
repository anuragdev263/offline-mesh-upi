package com.anurag.offlinemesh.mesh;

import com.anurag.offlinemesh.entity.MeshDevice;
import com.anurag.offlinemesh.repository.MeshDeviceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MeshDeviceService {

    private final MeshDeviceRepository repository;

    public MeshDeviceService(MeshDeviceRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public MeshDevice registerDevice(
            String deviceCode,
            String deviceName,
            boolean bridge
    ) {
        if (deviceCode == null || deviceCode.isBlank()) {
            throw new IllegalArgumentException("Device code is required");
        }

        if (deviceName == null || deviceName.isBlank()) {
            throw new IllegalArgumentException("Device name is required");
        }

        String code = deviceCode.trim().toLowerCase();

        if (repository.existsByDeviceCode(code)) {
            throw new IllegalArgumentException("Device already registered");
        }

        return repository.save(
                new MeshDevice(code, deviceName.trim(), bridge)
        );
    }

    public List<MeshDevice> getAllDevices() {
        return repository.findAll();
    }

    @Transactional
    public MeshDevice updateDeviceStatus(String deviceCode, boolean online) {

        String code = deviceCode.trim().toLowerCase();

        MeshDevice device = repository.findByDeviceCode(code)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Device not found: " + code
                        ));

        device.setOnline(online);

        return repository.save(device);
    }
}