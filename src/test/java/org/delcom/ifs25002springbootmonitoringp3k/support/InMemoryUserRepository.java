package org.delcom.ifs25002springbootmonitoringp3k.support;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.UserRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryUserRepository implements UserRepository {

    private final Map<Integer, User> users = new LinkedHashMap<>();
    private int sequence = 1;

    @Override
    public User save(User user) {
        User stored = user;
        if (user.id() == null) {
            stored = new User(sequence++, user.username(), user.passwordHash(), user.fullName(),
                    user.role(), user.photoPath());
        }
        users.put(stored.id(), stored);
        return stored;
    }

    @Override
    public Optional<User> findById(Integer id) {
        return Optional.ofNullable(users.get(id));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return users.values().stream().filter(user -> user.username().equals(username)).findFirst();
    }

    @Override
    public List<User> findAll() {
        return new ArrayList<>(users.values());
    }

    @Override
    public void deleteById(Integer id) {
        users.remove(id);
    }
}
