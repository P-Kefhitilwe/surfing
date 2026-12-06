package com.surfing.dto;

import java.util.List;

public class PagedFileDto {
    public List<FileDto> content;
    public long totalElements;
    public int totalPages;
    public int number;
    public int size;
}