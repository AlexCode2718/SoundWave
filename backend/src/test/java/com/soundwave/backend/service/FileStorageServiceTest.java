package com.soundwave.backend.service;

import com.soundwave.backend.config.UploadProperties;
import com.soundwave.backend.exception.InvalidFileException;
import com.soundwave.backend.service.impl.FileStorageServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private FileStorageServiceImpl storage;

    @BeforeEach
    void setUp() {
        UploadProperties properties = new UploadProperties();
        properties.setDir(tempDir.toString());
        properties.setMaxImageSize(1024);
        storage = new FileStorageServiceImpl(properties);
    }

    @Test
    void storesImageAndReturnsPublicUrl() {
        MockMultipartFile file = new MockMultipartFile("file", "cover.png", "image/png",
                new byte[]{1, 2, 3});

        String url = storage.storeImage(file);

        assertTrue(url.startsWith("/api/v1/files/"));
        assertTrue(url.endsWith(".png"));
        String filename = url.substring("/api/v1/files/".length());
        assertTrue(Files.exists(tempDir.resolve(filename)));
    }

    @Test
    void storesAudioWithAllowedExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "track.MP3", "audio/mpeg",
                new byte[]{1, 2, 3});

        String url = storage.storeAudio(file);

        assertTrue(url.endsWith(".mp3"), "расширение должно нормализоваться в нижний регистр");
    }

    @Test
    void rejectsWrongExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "script.exe", "image/png",
                new byte[]{1});
        assertThrows(InvalidFileException.class, () -> storage.storeImage(file));
    }

    @Test
    void rejectsWrongContentType() {
        MockMultipartFile file = new MockMultipartFile("file", "cover.png",
                "application/octet-stream", new byte[]{1});
        assertThrows(InvalidFileException.class, () -> storage.storeImage(file));
    }

    @Test
    void rejectsTooLargeFile() {
        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png",
                new byte[2048]);
        assertThrows(InvalidFileException.class, () -> storage.storeImage(file));
    }

    @Test
    void rejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.png", "image/png",
                new byte[0]);
        assertThrows(InvalidFileException.class, () -> storage.storeImage(file));
    }

    @Test
    void deleteIfUploadedRemovesFile() {
        MockMultipartFile file = new MockMultipartFile("file", "a.mp3", "audio/mpeg",
                new byte[]{1, 2, 3});
        String url = storage.storeAudio(file);

        storage.deleteIfUploaded(url);

        String filename = url.substring("/api/v1/files/".length());
        assertFalse(Files.exists(tempDir.resolve(filename)));
    }

    @Test
    void deleteIfUploadedIgnoresExternalUrls() {
        assertDoesNotThrow(() -> storage.deleteIfUploaded("https://example.com/a.mp3"));
        assertDoesNotThrow(() -> storage.deleteIfUploaded(null));
        assertDoesNotThrow(() -> storage.deleteIfUploaded(""));
    }
}