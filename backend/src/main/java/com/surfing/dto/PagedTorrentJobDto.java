package com.surfing.dto;

import java.util.List;

public class PagedTorrentJobDto {
    public List<TorrentJobDto> content;
    public long totalElements;
    public int totalPages;
    public int number;
    public int size;
}