package org.delcom.ifs25002springbootmonitoringp3k.adapter.storage;

import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalFileStorageTest {

    private static final byte[] CONTENT = "gambar".getBytes(StandardCharsets.UTF_8);

    @Test
    void storeWritesFileWithNormalizedExtension(@TempDir Path tempDir) {
        LocalFileStorage storage = new LocalFileStorage(tempDir.resolve("uploads").toString());

        String stored = storage.store(CONTENT, "Foto.JPG");

        assertTrue(stored.endsWith(".jpg"));
        assertTrue(stored.startsWith(""));
        assertTrue(Files.exists(tempDir.resolve("uploads").resolve(stored)));

        storage.delete(stored);
        assertFalse(Files.exists(tempDir.resolve("uploads").resolve(stored)));
    }

    @Test
    void storeRejectsInvalidFiles(@TempDir Path tempDir) {
        LocalFileStorage storage = new LocalFileStorage(tempDir.toString());

        assertThrows(ValidationException.class, () -> storage.store(null, "a.png"));
        assertThrows(ValidationException.class, () -> storage.store(new byte[0], "a.png"));
        assertThrows(ValidationException.class, () -> storage.store(CONTENT, null));
        assertThrows(ValidationException.class, () -> storage.store(CONTENT, " "));
        assertThrows(ValidationException.class, () -> storage.store(CONTENT, "tanpaekstensi"));
        assertThrows(ValidationException.class, () -> storage.store(CONTENT, "file."));
        assertThrows(ValidationException.class, () -> storage.store(CONTENT, "virus.exe"));
        assertThrows(ValidationException.class, () -> storage.store(new byte[5 * 1024 * 1024 + 1], "a.png"));
    }

    @Test
    void deleteIgnoresEmptyNameAndRejectsTraversal(@TempDir Path tempDir) {
        LocalFileStorage storage = new LocalFileStorage(tempDir.toString());
        storage.delete(null);
        storage.delete(" ");
        storage.delete("tidak-ada.png");
        assertThrows(ValidationException.class, () -> storage.delete("../evil.png"));
    }

    @Test
    void constructorFailsWhenUploadPathIsAFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("bukan-folder");
        Files.writeString(file, "x");
        assertThrows(IllegalStateException.class, () -> new LocalFileStorage(file.toString()));
    }

    @Test
    void storeAndDeleteWrapIoFailures(@TempDir Path tempDir) throws IOException {
        Path root = tempDir.resolve("uploads");
        LocalFileStorage storage = new LocalFileStorage(root.toString());

        Path blocked = root.resolve("blocked.png");
        Files.createDirectory(blocked);
        Files.writeString(blocked.resolve("isi.txt"), "x");

        assertEquals("Gagal menghapus berkas",
                assertThrows(DomainException.class, () -> storage.delete("blocked.png")).getMessage());

        Files.delete(root.resolve("blocked.png/isi.txt"));
        Files.delete(blocked);
        Files.delete(root);
        Files.writeString(root, "x");

        assertEquals("Gagal menyimpan berkas",
                assertThrows(DomainException.class, () -> storage.store(CONTENT, "a.png")).getMessage());
    }
}
