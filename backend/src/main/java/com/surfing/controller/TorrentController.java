package com.surfing.controller;

import com.surfing.dto.ErrorResponse;
import com.surfing.dto.PagedTorrentJobDto;
import com.surfing.dto.SelectFilesRequest;
import com.surfing.dto.TorrentJobDto;
import com.surfing.entity.TorrentJob;
import com.surfing.repository.TorrentJobRepository;
import com.surfing.service.FileService;
import com.surfing.service.TorrentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/torrents")
public class TorrentController {

    private final TorrentService torrentService;
    private final FileService fileService;

    public TorrentController(TorrentService torrentService, FileService fileService) {
        this.torrentService = torrentService;
        this.fileService = fileService;
    }

    @GetMapping
    public ResponseEntity<PagedTorrentJobDto> listTorrents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(torrentService.listTorrents(page, size));
    }

    @PostMapping(consumes = {"multipart/form-data"})
    public ResponseEntity<TorrentJobDto> submitTorrentFile(@RequestParam("file") org.springframework.web.multipart.MultipartFile file) throws java.io.IOException {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("file is required");
        java.nio.file.Path dir = java.nio.file.Path.of(System.getProperty("java.io.tmpdir"), "surfing-uploads");
        java.nio.file.Files.createDirectories(dir);
        java.nio.file.Path target = dir.resolve(java.util.UUID.randomUUID() + "-" + java.util.Objects.requireNonNullElse(file.getOriginalFilename(), "upload.torrent"));
        file.transferTo(target.toFile());
        return ResponseEntity.status(202).body(torrentService.submitTorrent(target.toString()));
    }

    @PostMapping(consumes = {"application/json"})
    public ResponseEntity<TorrentJobDto> submitTorrent(@RequestBody com.surfing.dto.SubmitTorrentRequest request) {
        return ResponseEntity.status(202).body(torrentService.submitTorrent(request.source));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TorrentJobDto> getTorrent(@PathVariable String id) {
        return ResponseEntity.ok(torrentService.getTorrent(id));
    }

    @PostMapping("/{id}/inspect")
    public ResponseEntity<TorrentJobDto> inspectTorrent(@PathVariable String id) {
        return ResponseEntity.status(202).body(torrentService.inspectTorrent(id));
    }

    @GetMapping("/{id}/files")
    public ResponseEntity<java.util.List<com.surfing.dto.FileDto>> listTorrentFiles(@PathVariable String id) {
        return ResponseEntity.ok(fileService.listFileDtosByJobId(id));
    }

    @PostMapping("/{id}/select-files")
    public ResponseEntity<TorrentJobDto> selectFiles(@PathVariable String id,
                                                     @RequestBody SelectFilesRequest request) {
        return ResponseEntity.ok(torrentService.selectFiles(id, request.fileIndices));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<TorrentJobDto> startTransfer(@PathVariable String id) {
        return ResponseEntity.ok(torrentService.startTransfer(id));
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<TorrentJobDto> pauseTransfer(@PathVariable String id) {
        return ResponseEntity.ok(torrentService.pauseTransfer(id));
    }

    @PostMapping("/{id}/resume")
    public ResponseEntity<TorrentJobDto> resumeTransfer(@PathVariable String id) {
        return ResponseEntity.ok(torrentService.resumeTransfer(id));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<TorrentJobDto> cancelTransfer(@PathVariable String id) {
        return ResponseEntity.ok(torrentService.cancelTransfer(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeTorrent(@PathVariable String id) {
        torrentService.removeTorrent(id);
        return ResponseEntity.noContent().build();
    }
}