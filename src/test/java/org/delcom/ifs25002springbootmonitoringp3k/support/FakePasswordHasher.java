package org.delcom.ifs25002springbootmonitoringp3k.support;

import org.delcom.ifs25002springbootmonitoringp3k.domain.port.PasswordHasher;

public class FakePasswordHasher implements PasswordHasher {

    @Override
    public String hash(String rawPassword) {
        return "H(" + rawPassword + ")";
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return passwordHash.equals(hash(rawPassword));
    }
}
