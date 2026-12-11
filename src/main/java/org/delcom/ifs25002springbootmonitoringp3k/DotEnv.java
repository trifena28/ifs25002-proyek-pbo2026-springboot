package org.delcom.ifs25002springbootmonitoringp3k;

import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Pembaca file .env sederhana tanpa dependency tambahan.
 * Nilai dimasukkan sebagai System property agar bisa dibaca ${...} oleh Spring.
 */
public final class DotEnv {

    private DotEnv() {
    }

    public static void load() {
        load(Path.of(".env"));
    }

    static void load(Path path) {
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            for (String rawLine : Files.readAllLines(path)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) {
                    continue;
                }
                int separator = line.indexOf('=');
                String key = line.substring(0, separator).trim();
                String value = line.substring(separator + 1).trim();
                if (isQuoted(value)) {
                    value = value.substring(1, value.length() - 1);
                }
                if (!key.isEmpty() && System.getProperty(key) == null) {
                    System.setProperty(key, value);
                }
            }
        } catch (IOException exception) {
            throw new DomainException("Gagal membaca file .env");
        }
    }

    private static boolean isQuoted(String value) {
        return value.length() >= 2
                && ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'")));
    }
}
