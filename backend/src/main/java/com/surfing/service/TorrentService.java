package com.surfing.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.surfing.dto.PagedTorrentJobDto;
import com.surfing.dto.TorrentJobDto;
import com.surfing.entity.TorrentJob;
import com.surfing.repository.TorrentJobRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@Transactional
public class TorrentService {

    private final TorrentJobRepository jobRepo;
    private final EngineIpcClient engine;
    private final FileService fileService;

    public TorrentService(TorrentJobRepository jobRepo, EngineIpcClient engine, FileService fileService) {
        this.jobRepo = jobRepo;
        this.engine = engine;
        this.fileService = fileService;
    }

    public PagedTorrentJobDto listTorrents(int page, int size) {
        Page<TorrentJob> jobs = jobRepo.findAllByOrderByUpdatedAtDesc(PageRequest.of(page, size));
        PagedTorrentJobDto result = new PagedTorrentJobDto();
        result.content = jobs.getContent().stream().map(this::toDto).toList();
        result.totalElements = jobs.getTotalElements();
        result.totalPages = jobs.getTotalPages();
        result.number = jobs.getNumber();
        result.size = jobs.getSize();
        return result;
    }

    public TorrentJobDto submitTorrent(String source) {
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("source is required");
        }
        String sourceType = source.startsWith("magnet:") ? "MAGNET" : "TORRENT_FILE";
        TorrentJob job = new TorrentJob();
        job.setSourceType(sourceType);
        job.setSourceReference(source);
        job.setInfohash("");
        job.setName(sourceType.equals("MAGNET") ? "Magnet torrent" : "Torrent file");
        job.setStatus("QUEUED");
        job.setTotalSize(0);
        job.setDownloadedSize(0);
        job.setProgress(0.0);
        job.setDownloadSpeed(0);
        job.setUploadSpeed(0);
        jobRepo.save(job);

        try {
            String op = sourceType.equals("MAGNET") ? "ADD_MAGNET" : "ADD_TORRENT_FILE";
            Map<String, String> payload = sourceType.equals("MAGNET")
                ? Map.of("magnetUri", source, "jobId", job.getId())
                : Map.of("filePath", source, "jobId", job.getId());
            JsonNode resp = engine.call(op, payload);
            if (resp.path("success").asBoolean(false)) {
                JsonNode result = resp.path("result");
                job.setName(result.path("name").asText(job.getName()));
                job.setStatus("FETCHING_METADATA");
                job.setErrorMessage(null);
            } else {
                job.setStatus("FAILED");
                job.setErrorMessage(resp.path("error").path("message").asText("Engine rejected request"));
            }
            jobRepo.save(job);
        } catch (Exception e) {
            job.setErrorMessage(e.getMessage());
            job.setStatus("FAILED");
            jobRepo.save(job);
        }
        return toDto(job);
    }

    public TorrentJobDto getTorrent(String id) {
        TorrentJob job = jobRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Torrent not found: " + id));
        refreshFromEngine(job);
        return toDto(job);
    }

    private void refreshFromEngine(TorrentJob job) {
        String status = job.getStatus();
        if (!List.of("FETCHING_METADATA", "DOWNLOADING", "PAUSED", "VERIFYING", "COMPLETED").contains(status)) {
            return;
        }
        try {
            JsonNode resp = engine.call("GET_TRANSFER_STATUS", Map.of("jobId", job.getId()));
            if (resp.path("success").asBoolean(false)) {
                JsonNode r = resp.path("result");
                String engineStatus = r.path("status").asText(status);
                String prev = job.getStatus();
                job.setStatus(engineStatus);
                job.setProgress(r.path("progress").asDouble(job.getProgress()));
                job.setDownloadedSize(r.path("downloadedBytes").asLong(job.getDownloadedSize()));
                long total = r.path("totalBytes").asLong(job.getTotalSize());
                if (total > 0) job.setTotalSize(total);
                job.setDownloadSpeed(r.path("downloadSpeed").asLong(job.getDownloadSpeed()));
                job.setUploadSpeed(r.path("uploadSpeed").asLong(job.getUploadSpeed()));
                if (r.has("errorMessage") && !r.path("errorMessage").asText("").isBlank()) {
                    job.setErrorMessage(r.path("errorMessage").asText());
                }
                jobRepo.save(job);
                if ("COMPLETED".equals(engineStatus) && !"COMPLETED".equals(prev)) {
                    try { fileService.moveCompletedFiles(job.getId()); } catch (Exception ignored) {}
                }
            }
        } catch (Exception ignored) {
            // Keep DB state if engine is temporarily unavailable
        }
    }

    public TorrentJobDto inspectTorrent(String id) {
        TorrentJob job = jobRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Torrent not found: " + id));
        job.setStatus("FETCHING_METADATA");
        jobRepo.save(job);
        try {
            JsonNode resp = engine.call("GET_METADATA", Map.of("jobId", id));
            if (resp.path("success").asBoolean(false)) {
                JsonNode result = resp.path("result");
                String infohash = normalizeInfohash(result.path("infohash").asText(job.getInfohash()));
                String name = result.path("name").asText(job.getName());
                long totalSize = result.path("totalSize").asLong(job.getTotalSize());
                job.setInfohash(infohash == null ? "" : infohash);
                job.setName(name == null ? job.getName() : name);
                job.setTotalSize(totalSize);
                JsonNode files = result.path("files");
                if (files.isObject() && files.size() > 0) {
                    fileService.syncFilesFromMetadata(id, files);
                }
                job.setErrorMessage(null);
            } else {
                job.setErrorMessage(resp.path("error").path("message").asText("Metadata not available"));
            }
            jobRepo.save(job);
        } catch (Exception e) {
            job.setErrorMessage(e.getMessage());
            job.setStatus("FAILED");
            jobRepo.save(job);
        }
        return toDto(job);
    }

    public TorrentJobDto selectFiles(String id, List<Integer> fileIndices) {
        TorrentJob job = jobRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Torrent not found: " + id));
        try {
            JsonNode resp = engine.call("SELECT_FILES", Map.of("jobId", id, "fileIndices", fileIndices));
            if (resp.path("success").asBoolean(false)) {
                fileService.updateSelection(id, fileIndices);
                job.setStatus("METADATA_READY");
                job.setErrorMessage(null);
            } else {
                job.setErrorMessage(resp.path("error").path("message").asText("Select files failed"));
            }
        } catch (Exception e) {
            job.setErrorMessage(e.getMessage());
            job.setStatus("FAILED");
        }
        jobRepo.save(job);
        return toDto(job);
    }

    public TorrentJobDto startTransfer(String id) {
        TorrentJob job = jobRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Torrent not found: " + id));
        try {
            JsonNode resp = engine.call("START_TRANSFER", Map.of("jobId", id));
            if (resp.path("success").asBoolean(false)) {
                job.setStatus("DOWNLOADING");
                job.setErrorMessage(null);
            } else {
                job.setStatus("FAILED");
                job.setErrorMessage(resp.path("error").path("message").asText("Start failed"));
            }
        } catch (Exception e) {
            job.setErrorMessage(e.getMessage());
            job.setStatus("FAILED");
        }
        jobRepo.save(job);
        return toDto(job);
    }

    public TorrentJobDto pauseTransfer(String id) {
        TorrentJob job = jobRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Torrent not found: " + id));
        try {
            engine.call("PAUSE_TRANSFER", Map.of("jobId", id));
            job.setStatus("PAUSED");
        } catch (Exception e) {
            job.setErrorMessage(e.getMessage());
            job.setStatus("FAILED");
        }
        jobRepo.save(job);
        return toDto(job);
    }

    public TorrentJobDto resumeTransfer(String id) {
        TorrentJob job = jobRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Torrent not found: " + id));
        try {
            engine.call("RESUME_TRANSFER", Map.of("jobId", id));
            job.setStatus("DOWNLOADING");
        } catch (Exception e) {
            job.setErrorMessage(e.getMessage());
            job.setStatus("FAILED");
        }
        jobRepo.save(job);
        return toDto(job);
    }

    public TorrentJobDto cancelTransfer(String id) {
        TorrentJob job = jobRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Torrent not found: " + id));
        try {
            engine.call("CANCEL_TRANSFER", Map.of("jobId", id));
            job.setStatus("CANCELLED");
        } catch (Exception e) {
            job.setErrorMessage(e.getMessage());
        }
        jobRepo.save(job);
        return toDto(job);
    }

    public void removeTorrent(String id) {
        TorrentJob job = jobRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Torrent not found: " + id));
        try { engine.call("REMOVE_TRANSFER", Map.of("jobId", id)); } catch (Exception ignored) {}
        jobRepo.delete(job);
    }

    private TorrentJobDto toDto(TorrentJob j) {
        TorrentJobDto dto = new TorrentJobDto();
        dto.id = j.getId();
        dto.infohash = normalizeInfohash(j.getInfohash());
        dto.sourceType = j.getSourceType();
        dto.sourceReference = j.getSourceReference();
        dto.name = j.getName();
        dto.status = j.getStatus();
        dto.totalSize = j.getTotalSize();
        dto.downloadedSize = j.getDownloadedSize();
        dto.progress = j.getProgress();
        dto.downloadSpeed = j.getDownloadSpeed();
        dto.uploadSpeed = j.getUploadSpeed();
        dto.createdAt = j.getCreatedAt();
        dto.updatedAt = j.getUpdatedAt();
        dto.errorMessage = j.getErrorMessage();
        return dto;
    }

    private String normalizeInfohash(String raw) {
        if (raw == null) return "";
        String s = raw.trim().toLowerCase();
        if (s.matches("[0-9a-f]{40}") || s.matches("[0-9a-f]{64}")) return s;
        // Attempt to salvage raw bytes accidentally encoded as UTF-8/ISO chars
        byte[] bytes = raw.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
        if (bytes.length == 20 || bytes.length == 32) {
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) sb.append(String.format("%02x", b));
            String hex = sb.toString();
            if (hex.matches("[0-9a-f]{40}") || hex.matches("[0-9a-f]{64}")) return hex;
        }
        return s;
    }
}
