package org.delcom.ifs25002springbootmonitoringp3k.domain.exception;

/**
 * Entitas yang diminta tidak ditemukan.
 */
public class EntityNotFoundException extends DomainException {

    public EntityNotFoundException(String message) {
        super(message);
    }
}
