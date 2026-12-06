package com.surfing.dto;

import java.util.UUID;

public class TorrentJobDto {
    public String id;
    public String infohash;
    public String sourceType;
    public String sourceReference;
    public String name;
    public String status;
    public long totalSize;
    public long downloadedSize;
    public double progress;
    public long downloadSpeed;
    public long uploadSpeed;
    public String createdAt;
    public String updatedAt;
    public String errorMessage;
}