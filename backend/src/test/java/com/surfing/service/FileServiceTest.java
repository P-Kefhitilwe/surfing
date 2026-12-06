package com.surfing.service;

import com.surfing.entity.ApplicationSetting;
import com.surfing.entity.TorrentFile;
import com.surfing.repository.ApplicationSettingRepository;
import com.surfing.repository.TorrentFileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FileServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void moveCompletedFilesMovesFileAndMarksCompleted() throws Exception {
        TorrentFileRepository fileRepo = mock(TorrentFileRepository.class);
        ApplicationSettingRepository settingsRepo = mock(ApplicationSettingRepository.class);
        FileService service = new FileService(fileRepo, settingsRepo);

        Path downloadDir = tempDir.resolve("dl");
        Path completedDir = tempDir.resolve("done");
        Files.createDirectories(downloadDir);
        Files.writeString(downloadDir.resolve("hello.txt"), "hi");

        TorrentFile f = new TorrentFile();
        f.setId("f1");
        f.setJobId("j1");
        f.setRelativePath("hello.txt");
        f.setCompletionStatus("NOT_STARTED");

        when(fileRepo.findByJobId("j1")).thenReturn(List.of(f));
        ApplicationSetting dl = new ApplicationSetting(); dl.setSettingKey("downloadDirectory"); dl.setSettingValue(downloadDir.toString());
        ApplicationSetting cd = new ApplicationSetting(); cd.setSettingKey("completedDirectory"); cd.setSettingValue(completedDir.toString());
        when(settingsRepo.findBySettingKey("downloadDirectory")).thenReturn(Optional.of(dl));
        when(settingsRepo.findBySettingKey("completedDirectory")).thenReturn(Optional.of(cd));

        service.moveCompletedFiles("j1");

        assertTrue(Files.exists(completedDir.resolve("hello.txt")));
        assertFalse(Files.exists(downloadDir.resolve("hello.txt")));
        assertEquals("COMPLETED", f.getCompletionStatus());
        verify(fileRepo).saveAll(anyList());
    }
}
