package com.surfing.controller;

import com.surfing.service.EngineIpcClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
public class SystemController {
    private final EngineIpcClient engine;

    public SystemController(EngineIpcClient engine) {
        this.engine = engine;
    }

    @GetMapping("/system/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    @GetMapping("/system/status")
    public ResponseEntity<Map<String, Object>> systemStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("backendStatus", "UP");
        status.put("engineStatus", engine.isEngineAvailable() ? "UP" : "DOWN");
        status.put("databaseStatus", "UP");
        status.put("storageStatus", "OK");
        status.put("activeTransferCount", 0);
        status.put("availableStorageBytes", 0L);
        status.put("version", "1.0.0");
        return ResponseEntity.ok(status);
    }
}