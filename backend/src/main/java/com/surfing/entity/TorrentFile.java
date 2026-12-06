package com.surfing.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "torrent_file")
public class TorrentFile {
    @Id
    @Column(name = "id", length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "job_id", nullable = false)
    private String jobId;

    @Column(name = "relative_path", nullable = false)
    private String relativePath;

    @Column(name = "file_size", nullable = false, columnDefinition = "INTEGER")
    private long fileSize = 0;

    @Column(name = "downloaded_size", nullable = false, columnDefinition = "INTEGER")
    private long downloadedSize = 0;

    @Column(name = "selected", nullable = false, columnDefinition = "INTEGER")
    private boolean selected = false;

    @Column(name = "completion_status", nullable = false)
    private String completionStatus = "NOT_STARTED";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }
    public String getRelativePath() { return relativePath; }
    public void setRelativePath(String relativePath) { this.relativePath = relativePath; }
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    public long getDownloadedSize() { return downloadedSize; }
    public void setDownloadedSize(long downloadedSize) { this.downloadedSize = downloadedSize; }
    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }
    public String getCompletionStatus() { return completionStatus; }
    public void setCompletionStatus(String completionStatus) { this.completionStatus = completionStatus; }
}