package com.anurag.offlinemesh.controller;

import com.anurag.offlinemesh.entity.MeshDevice;
import com.anurag.offlinemesh.mesh.MeshDeviceService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mesh/devices")
public class MeshController {

    private final MeshDeviceService meshService;

    public MeshController(MeshDeviceService meshService) {
        this.meshService = meshService;
    }

    @PostMapping
    public MeshDevice registerDevice(@RequestBody Map<String, Object> request) {

        return meshService.registerDevice(
                (String) request.get("deviceCode"),
                (String) request.get("deviceName"),
                Boolean.TRUE.equals(request.get("bridge"))
        );
    }

    @GetMapping
    public List<MeshDevice> getDevices() {
        return meshService.getAllDevices();
    }

    @PutMapping("/{deviceCode}/status")
    public MeshDevice updateStatus(
            @PathVariable String deviceCode,
            @RequestBody Map<String, Boolean> request
    ) {
        return meshService.updateDeviceStatus(
                deviceCode,
                Boolean.TRUE.equals(request.get("online"))
        );
    }
}