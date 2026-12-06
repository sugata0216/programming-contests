package com.example.programmingcontests.util;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ImageFileStorage {

    private final Path dir;

    public ImageFileStorage(@Value("${question-image.dir}") String dir) {
        this.dir = Path.of(dir);
    }

    public Optional<ImageType> detectImageType(byte[] content) {
        if (startsWith(content, 0, 0xFF, 0xD8, 0xFF)) {
            return Optional.of(ImageType.JPEG);
        }
        if (startsWith(content, 0, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) {
            return Optional.of(ImageType.PNG);
        }
        if (startsWith(content, 0, 'G', 'I', 'F', '8', '7', 'a')
                || startsWith(content, 0, 'G', 'I', 'F', '8', '9', 'a')) {
            return Optional.of(ImageType.GIF);
        }
        if (startsWith(content, 0, 'R', 'I', 'F', 'F') && startsWith(content, 8, 'W', 'E', 'B', 'P')) {
            return Optional.of(ImageType.WEBP);
        }
        return Optional.empty();
    }

    public void save(String fileName, byte[] content) {
        Path path = resolve(fileName);
        try {
            Files.createDirectories(dir);
            Files.write(path, content);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException deleteError) {
                e.addSuppressed(deleteError);
            }
            throw new UncheckedIOException(e);
        }
    }

    public void delete(String fileName) {
        Path path = resolve(fileName);
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Optional<byte[]> load(String fileName) {
        Path path = resolve(fileName);
        if (!Files.isRegularFile(path)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readAllBytes(path));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path resolve(String fileName) {
        if (fileName.contains("/") || fileName.contains("\\") || fileName.contains("..")) {
            throw new IllegalArgumentException("不正なファイル名です: " + fileName);
        }
        return dir.resolve(fileName);
    }

    private static boolean startsWith(byte[] content, int offset, int... expected) {
        if (content.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (content[offset + i] != (byte) expected[i]) {
                return false;
            }
        }
        return true;
    }
}
