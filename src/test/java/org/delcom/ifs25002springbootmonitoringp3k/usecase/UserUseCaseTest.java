package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Role;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.support.FakePasswordHasher;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryMedicineRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryStockMovementRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserUseCaseTest {

    private InMemoryUserRepository users;
    private InMemoryStockMovementRepository movements;
    private UserUseCase useCase;
    private User user;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        InMemoryMedicineRepository medicines = new InMemoryMedicineRepository();
        movements = new InMemoryStockMovementRepository(medicines);
        useCase = new UserUseCase(users, movements, new FakePasswordHasher());
        user = users.save(new User(null, "budi", "H(lama1234)", "Budi", Role.USER, "lama.png"));
        users.save(new User(null, "ani", "H(ani12345)", "Ani", Role.ADMIN, null));
    }

    @Test
    void updateProfileKeepsPasswordAndPhotoWhenNotChanged() {
        User updated = useCase.updateProfile(user, " Budi Santoso ", null, null);
        assertEquals("Budi Santoso", updated.fullName());
        assertEquals("H(lama1234)", updated.passwordHash());
        assertEquals("lama.png", updated.photoPath());
        assertEquals(user.id(), updated.id());
        assertEquals(user.username(), updated.username());
    }

    @Test
    void updateProfileTreatsBlankPasswordAsUnchangedAndCanReplacePhoto() {
        User updated = useCase.updateProfile(user, "Budi", "  ", "baru.png");
        assertEquals("H(lama1234)", updated.passwordHash());
        assertEquals("baru.png", updated.photoPath());
    }

    @Test
    void updateProfileHashesNewPassword() {
        User updated = useCase.updateProfile(user, "Budi", "baru12345", null);
        assertEquals("H(baru12345)", updated.passwordHash());
        assertEquals("H(baru12345)", users.findById(user.id()).orElseThrow().passwordHash());
    }

    @Test
    void updateProfileValidatesInput() {
        assertThrows(ValidationException.class, () -> useCase.updateProfile(null, "Budi", null, null));
        assertThrows(ValidationException.class, () -> useCase.updateProfile(user, null, null, null));
        assertThrows(ValidationException.class, () -> useCase.updateProfile(user, " ", null, null));
        assertThrows(ValidationException.class,
                () -> useCase.updateProfile(user, "Budi", "pendek", null));
    }

    @Test
    void listUsersIsSortedByUsernameIgnoringCase() {
        users.save(new User(null, "Cici", "h", "Cici", Role.USER, null));
        List<User> result = useCase.listUsers();
        assertEquals(List.of("ani", "budi", "Cici"), result.stream().map(User::username).toList());
    }

    @Test
    void movementsForUserRequiresExistingUser() {
        assertEquals(List.of(), useCase.movementsForUser(user.id()));
        assertThrows(EntityNotFoundException.class, () -> useCase.movementsForUser(999));
    }

    @Test
    void movementsForUserReturnsOnlyThatUsersMovements() {
        Medicine medicine = new Medicine(1, "Paracetamol", "Analgesik", "strip", 10, 5,
                null, null, LocalDateTime.now());
        StockMovement movement = movements.save(new StockMovement(null, 1, "Paracetamol", user.id(),
                "Budi", org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType.OUT, 1,
                "pakai", null, LocalDateTime.now()));
        assertEquals(List.of(movement), useCase.movementsForUser(user.id()));
        assertEquals(medicine.name(), movement.medicineName());
    }
}
