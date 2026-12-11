package org.delcom.ifs25002springbootmonitoringp3k.domain.port;

/**
 * Port hashing password. Implementasi produksi memakai BCrypt (salted).
 */
public interface PasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);
}
