package com.example.programmingcontests.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ImageFileStorageTest {

    @TempDir
    Path dir;

    private ImageFileStorage storage;

    @BeforeEach
    void setUp() {
        storage = new ImageFileStorage(dir.toString());
    }

    private static byte[] withHead(int... head) {
        byte[] bytes = new byte[head.length + 8];
        for (int i = 0; i < head.length; i++) {
            bytes[i] = (byte) head[i];
        }
        for (int i = head.length; i < bytes.length; i++) {
            bytes[i] = 0x01;
        }
        return bytes;
    }

    @Test
    void detectImageType_jpeg() {
        assertEquals(Optional.of(ImageType.JPEG), storage.detectImageType(withHead(0xFF, 0xD8, 0xFF, 0xE0)));
    }

    @Test
    void detectImageType_png() {
        assertEquals(Optional.of(ImageType.PNG),
                storage.detectImageType(withHead(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)));
    }

    @Test
    void detectImageType_gif87a() {
        assertEquals(Optional.of(ImageType.GIF), storage.detectImageType(withHead('G', 'I', 'F', '8', '7', 'a')));
    }

    @Test
    void detectImageType_gif89a() {
        assertEquals(Optional.of(ImageType.GIF), storage.detectImageType(withHead('G', 'I', 'F', '8', '9', 'a')));
    }

    @Test
    void detectImageType_webp() {
        assertEquals(Optional.of(ImageType.WEBP),
                storage.detectImageType(withHead('R', 'I', 'F', 'F', 0x10, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P')));
    }

    @Test
    void detectImageType_textWithPngName_isEmpty() {
        assertTrue(storage.detectImageType("hello".getBytes()).isEmpty());
    }

    @Test
    void detectImageType_tooShort_isEmpty() {
        assertTrue(storage.detectImageType(new byte[] {(byte) 0xFF}).isEmpty());
    }

    @Test
    void save_thenLoad_returnsSameBytes() {
        ImageFileStorage nested = new ImageFileStorage(dir.resolve("sub").toString());
        byte[] content = {1, 2, 3};

        nested.save("a.png", content);

        assertTrue(Files.exists(dir.resolve("sub").resolve("a.png")));
        assertArrayEquals(content, nested.load("a.png").orElseThrow());
    }

    @Test
    void delete_removesFile() {
        storage.save("a.png", new byte[] {1});

        storage.delete("a.png");

        assertFalse(Files.exists(dir.resolve("a.png")));
    }

    @Test
    void delete_missingFile_doesNothing() {
        storage.delete("missing.png");
    }

    @Test
    void load_missingFile_isEmpty() {
        assertTrue(storage.load("missing.png").isEmpty());
    }

    @Test
    void save_pathTraversal_throws() {
        assertThrows(IllegalArgumentException.class, () -> storage.save("../x.png", new byte[] {1}));
    }

    @Test
    void save_writeFails_leavesNoFile() throws Exception {
        // 保存先の名前が中身のあるディレクトリだと、書き込みも後始末の削除も失敗する
        Path target = Files.createDirectory(dir.resolve("blocked"));
        Files.writeString(target.resolve("keep.txt"), "x");

        UncheckedIOException e = assertThrows(UncheckedIOException.class,
                () -> storage.save("blocked", new byte[] {1, 2, 3}));

        assertFalse(Files.isRegularFile(target));
        assertTrue(e.getCause().getSuppressed().length > 0);
    }
}
