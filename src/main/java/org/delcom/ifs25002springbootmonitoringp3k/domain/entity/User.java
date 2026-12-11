package org.delcom.ifs25002springbootmonitoringp3k.domain.entity;

public record User(
        Integer id,
        String username,
        String passwordHash,
        String fullName,
        Role role,
        String photoPath) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
