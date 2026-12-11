package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Role;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.PasswordHasher;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.UserRepository;

public class AuthUseCase {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public AuthUseCase(UserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    public User register(String username, String fullName, String password) {
        String cleanUsername = requireText(username, "Username wajib diisi");
        String cleanFullName = requireText(fullName, "Nama lengkap wajib diisi");
        if (password == null || password.length() < 8) {
            throw new ValidationException("Password minimal 8 karakter");
        }
        if (userRepository.findByUsername(cleanUsername).isPresent()) {
            throw new ValidationException("Username sudah digunakan");
        }
        User user = new User(null, cleanUsername, passwordHasher.hash(password), cleanFullName, Role.USER, null);
        return userRepository.save(user);
    }

    public User login(String username, String password) {
        String cleanUsername = requireText(username, "Username wajib diisi");
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password wajib diisi");
        }
        User user = userRepository.findByUsername(cleanUsername)
                .orElseThrow(() -> new ValidationException("Username atau password salah"));
        if (!passwordHasher.matches(password, user.passwordHash())) {
            throw new ValidationException("Username atau password salah");
        }
        return user;
    }

    static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(message);
        }
        return value.trim();
    }
}
