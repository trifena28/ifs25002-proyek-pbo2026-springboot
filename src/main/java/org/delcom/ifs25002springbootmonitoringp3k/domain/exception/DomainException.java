package org.delcom.ifs25002springbootmonitoringp3k.domain.exception;

/**
 * Kesalahan bisnis yang boleh ditampilkan kepada pengguna.
 */
public class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }
}
