package org.delcom.ifs25002springbootmonitoringp3k.domain.repository;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;

import java.util.Optional;

public interface UserRepository extends IRepository<User, Integer> {

    Optional<User> findByUsername(String username);
}
