package com.surfing.dto;

public class SettingsDto {
    public String downloadDirectory;
    public String incompleteDirectory;
    public String completedDirectory;
    public int maxActiveTorrents;
    public int maxConnectionsPerTorrent;
    public long downloadBandwidthLimit;
    public long uploadBandwidthLimit;
    public long freeSpaceWarningThreshold;
    public int downloadTokenLifetimeMinutes;
}