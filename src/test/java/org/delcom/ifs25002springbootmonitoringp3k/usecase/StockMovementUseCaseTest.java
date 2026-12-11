package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Role;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryMedicineRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryStockMovementRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryUserRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.TestClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockMovementUseCaseTest {

    private InMemoryMedicineRepository medicines;
    private InMemoryStockMovementRepository movements;
    private StockMovementUseCase useCase;
    private Medicine paracetamol;
    private User admin;
    private User user;

    @BeforeEach
    void setUp() {
        InMemoryUserRepository users = new InMemoryUserRepository();
        admin = users.save(new User(null, "admin", "hash", "Administrator", Role.ADMIN, null));
        user = users.save(new User(null, "budi", "hash2", "Budi", Role.USER, null));

        medicines = new InMemoryMedicineRepository();
        paracetamol = medicines.save(new Medicine(null, "Paracetamol", "Analgesik", "strip", 5, 5,
                null, null, LocalDateTime.of(2026, 5, 1, 8, 0)));
        movements = new InMemoryStockMovementRepository(medicines);
        useCase = new StockMovementUseCase(medicines, movements, TestClock.fixed());
    }

    @Test
    void recordInAndOutUpdatesStockAndMovementData() {
        StockMovement in = useCase.record(paracetamol.id(), MovementType.IN, 2, "beli", "nota.png", user);
        assertEquals(1, in.id());
        assertEquals(paracetamol.id(), in.medicineId());
        assertEquals("Paracetamol", in.medicineName());
        assertEquals(user.id(), in.userId());
        assertEquals("Budi", in.userName());
        assertEquals(MovementType.IN, in.type());
        assertEquals(2, in.quantity());
        assertEquals("beli", in.note());
        assertEquals("nota.png", in.proofPath());
        assertEquals(LocalDateTime.of(2026, 6, 1, 10, 0), in.createdAt());
        assertEquals(7, medicines.findById(paracetamol.id()).orElseThrow().stock());

        StockMovement out = useCase.record(paracetamol.id(), MovementType.OUT, 3, null, null, user);
        assertEquals(MovementType.OUT, out.type());
        assertEquals(4, medicines.findById(paracetamol.id()).orElseThrow().stock());
    }

    @Test
    void recordRejectsInvalidInput() {
        assertThrows(ValidationException.class,
                () -> useCase.record(paracetamol.id(), MovementType.IN, 1, null, null, null));
        User tanpaId = new User(null, "x", "h", "X", Role.USER, null);
        assertThrows(ValidationException.class,
                () -> useCase.record(paracetamol.id(), MovementType.IN, 1, null, null, tanpaId));
        assertThrows(ValidationException.class,
                () -> useCase.record(paracetamol.id(), null, 1, null, null, user));
        assertThrows(ValidationException.class,
                () -> useCase.record(paracetamol.id(), MovementType.IN, 0, null, null, user));
        assertThrows(ValidationException.class,
                () -> useCase.record(paracetamol.id(), MovementType.IN, -2, null, null, user));
        assertThrows(EntityNotFoundException.class,
                () -> useCase.record(999, MovementType.IN, 1, null, null, user));

        ValidationException notEnough = assertThrows(ValidationException.class,
                () -> useCase.record(paracetamol.id(), MovementType.OUT, 6, null, null, user));
        assertEquals("Stok tidak cukup (tersisa 5)", notEnough.getMessage());
    }

    @Test
    void recordRejectsStockAboveIntegerLimit() {
        medicines.updateStock(paracetamol.id(), Integer.MAX_VALUE);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> useCase.record(paracetamol.id(), MovementType.IN, 1, null, null, user));

        assertEquals("Stok melebihi batas maksimum", exception.getMessage());
    }

    @Test
    void findAllAndFindByUserReturnRecordedMovements() {
        StockMovement first = useCase.record(paracetamol.id(), MovementType.IN, 1, "a", null, user);
        StockMovement second = useCase.record(paracetamol.id(), MovementType.OUT, 1, "b", null, admin);

        List<StockMovement> all = useCase.findAll();
        assertEquals(2, all.size());
        assertTrue(all.containsAll(List.of(first, second)));
        assertEquals(List.of(first), useCase.findByUser(user.id()));
        assertEquals(List.of(second), useCase.findByUser(admin.id()));
        assertThrows(ValidationException.class, () -> useCase.findByUser(0));
    }

    @Test
    void deleteRequiresAdminAndExistingMovement() {
        StockMovement movement = useCase.record(paracetamol.id(), MovementType.OUT, 2, null, null, user);

        assertThrows(ValidationException.class, () -> useCase.delete(movement.id(), null));
        assertThrows(ValidationException.class, () -> useCase.delete(movement.id(), user));
        assertThrows(EntityNotFoundException.class, () -> useCase.delete(999, admin));
    }

    @Test
    void deleteFailsWhenMedicineIsGone() {
        StockMovement movement = useCase.record(paracetamol.id(), MovementType.OUT, 1, null, null, user);
        medicines.deleteById(paracetamol.id());
        assertThrows(EntityNotFoundException.class, () -> useCase.delete(movement.id(), admin));
    }

    @Test
    void deleteRejectsInMovementThatWouldMakeStockNegative() {
        StockMovement seeded = movements.save(new StockMovement(null, paracetamol.id(), "Paracetamol",
                user.id(), "Budi", MovementType.IN, 10, null, null, LocalDateTime.now()));
        assertThrows(ValidationException.class, () -> useCase.delete(seeded.id(), admin));
    }

    @Test
    void deleteRejectsStockAboveIntegerLimit() {
        medicines.updateStock(paracetamol.id(), Integer.MAX_VALUE);
        StockMovement movement = movements.save(new StockMovement(null, paracetamol.id(), "Paracetamol",
                user.id(), "Budi", MovementType.OUT, 1, null, null, LocalDateTime.now()));

        ValidationException exception = assertThrows(ValidationException.class,
                () -> useCase.delete(movement.id(), admin));

        assertEquals("Stok melebihi batas maksimum", exception.getMessage());
    }

    @Test
    void deleteRestoresStockForOutAndReducesForIn() {
        StockMovement out = useCase.record(paracetamol.id(), MovementType.OUT, 2, null, null, user);
        assertEquals(3, medicines.findById(paracetamol.id()).orElseThrow().stock());
        useCase.delete(out.id(), admin);
        assertEquals(5, medicines.findById(paracetamol.id()).orElseThrow().stock());
        assertTrue(movements.findById(out.id()).isEmpty());

        StockMovement in = useCase.record(paracetamol.id(), MovementType.IN, 2, null, null, user);
        assertEquals(7, medicines.findById(paracetamol.id()).orElseThrow().stock());
        useCase.delete(in.id(), admin);
        assertEquals(5, medicines.findById(paracetamol.id()).orElseThrow().stock());
    }
}
