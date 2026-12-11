package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.PasswordHasher;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.StockMovementRepository;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.UserRepository;

import java.util.Comparator;
import java.util.List;

public class UserUseCase {

    private final UserRepository userRepository;
    private final StockMovementRepository stockMovementRepository;
    private final PasswordHasher passwordHasher;

    public UserUseCase(UserRepository userRepository,
                       StockMovementRepository stockMovementRepository,
                       PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.passwordHasher = passwordHasher;
    }

    public User updateProfile(User current, String fullName, String newPassword, String photoPath) {
        if (current == null) {
            throw new ValidationException("Pengguna tidak valid");
        }
        String cleanFullName = AuthUseCase.requireText(fullName, "Nama lengkap wajib diisi");

        String passwordHash = current.passwordHash();
        if (newPassword != null && !newPassword.isBlank()) {
            if (newPassword.length() < 8) {
                throw new ValidationException("Password minimal 8 karakter");
            }
            passwordHash = passwordHasher.hash(newPassword);
        }
        String storedPhoto = photoPath == null ? current.photoPath() : photoPath;

        User updated = new User(current.id(), current.username(), passwordHash, cleanFullName,
                current.role(), storedPhoto);
        return userRepository.save(updated);
    }

    public List<User> listUsers() {
        return userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::username, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public List<StockMovement> movementsForUser(int userId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan"));
        return stockMovementRepository.findByUserIdDetailed(userId);
    }
}
