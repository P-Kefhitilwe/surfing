package com.surfing.service;

import com.surfing.dto.DownloadTokenResponse;
import com.surfing.entity.DownloadToken;
import com.surfing.entity.TorrentFile;
import com.surfing.repository.DownloadTokenRepository;
import com.surfing.repository.TorrentFileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.time.Instant;

@Service
public class DownloadService {

    private final DownloadTokenRepository tokenRepo;
    private final TorrentFileRepository fileRepo;

    @Value("${app.download-directory:./downloads}")
    private String downloadDirectory;

    private final SettingsService settingsService;

    public DownloadService(DownloadTokenRepository tokenRepo, TorrentFileRepository fileRepo, SettingsService settingsService) {
        this.tokenRepo = tokenRepo;
        this.fileRepo = fileRepo;
        this.settingsService = settingsService;
    }

    @Transactional
    public DownloadTokenResponse createDownloadToken(String fileId) {
        TorrentFile file = fileRepo.findById(fileId)
            .orElseThrow(() -> new IllegalArgumentException("File not found: " + fileId));
        DownloadToken token = new DownloadToken();
        token.setFileId(file.getId());
        token.setTokenHash(java.util.UUID.randomUUID().toString());
        token.setExpiresAt(Instant.now().plusSeconds(3600).toString());
        tokenRepo.save(token);
        DownloadTokenResponse dto = new DownloadTokenResponse();
        dto.token = token.getTokenHash();
        dto.expiresAt = token.getExpiresAt();
        return dto;
    }

    @Transactional
    public void revokeToken(String tokenId) {
        DownloadToken t = tokenRepo.findById(tokenId)
            .orElseThrow(() -> new IllegalArgumentException("Token not found"));
        t.setRevokedAt(Instant.now().toString());
        tokenRepo.save(t);
    }

    public void serveFile(String tokenHash, HttpServletRequest request, HttpServletResponse response) throws IOException {
        DownloadToken t = tokenRepo.findByTokenHashAndRevokedAtNull(tokenHash)
            .orElseThrow(() -> new IllegalArgumentException("Invalid or revoked token"));

        Instant expires = Instant.parse(t.getExpiresAt());
        if (Instant.now().isAfter(expires)) {
            throw new IllegalArgumentException("Token expired");
        }

        TorrentFile tf = fileRepo.findById(t.getFileId())
            .orElseThrow(() -> new IllegalArgumentException("File not found for token"));

        File file = resolveFile(tf.getRelativePath());
        if (!file.exists() || !file.isFile()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "File not found on disk");
            return;
        }

        long length = file.length();
        String range = request.getHeader("Range");
        long start = 0;
        long end = length - 1;

        if (range != null && range.startsWith("bytes=")) {
            String[] parts = range.substring(6).split("-", 2);
            if (!parts[0].isBlank()) start = Long.parseLong(parts[0]);
            if (parts.length > 1 && !parts[1].isBlank()) end = Long.parseLong(parts[1]);
            if (end >= length) end = length - 1;
            if (start > end || start < 0) {
                response.setStatus(HttpServletResponse.SC_REQUESTED_RANGE_NOT_SATISFIABLE);
                response.setHeader("Content-Range", "bytes */" + length);
                return;
            }
            response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
        } else {
            response.setStatus(HttpServletResponse.SC_OK);
        }

        long contentLength = end - start + 1;
        response.setContentType("application/octet-stream");
        response.setHeader("Accept-Ranges", "bytes");
        response.setHeader("Content-Length", String.valueOf(contentLength));
        response.setHeader("Content-Disposition", "attachment; filename=\"" + file.getName().replace("\"", "") + "\"");
        if (response.getStatus() == HttpServletResponse.SC_PARTIAL_CONTENT) {
            response.setHeader("Content-Range", "bytes " + start + "-" + end + "/" + length);
        }

        if ("HEAD".equalsIgnoreCase(request.getMethod())) {
            return;
        }

        try (RandomAccessFile raf = new RandomAccessFile(file, "r"); OutputStream out = response.getOutputStream()) {
            raf.seek(start);
            byte[] buffer = new byte[8192];
            long remaining = contentLength;
            while (remaining > 0) {
                int read = raf.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                if (read == -1) break;
                out.write(buffer, 0, read);
                remaining -= read;
            }
            out.flush();
        }
    }

    private File resolveFile(String relativePath) {
        var settings = settingsService.getSettings();
        String configured = settings.downloadDirectory;
        String completed = settings.completedDirectory;
        String incomplete = settings.incompleteDirectory;
        File base = new File((configured == null || configured.isBlank()) ? downloadDirectory : configured);
        File candidate = findInBase(base, relativePath);
        if (candidate.exists()) return candidate;
        if (completed != null && !completed.isBlank()) {
            File c = findInBase(new File(completed), relativePath);
            if (c.exists()) return c;
        }
        if (incomplete != null && !incomplete.isBlank()) {
            File c = findInBase(new File(incomplete), relativePath);
            if (c.exists()) return c;
        }
        return candidate;
    }

    private File findInBase(File base, String relativePath) {
        File candidate = new File(base, relativePath);
        File byName = new File(base, new File(relativePath).getName());
        File chosen = candidate.exists() ? candidate : byName;
        try {
            String basePath = base.getCanonicalPath();
            String chosenPath = chosen.getCanonicalPath();
            if (!chosenPath.startsWith(basePath)) return new File(base, "__invalid__");
        } catch (IOException ignored) { return new File(base, "__invalid__"); }
        return chosen;
    }
}
