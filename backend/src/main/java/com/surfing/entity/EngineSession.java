package com.surfing.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "engine_session")
public class EngineSession {
    @Id
    @Column(name = "id", length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "engine_version")
    private String engineVersion;

    @Column(name = "process_id")
    private Integer processId;

    @Column(name = "started_at", nullable = false)
    private String startedAt = Instant.now().toString();

    @Column(name = "last_heartbeat")
    private String lastHeartbeat;

    @Column(name = "status", nullable = false)
    private String status = "STARTING";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getEngineVersion() { return engineVersion; }
    public void setEngineVersion(String engineVersion) { this.engineVersion = engineVersion; }
    public Integer getProcessId() { return processId; }
    public void setProcessId(Integer processId) { this.processId = processId; }
    public String getStartedAt() { return startedAt; }
    public void setStartedAt(String startedAt) { this.startedAt = startedAt; }
    public String getLastHeartbeat() { return lastHeartbeat; }
    public void setLastHeartbeat(String lastHeartbeat) { this.lastHeartbeat = lastHeartbeat; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}