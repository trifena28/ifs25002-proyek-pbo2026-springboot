package org.delcom.ifs25002springbootmonitoringp3k.domain.exception;

/**
 * Input pengguna tidak memenuhi aturan validasi.
 */
public class ValidationException extends DomainException {

    public ValidationException(String message) {
        super(message);
    }
}
