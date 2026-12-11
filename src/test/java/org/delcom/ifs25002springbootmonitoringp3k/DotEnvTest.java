package org.delcom.ifs25002springbootmonitoringp3k;

import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DotEnvTest {

    @Test
    void loadIgnoresMissingFile() {
        DotEnv.load(Path.of("tidak-ada-file.env"));
    }

    @Test
    void loadParsesSupportedLinesAndKeepsExistingProperties(@TempDir Path tempDir) throws IOException {
        Path env = tempDir.resolve("test.env");
        Files.writeString(env, """
                # komentar
                                
                TANPA_SAMA_DENGAN
                =TANPA_KEY
                SIFS_DOUBLE="nilai double"
                SIFS_SINGLE='nilai single'
                SIFS_PLAIN=nilai polos
                SIFS_MISMATCH1="nilai'
                SIFS_MISMATCH2='nilai"
                SIFS_SHORT="
                SIFS_EXISTING=baru
                """, StandardCharsets.UTF_8);
        System.setProperty("SIFS_EXISTING", "lama");
        try {
            DotEnv.load(env);
            assertEquals("nilai double", System.getProperty("SIFS_DOUBLE"));
            assertEquals("nilai single", System.getProperty("SIFS_SINGLE"));
            assertEquals("nilai polos", System.getProperty("SIFS_PLAIN"));
            assertEquals("\"nilai'", System.getProperty("SIFS_MISMATCH1"));
            assertEquals("'nilai\"", System.getProperty("SIFS_MISMATCH2"));
            assertEquals("\"", System.getProperty("SIFS_SHORT"));
            assertEquals("lama", System.getProperty("SIFS_EXISTING"));
            assertNull(System.getProperty("TANPA_SAMA_DENGAN"));
            assertNull(System.getProperty("TANPA_KEY"));
        } finally {
            for (String key : new String[]{"SIFS_DOUBLE", "SIFS_SINGLE", "SIFS_PLAIN", "SIFS_MISMATCH1",
                    "SIFS_MISMATCH2", "SIFS_SHORT", "SIFS_EXISTING"}) {
                System.clearProperty(key);
            }
        }
    }

    @Test
    void loadWrapsIoFailures(@TempDir Path tempDir) throws IOException {
        Path env = tempDir.resolve("rusak.env");
        Files.write(env, new byte[]{(byte) 0xFF, (byte) 0xFE, (byte) 0xFF});
        assertThrows(DomainException.class, () -> DotEnv.load(env));
    }

    @Test
    void loadDefaultEnvFile() {
        DotEnv.load();
    }
}
