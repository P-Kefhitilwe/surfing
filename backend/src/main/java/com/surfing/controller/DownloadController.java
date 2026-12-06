package com.surfing.controller;

import com.surfing.dto.DownloadTokenResponse;
import com.surfing.service.DownloadService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/downloads")
public class DownloadController {

    private final DownloadService downloadService;

    public DownloadController(DownloadService downloadService) {
        this.downloadService = downloadService;
    }

    @PostMapping("/{fileId}/token")
    public ResponseEntity<DownloadTokenResponse> createToken(@PathVariable String fileId) {
        return ResponseEntity.status(201).body(downloadService.createDownloadToken(fileId));
    }

    @GetMapping("/{fileId}")
    public void downloadFile(@PathVariable String fileId,
                             @RequestParam("token") String token,
                             HttpServletRequest request,
                             HttpServletResponse response) throws IOException {
        downloadService.serveFile(token, request, response);
    }

    @RequestMapping(value = "/{fileId}", method = RequestMethod.HEAD)
    public void headFile(@PathVariable String fileId,
                         @RequestParam("token") String token,
                         HttpServletRequest request,
                         HttpServletResponse response) throws IOException {
        downloadService.serveFile(token, request, response);
    }

    @DeleteMapping("/tokens/{tokenId}")
    public ResponseEntity<Void> revokeToken(@PathVariable String tokenId) {
        downloadService.revokeToken(tokenId);
        return ResponseEntity.noContent().build();
    }
}
