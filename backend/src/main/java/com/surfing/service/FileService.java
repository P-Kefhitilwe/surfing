package com.surfing.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.surfing.dto.FileDto;
import com.surfing.dto.PagedFileDto;
import com.surfing.entity.TorrentFile;
import com.surfing.repository.TorrentFileRepository;
import com.surfing.repository.ApplicationSettingRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class FileService {

    private final TorrentFileRepository fileRepo;
    private final ApplicationSettingRepository settingsRepo;

    public FileService(TorrentFileRepository fileRepo, ApplicationSettingRepository settingsRepo) {
        this.fileRepo = fileRepo;
        this.settingsRepo = settingsRepo;
    }

    public List<FileDto> listFileDtosByJobId(String jobId) {
        return fileRepo.findByJobId(jobId).stream().map(this::toDto).toList();
    }

    public PagedFileDto listFiles(String jobId, int page, int size) {
        if (jobId != null && !jobId.isBlank()) {
            List<FileDto> files = listFileDtosByJobId(jobId);
            PagedFileDto result = new PagedFileDto();
            result.content = files;
            result.totalElements = files.size();
            result.totalPages = files.isEmpty() ? 0 : 1;
            result.number = 0;
            result.size = files.size();
            return result;
        }
        Page<TorrentFile> p = fileRepo.findAll(PageRequest.of(page, size));
        return toPagedDto(p);
    }

    public FileDto getFile(String id) {
        TorrentFile f = fileRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("File not found: " + id));
        return toDto(f);
    }

    public List<TorrentFile> getFilesByJobId(String jobId) {
        return fileRepo.findByJobId(jobId);
    }

    @Transactional
    public void deleteFile(String id, boolean confirm) {
        if (!confirm) {
            throw new IllegalArgumentException("Confirmation required to delete file");
        }
        if (!fileRepo.existsById(id)) {
            throw new IllegalArgumentException("File not found: " + id);
        }
        fileRepo.deleteById(id);
    }

    @Transactional
    public List<TorrentFile> syncFilesFromMetadata(String jobId, JsonNode filesNode) {
        List<TorrentFile> existing = fileRepo.findByJobId(jobId);
        fileRepo.deleteAll(existing);

        List<TorrentFile> saved = new ArrayList<>();
        if (filesNode == null || !filesNode.isObject()) return saved;

        List<String> keys = new ArrayList<>();
        filesNode.fieldNames().forEachRemaining(keys::add);
        keys.sort(Comparator.comparingInt(k -> {
            try { return Integer.parseInt(k.replace("file_", "")); } catch (Exception e) { return Integer.MAX_VALUE; }
        }));

        for (String key : keys) {
            JsonNode f = filesNode.path(key);
            TorrentFile tf = new TorrentFile();
            tf.setJobId(jobId);
            tf.setRelativePath(f.path("path").asText(""));
            tf.setFileSize(f.path("size").asLong(0));
            tf.setDownloadedSize(f.path("downloaded").asLong(0));
            tf.setSelected(f.path("selected").asBoolean(false));
            tf.setCompletionStatus(f.path("completionStatus").asText("NOT_STARTED"));
            saved.add(fileRepo.save(tf));
        }
        return saved;
    }

    @Transactional
    public void updateSelection(String jobId, List<Integer> selectedIndices) {
        List<TorrentFile> files = fileRepo.findByJobId(jobId);
        for (int i = 0; i < files.size(); i++) {
            files.get(i).setSelected(selectedIndices.contains(i));
        }
        fileRepo.saveAll(files);
    }

    @Transactional
    public void moveCompletedFiles(String jobId) {
        String completedDir = settingsRepo.findBySettingKey("completedDirectory").map(s -> s.getSettingValue()).orElse("");
        String downloadDir = settingsRepo.findBySettingKey("downloadDirectory").map(s -> s.getSettingValue()).orElse("");
        if (completedDir == null || completedDir.isBlank() || downloadDir == null || downloadDir.isBlank()) return;
        Path base = Path.of(downloadDir);
        Path targetBase = Path.of(completedDir);
        List<TorrentFile> files = fileRepo.findByJobId(jobId);
        for (TorrentFile f : files) {
            try {
                Path src = base.resolve(f.getRelativePath());
                if (!Files.exists(src)) src = base.resolve(Path.of(f.getRelativePath()).getFileName().toString());
                if (!Files.exists(src)) continue;
                Path dest = targetBase.resolve(f.getRelativePath());
                Files.createDirectories(dest.getParent() == null ? targetBase : dest.getParent());
                Files.move(src, dest, StandardCopyOption.REPLACE_EXISTING);
                f.setCompletionStatus("COMPLETED");
            } catch (IOException ignored) {
                // best-effort move
            }
        }
        fileRepo.saveAll(files);
    }

    private PagedFileDto toPagedDto(Page<TorrentFile> p) {
        PagedFileDto result = new PagedFileDto();
        result.content = p.getContent().stream().map(this::toDto).toList();
        result.totalElements = p.getTotalElements();
        result.totalPages = p.getTotalPages();
        result.number = p.getNumber();
        result.size = p.getSize();
        return result;
    }

    private FileDto toDto(TorrentFile f) {
        FileDto dto = new FileDto();
        dto.id = f.getId();
        dto.jobId = f.getJobId();
        dto.relativePath = f.getRelativePath();
        dto.fileSize = f.getFileSize();
        dto.downloadedSize = f.getDownloadedSize();
        dto.selected = f.isSelected();
        dto.completionStatus = f.getCompletionStatus();
        return dto;
    }
}
