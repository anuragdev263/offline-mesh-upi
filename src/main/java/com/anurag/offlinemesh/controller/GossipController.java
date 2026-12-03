package com.anurag.offlinemesh.controller;

import com.anurag.offlinemesh.mesh.GossipService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/mesh")
public class GossipController {

    private final GossipService gossipService;

    public GossipController(GossipService gossipService) {
        this.gossipService = gossipService;
    }

    @PostMapping("/gossip")
    public Map<String, Object> runGossip(
            @RequestBody Map<String, String> request
    ) {
        return gossipService.propagate(
                request.get("source"),
                request.get("target")
        );
    }
}