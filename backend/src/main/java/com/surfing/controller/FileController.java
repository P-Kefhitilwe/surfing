package com.surfing.controller;

import com.surfing.dto.FileDto;
import com.surfing.dto.PagedFileDto;
import com.surfing.service.FileService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @GetMapping
    public ResponseEntity<PagedFileDto> listFiles(
            @RequestParam(required = false) String jobId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(fileService.listFiles(jobId, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FileDto> getFile(@PathVariable String id) {
        return ResponseEntity.ok(fileService.getFile(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFile(@PathVariable String id,
                                           @RequestParam(defaultValue = "false") boolean confirm) {
        fileService.deleteFile(id, confirm);
        return ResponseEntity.noContent().build();
    }
}