package org.delcom.ifs25002springbootmonitoringp3k.adapter.repository;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Role;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.support.BrokenDataSource;
import org.delcom.ifs25002springbootmonitoringp3k.support.FakePasswordHasher;
import org.delcom.ifs25002springbootmonitoringp3k.support.TestDatabase;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcRepositoryTest {

    private JdbcDataSource dataSource;
    private JdbcUserRepository users;
    private JdbcMedicineRepository medicines;
    private JdbcStockMovementRepository movements;
    private SchemaInitializer initializer;

    @BeforeEach
    void setUp() {
        dataSource = TestDatabase.newDataSource();
        users = new JdbcUserRepository(dataSource);
        medicines = new JdbcMedicineRepository(dataSource);
        movements = new JdbcStockMovementRepository(dataSource);
        initializer = new SchemaInitializer(dataSource, users, medicines, new FakePasswordHasher(), "admin", "admin");
        initializer.initialize();
    }

    @Test
    void concurrentStockOutsCannotOversellOrOverwriteStock() throws Exception {
        User admin = users.findByUsername("admin").orElseThrow();
        Medicine medicine = medicines.findAll().getFirst();
        medicines.updateStock(medicine.id(), 5);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> tryStockOut(admin, medicine, ready, start));
            Future<Boolean> second = executor.submit(() -> tryStockOut(admin, medicine, ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            assertTrue(first.get(5, TimeUnit.SECONDS) ^ second.get(5, TimeUnit.SECONDS));
            assertEquals(1, medicines.findById(medicine.id()).orElseThrow().stock());
            assertEquals(1, movements.findAll().size());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void stockAdjustmentsRejectMissingMedicineAndIntegerOverflow() {
        User admin = users.findByUsername("admin").orElseThrow();
        Medicine medicine = medicines.findAll().getFirst();
        LocalDateTime now = LocalDateTime.now();

        assertThrows(EntityNotFoundException.class, () -> movements.record(new StockMovement(null, 999,
                "Tidak Ada", admin.id(), admin.fullName(), MovementType.IN, 1, null, null, now)));

        medicines.updateStock(medicine.id(), Integer.MAX_VALUE);
        ValidationException overflow = assertThrows(ValidationException.class, () -> movements.record(
                new StockMovement(null, medicine.id(), medicine.name(), admin.id(), admin.fullName(),
                        MovementType.IN, 1, null, null, now)));
        assertEquals("Stok melebihi batas maksimum", overflow.getMessage());
        assertEquals(Integer.MAX_VALUE, medicines.findById(medicine.id()).orElseThrow().stock());
        assertTrue(movements.findAll().isEmpty());

        StockMovement outbound = movements.save(new StockMovement(null, medicine.id(), medicine.name(),
                admin.id(), admin.fullName(), MovementType.OUT, 1, null, null, now));
        assertThrows(ValidationException.class, () -> movements.deleteAndAdjust(outbound.id()));
        assertTrue(movements.findById(outbound.id()).isPresent());
        assertEquals(Integer.MAX_VALUE, medicines.findById(medicine.id()).orElseThrow().stock());
    }

    @Test
    void deletingInboundMovementWithInsufficientStockKeepsBothRecordsUnchanged() {
        User admin = users.findByUsername("admin").orElseThrow();
        Medicine medicine = medicines.findAll().getFirst();
        medicines.updateStock(medicine.id(), 3);
        StockMovement inbound = movements.save(new StockMovement(null, medicine.id(), medicine.name(),
                admin.id(), admin.fullName(), MovementType.IN, 4, null, null, LocalDateTime.now()));

        ValidationException exception = assertThrows(ValidationException.class,
                () -> movements.deleteAndAdjust(inbound.id()));

        assertEquals("Stok tidak cukup untuk membatalkan pergerakan", exception.getMessage());
        assertTrue(movements.findById(inbound.id()).isPresent());
        assertEquals(3, medicines.findById(medicine.id()).orElseThrow().stock());
    }

    private boolean tryStockOut(User admin, Medicine medicine, CountDownLatch ready, CountDownLatch start)
            throws InterruptedException {
        ready.countDown();
        start.await();
        StockMovement movement = new StockMovement(null, medicine.id(), medicine.name(), admin.id(),
                admin.fullName(), MovementType.OUT, 4, null, null, LocalDateTime.now());
        try {
            movements.record(movement);
            return true;
        } catch (ValidationException exception) {
            return false;
        }
    }

    @Test
    void schemaInitializerCreatesTablesAndSeedsOnlyOnce() {
        assertEquals(1, users.findAll().size());
        assertEquals(25, medicines.count());
        User admin = users.findByUsername("admin").orElseThrow();
        assertEquals(Role.ADMIN, admin.role());
        assertEquals("H(admin)", admin.passwordHash());
        assertEquals("Administrator", admin.fullName());

        initializer.initialize();
        assertEquals(1, users.findAll().size());
        assertEquals(25, medicines.count());
    }

    @Test
    void seedsCompleteP3kCatalog() {
        List<String> names = medicines.findAll().stream().map(Medicine::name).toList();

        assertEquals(25, names.size());
        assertTrue(names.containsAll(List.of(
                "Paracetamol 500 mg", "Ibuprofen 200 mg", "Oralit", "Antasida", "Zinc",
                "Simethicone", "Cetirizine 10 mg", "Loratadine 10 mg", "Calamine Lotion",
                "Povidone Iodine", "NaCl 0,9% Steril", "Saline Nasal Spray", "Kasa Steril",
                "Plester Luka", "Perban Elastis", "Perban Gulung", "Kapas Medis",
                "Sarung Tangan Medis", "Masker Medis", "Termometer Digital", "Gunting Medis",
                "Pinset Medis", "Kompres Dingin Instan", "Cairan Pembersih Tangan",
                "Cairan Antiseptik")));
    }

    @Test
    void userRepositoryCrud() {
        User created = users.save(new User(null, "budi", "H(budi1234)", "Budi", Role.USER, null));
        assertNotNull(created.id());
        assertEquals("budi", users.findById(created.id()).orElseThrow().username());
        assertEquals(created.id(), users.findByUsername("budi").orElseThrow().id());
        assertEquals(2, users.findAll().size());

        User updated = users.save(new User(created.id(), "budi", "H(budi1234)", "Budi Santoso",
                Role.ADMIN, "foto.png"));
        assertEquals("Budi Santoso", updated.fullName());
        assertEquals("foto.png", users.findById(created.id()).orElseThrow().photoPath());
        assertEquals(Role.ADMIN, users.findById(created.id()).orElseThrow().role());

        users.deleteById(created.id());
        assertTrue(users.findById(created.id()).isEmpty());
        assertTrue(users.findByUsername("tidakada").isEmpty());
    }

    @Test
    void userRepositoryUpdateMissingRowFails() {
        User missing = new User(999, "x", "h", "X", Role.USER, null);
        assertThrows(EntityNotFoundException.class, () -> users.save(missing));
    }

    @Test
    void medicineRepositoryCrudIncludingNullExpiry() {
        Medicine withExpiry = medicines.save(new Medicine(null, "Vitamin C", "Suplemen", "botol",
                10, 3, LocalDate.of(2028, 1, 1), "vitamin.png", LocalDateTime.of(2026, 5, 10, 8, 0)));
        Medicine withoutExpiry = medicines.save(new Medicine(null, "Kasa", "Alat Kesehatan", "pak",
                5, 2, null, null, LocalDateTime.of(2026, 5, 11, 8, 0)));

        assertEquals(27, medicines.count());
        assertTrue(medicines.findById(withExpiry.id()).orElseThrow().expiryDate()
                .equals(LocalDate.of(2028, 1, 1)));
        assertEquals(null, medicines.findById(withoutExpiry.id()).orElseThrow().expiryDate());
        assertEquals(withExpiry.id(), medicines.findByName("vitamin c").orElseThrow().id());
        assertEquals(27, medicines.findAll().size());
        assertEquals("Kasa", medicines.findById(withoutExpiry.id()).orElseThrow().name());

        Medicine renamed = medicines.save(new Medicine(withExpiry.id(), "Vitamin C 1000", "Suplemen",
                "botol", 12, 3, LocalDate.of(2028, 1, 1), "vitamin.png",
                LocalDateTime.of(2026, 5, 12, 8, 0)));
        assertEquals("Vitamin C 1000", renamed.name());
        assertEquals("Vitamin C 1000", medicines.findById(withExpiry.id()).orElseThrow().name());

        Medicine stocked = medicines.updateStock(withoutExpiry.id(), 21);
        assertEquals(21, stocked.stock());

        medicines.deleteById(withoutExpiry.id());
        assertTrue(medicines.findById(withoutExpiry.id()).isEmpty());
    }

    @Test
    void medicineRepositoryMissingRowsFail() {
        assertThrows(EntityNotFoundException.class, () -> medicines.save(new Medicine(999, "A", "B", "C",
                1, 1, null, null, LocalDateTime.now())));
        assertThrows(EntityNotFoundException.class, () -> medicines.updateStock(999, 5));
        assertTrue(medicines.findByName("tidak ada").isEmpty());
        assertTrue(medicines.findById(999).isEmpty());
    }

    @Test
    void stockMovementRepositoryCrudAndTransactions() {
        User admin = users.findByUsername("admin").orElseThrow();
        Medicine medicine = medicines.findAll().getFirst();
        medicines.updateStock(medicine.id(), 5);
        LocalDateTime now = LocalDateTime.of(2026, 6, 1, 10, 0);

        StockMovement recorded = movements.record(new StockMovement(null, medicine.id(), medicine.name(),
                admin.id(), admin.fullName(), MovementType.IN, 4, "beli", "nota.png", now));
        assertNotNull(recorded.id());
        assertEquals(9, medicines.findById(medicine.id()).orElseThrow().stock());

        StockMovement found = movements.findById(recorded.id()).orElseThrow();
        assertEquals("beli", found.note());
        assertEquals(1, movements.findAll().size());
        assertEquals(1, movements.findAllDetailed().size());
        assertEquals(1, movements.findByUserIdDetailed(admin.id()).size());
        assertEquals(0, movements.findByUserIdDetailed(999).size());

        StockMovement updated = movements.save(new StockMovement(recorded.id(), medicine.id(),
                medicine.name(), admin.id(), admin.fullName(), MovementType.OUT, 2, "dipakai", null, now));
        assertEquals("dipakai", updated.note());
        assertEquals("dipakai", movements.findById(recorded.id()).orElseThrow().note());
        assertEquals(MovementType.OUT, movements.findAll().getFirst().type());
        assertTrue(movements.findById(999).isEmpty());

        movements.deleteAndAdjust(recorded.id());
        assertEquals(11, medicines.findById(medicine.id()).orElseThrow().stock());
        assertTrue(movements.findById(recorded.id()).isEmpty());
    }

    @Test
    void stockMovementSaveInsertAndPlainDelete() {
        User admin = users.findByUsername("admin").orElseThrow();
        Medicine medicine = medicines.findAll().getFirst();
        StockMovement inserted = movements.save(new StockMovement(null, medicine.id(), medicine.name(),
                admin.id(), admin.fullName(), MovementType.IN, 1, null, null, LocalDateTime.now()));
        assertNotNull(inserted.id());
        assertEquals(1, movements.findAll().size());
        movements.deleteById(inserted.id());
        assertTrue(movements.findAll().isEmpty());
    }

    @Test
    void updateMissingMovementFails() {
        assertThrows(EntityNotFoundException.class, () -> movements.save(new StockMovement(999, 1, "A", 1,
                "B", MovementType.IN, 1, null, null, LocalDateTime.now())));
        assertThrows(EntityNotFoundException.class, () -> movements.deleteAndAdjust(999));
    }

    @Test
    void insertMovementRollsBackWhenForeignKeyFails() {
        Medicine medicine = medicines.findAll().getFirst();
        assertThrows(IllegalStateException.class, () -> movements.save(new StockMovement(null,
                medicine.id(), medicine.name(), 9999, "Tidak Ada", MovementType.IN, 1, null, null,
                LocalDateTime.now())));
        assertTrue(movements.findAll().isEmpty());
    }

    @Test
    void applicationRunnerInvokesInitialize() {
        initializer.run(null);
        assertEquals(1, users.findAll().size());
        assertEquals(25, medicines.count());
    }

    @Test
    void updateStockRejectsNegativeValueAtDatabaseLevel() {
        Medicine medicine = medicines.findAll().getFirst();
        assertThrows(IllegalStateException.class, () -> medicines.updateStock(medicine.id(), -1));
        assertEquals(medicine.stock(), medicines.findById(medicine.id()).orElseThrow().stock());
    }

    @Test
    void deletingMedicineAlsoDeletesItsMovements() {
        User admin = users.findByUsername("admin").orElseThrow();
        Medicine medicine = medicines.findAll().getFirst();
        medicines.updateStock(medicine.id(), 3);
        movements.record(new StockMovement(null, medicine.id(), medicine.name(), admin.id(),
                admin.fullName(), MovementType.IN, 1, null, null, LocalDateTime.now()));

        medicines.deleteById(medicine.id());
        assertTrue(movements.findAll().isEmpty());
    }

    @Test
    void allRepositoryMethodsWrapBrokenConnections() {
        JdbcUserRepository brokenUsers = new JdbcUserRepository(new BrokenDataSource());
        JdbcMedicineRepository brokenMedicines = new JdbcMedicineRepository(new BrokenDataSource());
        JdbcStockMovementRepository brokenMovements = new JdbcStockMovementRepository(new BrokenDataSource());

        User user = new User(null, "x", "h", "X", Role.USER, null);
        assertThrows(IllegalStateException.class, () -> brokenUsers.save(user));
        assertThrows(IllegalStateException.class, () -> brokenUsers.save(new User(1, "x", "h", "X",
                Role.USER, null)));
        assertThrows(IllegalStateException.class, () -> brokenUsers.findById(1));
        assertThrows(IllegalStateException.class, () -> brokenUsers.findByUsername("x"));
        assertThrows(IllegalStateException.class, brokenUsers::findAll);
        assertThrows(IllegalStateException.class, () -> brokenUsers.deleteById(1));

        Medicine medicine = new Medicine(null, "A", "B", "C", 1, 1, null, null, LocalDateTime.now());
        assertThrows(IllegalStateException.class, () -> brokenMedicines.save(medicine));
        assertThrows(IllegalStateException.class, () -> brokenMedicines.save(new Medicine(1, "A", "B", "C",
                1, 1, null, null, LocalDateTime.now())));
        assertThrows(IllegalStateException.class, () -> brokenMedicines.findById(1));
        assertThrows(IllegalStateException.class, () -> brokenMedicines.findByName("A"));
        assertThrows(IllegalStateException.class, brokenMedicines::findAll);
        assertThrows(IllegalStateException.class, () -> brokenMedicines.updateStock(1, 2));
        assertThrows(IllegalStateException.class, brokenMedicines::count);
        assertThrows(IllegalStateException.class, () -> brokenMedicines.deleteById(1));

        StockMovement movement = new StockMovement(null, 1, "A", 1, "B", MovementType.IN, 1, null,
                null, LocalDateTime.now());
        assertThrows(IllegalStateException.class, () -> brokenMovements.save(movement));
        assertThrows(IllegalStateException.class, () -> brokenMovements.save(new StockMovement(1, 1, "A",
                1, "B", MovementType.IN, 1, null, null, LocalDateTime.now())));
        assertThrows(IllegalStateException.class, () -> brokenMovements.record(movement));
        assertThrows(IllegalStateException.class, () -> brokenMovements.deleteAndAdjust(1));
        assertThrows(IllegalStateException.class, () -> brokenMovements.findById(1));
        assertThrows(IllegalStateException.class, brokenMovements::findAll);
        assertThrows(IllegalStateException.class, brokenMovements::findAllDetailed);
        assertThrows(IllegalStateException.class, () -> brokenMovements.findByUserIdDetailed(1));
        assertThrows(IllegalStateException.class, () -> brokenMovements.deleteById(1));
    }

    @Test
    void schemaAndTransactionsWrapFailuresBeforeTablesExist() {
        JdbcDataSource empty = TestDatabase.newDataSource();
        SchemaInitializer brokenInitializer = new SchemaInitializer(new BrokenDataSource(),
                new JdbcUserRepository(empty), new JdbcMedicineRepository(empty),
                new FakePasswordHasher(), "admin", "admin");
        assertThrows(IllegalStateException.class, brokenInitializer::initialize);

        JdbcMedicineRepository emptyMedicines = new JdbcMedicineRepository(empty);
        JdbcStockMovementRepository emptyMovements = new JdbcStockMovementRepository(empty);
        assertThrows(IllegalStateException.class, () -> emptyMedicines.deleteById(1));
        assertThrows(IllegalStateException.class, () -> emptyMovements.record(new StockMovement(null, 1,
               "A", 1, "B", MovementType.IN, 1, null, null, LocalDateTime.now())));
        assertThrows(IllegalStateException.class, () -> emptyMovements.deleteAndAdjust(1));
    }

    @Test
    void findAllReturnsAllUsersAndMedicines() {
        List<User> allUsers = users.findAll();
        List<Medicine> allMedicines = medicines.findAll();
        assertEquals(1, allUsers.size());
        assertEquals(25, allMedicines.size());
    }
}
