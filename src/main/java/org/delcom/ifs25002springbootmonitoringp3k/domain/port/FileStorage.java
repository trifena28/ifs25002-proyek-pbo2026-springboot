package org.delcom.ifs25002springbootmonitoringp3k.domain.port;

/**
 * Port penyimpanan berkas (gambar obat, bukti pergerakan, foto profil).
 */
public interface FileStorage {

    /**
     * Menyimpan berkas dan mengembalikan nama berkas relatif terhadap folder upload.
     */
    String store(byte[] content, String originalName);

    void delete(String storedName);
}
