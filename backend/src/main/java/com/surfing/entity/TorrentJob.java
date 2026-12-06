package com.surfing.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "torrent_job")
public class TorrentJob {
    @Id
    @Column(name = "id", length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "infohash", nullable = false)
    private String infohash;

    @Column(name = "source_type", nullable = false)
    private String sourceType;

    @Column(name = "source_reference", nullable = false, columnDefinition = "TEXT")
    private String sourceReference;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "status", nullable = false)
    private String status = "QUEUED";

    @Column(name = "total_size", nullable = false, columnDefinition = "INTEGER")
    private long totalSize = 0;

    @Column(name = "downloaded_size", nullable = false, columnDefinition = "INTEGER")
    private long downloadedSize = 0;

    @Column(name = "progress", nullable = false)
    private double progress = 0.0;

    @Column(name = "download_speed", nullable = false, columnDefinition = "INTEGER")
    private long downloadSpeed = 0;

    @Column(name = "upload_speed", nullable = false, columnDefinition = "INTEGER")
    private long uploadSpeed = 0;

    @Column(name = "created_at", nullable = false)
    private String createdAt = Instant.now().toString();

    @Column(name = "updated_at", nullable = false)
    private String updatedAt = Instant.now().toString();

    @Column(name = "error_message")
    private String errorMessage;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getInfohash() { return infohash; }
    public void setInfohash(String infohash) { this.infohash = infohash; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public String getSourceReference() { return sourceReference; }
    public void setSourceReference(String sourceReference) { this.sourceReference = sourceReference; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public long getTotalSize() { return totalSize; }
    public void setTotalSize(long totalSize) { this.totalSize = totalSize; }
    public long getDownloadedSize() { return downloadedSize; }
    public void setDownloadedSize(long downloadedSize) { this.downloadedSize = downloadedSize; }
    public double getProgress() { return progress; }
    public void setProgress(double progress) { this.progress = progress; }
    public long getDownloadSpeed() { return downloadSpeed; }
    public void setDownloadSpeed(long downloadSpeed) { this.downloadSpeed = downloadSpeed; }
    public long getUploadSpeed() { return uploadSpeed; }
    public void setUploadSpeed(long uploadSpeed) { this.uploadSpeed = uploadSpeed; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}