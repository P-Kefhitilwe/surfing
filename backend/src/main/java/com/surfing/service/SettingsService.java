package com.surfing.service;

import com.surfing.dto.SettingsDto;
import com.surfing.entity.ApplicationSetting;
import com.surfing.repository.ApplicationSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Service
@Transactional
public class SettingsService {

    private final ApplicationSettingRepository settingRepo;
    private final EngineIpcClient engine;

    public SettingsService(ApplicationSettingRepository settingRepo, EngineIpcClient engine) {
        this.settingRepo = settingRepo;
        this.engine = engine;
    }

    public SettingsDto getSettings() {
        Map<String, String> map = new HashMap<>();
        settingRepo.findAll().forEach(s -> map.put(s.getSettingKey(), s.getSettingValue()));
        return toDto(map);
    }

    public SettingsDto updateSettings(SettingsDto dto) {
        if (dto.maxActiveTorrents < 1 || dto.maxActiveTorrents > 50) throw new IllegalArgumentException("maxActiveTorrents must be 1..50");
        if (dto.maxConnectionsPerTorrent < 1 || dto.maxConnectionsPerTorrent > 500) throw new IllegalArgumentException("maxConnectionsPerTorrent must be 1..500");
        if (dto.downloadBandwidthLimit < 0 || dto.uploadBandwidthLimit < 0) throw new IllegalArgumentException("bandwidth limits must be >= 0");
        if (dto.downloadTokenLifetimeMinutes < 1 || dto.downloadTokenLifetimeMinutes > 1440) throw new IllegalArgumentException("downloadTokenLifetimeMinutes must be 1..1440");
        if (dto.freeSpaceWarningThreshold < 0) throw new IllegalArgumentException("freeSpaceWarningThreshold must be >= 0");
        Map<String, String> updates = new HashMap<>();
        updates.put("downloadDirectory", dto.downloadDirectory == null ? "" : dto.downloadDirectory);
        updates.put("incompleteDirectory", dto.incompleteDirectory == null ? "" : dto.incompleteDirectory);
        updates.put("completedDirectory", dto.completedDirectory == null ? "" : dto.completedDirectory);
        updates.put("maxActiveTorrents", String.valueOf(dto.maxActiveTorrents));
        updates.put("maxConnectionsPerTorrent", String.valueOf(dto.maxConnectionsPerTorrent));
        updates.put("downloadBandwidthLimit", String.valueOf(dto.downloadBandwidthLimit));
        updates.put("uploadBandwidthLimit", String.valueOf(dto.uploadBandwidthLimit));
        updates.put("freeSpaceWarningThreshold", String.valueOf(dto.freeSpaceWarningThreshold));
        updates.put("downloadTokenLifetimeMinutes", String.valueOf(dto.downloadTokenLifetimeMinutes));

        updates.forEach((key, value) -> {
            ApplicationSetting s = settingRepo.findBySettingKey(key)
                .orElseGet(() -> {
                    ApplicationSetting ns = new ApplicationSetting();
                    ns.setSettingKey(key);
                    return ns;
                });
            s.setSettingValue(value);
            s.setUpdatedAt(Instant.now().toString());
            settingRepo.save(s);
        });

        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("downloadDirectory", dto.downloadDirectory);
            payload.put("incompleteDirectory", dto.incompleteDirectory);
            payload.put("completedDirectory", dto.completedDirectory);
            payload.put("maxActiveTorrents", dto.maxActiveTorrents);
            payload.put("maxConnectionsPerTorrent", dto.maxConnectionsPerTorrent);
            payload.put("downloadBandwidthLimit", dto.downloadBandwidthLimit);
            payload.put("uploadBandwidthLimit", dto.uploadBandwidthLimit);
            engine.call("SET_SETTINGS", payload);
        } catch (Exception ignored) {
            // Best-effort push to engine; DB is source of truth
        }

        return toDto(updates);
    }

    private SettingsDto toDto(Map<String, String> map) {
        SettingsDto dto = new SettingsDto();
        dto.downloadDirectory = map.getOrDefault("downloadDirectory", "");
        dto.incompleteDirectory = map.getOrDefault("incompleteDirectory", "");
        dto.completedDirectory = map.getOrDefault("completedDirectory", "");
        dto.maxActiveTorrents = parseInt(map.get("maxActiveTorrents"), 2);
        dto.maxConnectionsPerTorrent = parseInt(map.get("maxConnectionsPerTorrent"), 8);
        dto.downloadBandwidthLimit = parseLong(map.get("downloadBandwidthLimit"), 0);
        dto.uploadBandwidthLimit = parseLong(map.get("uploadBandwidthLimit"), 0);
        dto.freeSpaceWarningThreshold = parseLong(map.get("freeSpaceWarningThreshold"), 10737418240L);
        dto.downloadTokenLifetimeMinutes = parseInt(map.get("downloadTokenLifetimeMinutes"), 60);
        return dto;
    }

    private int parseInt(String v, int def) {
        try { return Integer.parseInt(v); } catch (Exception e) { return def; }
    }
    private long parseLong(String v, long def) {
        try { return Long.parseLong(v); } catch (Exception e) { return def; }
    }
}
