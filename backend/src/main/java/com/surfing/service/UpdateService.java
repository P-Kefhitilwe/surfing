package com.surfing.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class UpdateService {

    private static final String GITHUB_API = "https://api.github.com/repos/P-Kefhitilwe/surfing/releases/latest";

    @Value("${app.version:1.0.0}")
    private String currentVersion;

    public Map<String, Object> checkForUpdates() {
        Map<String, Object> result = new HashMap<>();
        result.put("currentVersion", currentVersion);
        result.put("updateAvailable", false);
        result.put("latestVersion", null);
        result.put("downloadUrl", null);
        result.put("error", null);

        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GITHUB_API))
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "SURFING-Updater")
                    .timeout(java.time.Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                String body = response.body();
                String tagName = extractJsonValue(body, "tag_name");
                String htmlUrl = extractJsonValue(body, "html_url");
                String assetUrl = null;

                // Find installer asset URL
                int assetsIdx = body.indexOf("\"assets\"");
                if (assetsIdx >= 0) {
                    int exeIdx = body.indexOf("SURFING-Setup", assetsIdx);
                    if (exeIdx >= 0) {
                        int urlIdx = body.lastIndexOf("\"browser_download_url\"", exeIdx);
                        if (urlIdx >= 0) {
                            int valStart = body.indexOf(":", urlIdx) + 2;
                            int valEnd = body.indexOf("\"", valStart);
                            if (valEnd > valStart) {
                                assetUrl = body.substring(valStart, valEnd);
                            }
                        }
                    }
                }

                boolean updateAvailable = tagName != null && !tagName.equals(currentVersion);
                result.put("updateAvailable", updateAvailable);
                result.put("latestVersion", tagName != null ? tagName.replace("v", "") : null);
                result.put("downloadUrl", assetUrl != null ? assetUrl : htmlUrl);
                result.put("releaseUrl", htmlUrl);
            } else {
                result.put("error", "GitHub API returned status " + response.statusCode());
            }
        } catch (IOException | InterruptedException e) {
            result.put("error", e.getMessage());
        }
        return result;
    }

    private String extractJsonValue(String json, String key) {
        int idx = json.indexOf("\"" + key + "\"");
        if (idx < 0) return null;
        int colonIdx = json.indexOf(":", idx);
        if (colonIdx < 0) return null;
        int valStart = json.indexOf("\"", colonIdx + 1);
        if (valStart < 0) return null;
        int valEnd = json.indexOf("\"", valStart + 1);
        if (valEnd <= valStart) return null;
        return json.substring(valStart + 1, valEnd);
    }
}
