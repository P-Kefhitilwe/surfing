package com.surfing.controller;

import com.surfing.service.UpdateService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/system/update")
public class UpdateController {

    private final UpdateService updateService;

    public UpdateController(UpdateService updateService) {
        this.updateService = updateService;
    }

    @GetMapping("/check")
    public ResponseEntity<Map<String, Object>> checkForUpdates() {
        return ResponseEntity.ok(updateService.checkForUpdates());
    }

    @PostMapping("/download")
    public ResponseEntity<Map<String, Object>> downloadUpdate() throws IOException, InterruptedException {
        Map<String, Object> info = updateService.checkForUpdates();
        String downloadUrl = (String) info.get("downloadUrl");
        if (downloadUrl == null || downloadUrl.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No download URL available"));
        }

        Path downloads = Path.of(System.getProperty("user.home"), "Downloads", "SURFING");
        Files.createDirectories(downloads);
        Path target = downloads.resolve("SURFING-Setup-latest.exe");

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(downloadUrl))
                .GET()
                .build();

        HttpResponse<Path> response = client.send(request, HttpResponse.BodyHandlers.ofFile(target));
        if (response.statusCode() == 200) {
            return ResponseEntity.ok(Map.of(
                "downloaded", true,
                "path", target.toString(),
                "sizeBytes", Files.size(target)
            ));
        }
        return ResponseEntity.status(response.statusCode()).body(Map.of("error", "Download failed: " + response.statusCode()));
    }
}
