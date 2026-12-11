package org.delcom.ifs25002springbootmonitoringp3k.adapter.storage;

import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.FileStorage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class LocalFileStorage implements FileStorage {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    private final Path root;

    public LocalFileStorage(String directory) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException exception) {
            throw new IllegalStateException("Tidak dapat membuat folder upload", exception);
        }
    }

    @Override
    public String store(byte[] content, String originalName) {
        if (content == null || content.length == 0) {
            throw new ValidationException("Berkas wajib diisi");
        }
        if (originalName == null || originalName.isBlank()) {
            throw new ValidationException("Nama berkas wajib diisi");
        }
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) {
            throw new ValidationException("Format berkas tidak didukung");
        }
        String extension = originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ValidationException("Format berkas harus JPG, PNG, atau WEBP");
        }
        if (content.length > MAX_BYTES) {
            throw new ValidationException("Ukuran berkas maksimal 5 MB");
        }
        String storedName = UUID.randomUUID() + "." + extension;
        try {
            Files.write(root.resolve(storedName), content);
        } catch (IOException exception) {
            throw new DomainException("Gagal menyimpan berkas");
        }
        return storedName;
    }

    @Override
    public void delete(String storedName) {
        if (storedName == null || storedName.isBlank()) {
            return;
        }
        Path target = root.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            throw new ValidationException("Nama berkas tidak valid");
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException exception) {
            throw new DomainException("Gagal menghapus berkas");
        }
    }
}
