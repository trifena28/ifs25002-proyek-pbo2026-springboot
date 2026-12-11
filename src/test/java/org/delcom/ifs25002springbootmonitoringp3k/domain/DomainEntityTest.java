package org.delcom.ifs25002springbootmonitoringp3k.domain;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.InventorySummary;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineDraft;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineSort;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.ProcurementSuggestion;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Role;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.SymptomRecommendation;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainEntityTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 1, 10, 0);

    @Test
    void userRecordAndAdminCheck() {
        User admin = new User(1, "admin", "hash", "Administrator", Role.ADMIN, "photo.png");
        User user = new User(2, "budi", "hash2", "Budi", Role.USER, null);

        assertEquals(1, admin.id());
        assertEquals("admin", admin.username());
        assertEquals("hash", admin.passwordHash());
        assertEquals("Administrator", admin.fullName());
        assertEquals(Role.ADMIN, admin.role());
        assertEquals("photo.png", admin.photoPath());
        assertTrue(admin.isAdmin());
        assertFalse(user.isAdmin());

        assertEquals(admin, new User(1, "admin", "hash", "Administrator", Role.ADMIN, "photo.png"));
        assertEquals(admin.hashCode(), new User(1, "admin", "hash", "Administrator", Role.ADMIN, "photo.png").hashCode());
        assertNotEquals(admin, user);
        assertTrue(admin.toString().contains("admin"));
    }

    @Test
    void medicineRecordHelpers() {
        Medicine medicine = new Medicine(1, "Paracetamol", "Analgesik", "strip", 3, 5,
                LocalDate.of(2027, 3, 12), "a.png", NOW);

        assertEquals(1, medicine.id());
        assertEquals("Paracetamol", medicine.name());
        assertEquals("Analgesik", medicine.category());
        assertEquals("strip", medicine.unit());
        assertEquals(3, medicine.stock());
        assertEquals(5, medicine.minStock());
        assertEquals(LocalDate.of(2027, 3, 12), medicine.expiryDate());
        assertEquals("a.png", medicine.imagePath());
        assertEquals(NOW, medicine.updatedAt());
        assertTrue(medicine.isLowStock());
        assertFalse(medicine.withStock(8).isLowStock());
        assertEquals(8, medicine.withStock(8).stock());
        assertEquals(medicine, new Medicine(1, "Paracetamol", "Analgesik", "strip", 3, 5,
                LocalDate.of(2027, 3, 12), "a.png", NOW));
        assertEquals(medicine.hashCode(), medicine.withStock(3).hashCode());
        assertTrue(medicine.toString().contains("Paracetamol"));
    }

    @Test
    void stockMovementRecord() {
        StockMovement movement = new StockMovement(1, 2, "Paracetamol", 3, "Budi", MovementType.OUT,
                2, "dipakai", "bukti.png", NOW);
        assertEquals(1, movement.id());
        assertEquals(2, movement.medicineId());
        assertEquals("Paracetamol", movement.medicineName());
        assertEquals(3, movement.userId());
        assertEquals("Budi", movement.userName());
        assertEquals(MovementType.OUT, movement.type());
        assertEquals(2, movement.quantity());
        assertEquals("dipakai", movement.note());
        assertEquals("bukti.png", movement.proofPath());
        assertEquals(NOW, movement.createdAt());
        assertEquals(movement, new StockMovement(1, 2, "Paracetamol", 3, "Budi", MovementType.OUT,
                2, "dipakai", "bukti.png", NOW));
        assertEquals(movement.hashCode(), movement.hashCode());
    }

    @Test
    void inventorySummaryCountsLowStockAndExpiringItems() {
        LocalDate today = LocalDate.of(2026, 6, 1);
        Medicine lowAndSoon = new Medicine(1, "A", "X", "pcs", 2, 5, today.plusDays(10), null, NOW);
        Medicine soon = new Medicine(2, "B", "X", "pcs", 10, 5, today.plusDays(30), null, NOW);
        Medicine far = new Medicine(3, "C", "X", "pcs", 20, 5, today.plusDays(31), null, NOW);
        Medicine noExpiry = new Medicine(4, "D", "X", "pcs", 5, 5, null, null, NOW);

        InventorySummary summary = InventorySummary.of(List.of(lowAndSoon, soon, far, noExpiry), today, 30);

        assertEquals(4, summary.totalTypes());
        assertEquals(37, summary.totalUnits());
        assertEquals(2, summary.lowStockCount());
        assertEquals(2, summary.expiringSoonCount());
        assertEquals(summary, InventorySummary.of(List.of(lowAndSoon, soon, far, noExpiry), today, 30));
        assertEquals(summary.hashCode(), summary.hashCode());
        assertTrue(summary.toString().contains("totalTypes"));

        InventorySummary empty = InventorySummary.of(List.of(), today, 30);
        assertEquals(0, empty.totalTypes());
        assertEquals(0, empty.totalUnits());
        assertEquals(0, empty.lowStockCount());
        assertEquals(0, empty.expiringSoonCount());
    }

    @Test
    void procurementSuggestionValidation() {
        ProcurementSuggestion valid = new ProcurementSuggestion("Paracetamol", "Analgesik", "strip", 10, "tipis");
        assertTrue(valid.isValid());
        assertEquals("Paracetamol", valid.name());
        assertEquals("Analgesik", valid.category());
        assertEquals("strip", valid.unit());
        assertEquals(10, valid.suggestedQuantity());
        assertEquals("tipis", valid.reason());
        assertEquals(valid, new ProcurementSuggestion("Paracetamol", "Analgesik", "strip", 10, "tipis"));
        assertEquals(valid.hashCode(), valid.hashCode());
        assertTrue(valid.toString().contains("Paracetamol"));

        assertFalse(new ProcurementSuggestion(null, "Analgesik", "strip", 10, "x").isValid());
        assertFalse(new ProcurementSuggestion(" ", "Analgesik", "strip", 10, "x").isValid());
        assertFalse(new ProcurementSuggestion("Paracetamol", null, "strip", 10, "x").isValid());
        assertFalse(new ProcurementSuggestion("Paracetamol", " ", "strip", 10, "x").isValid());
        assertFalse(new ProcurementSuggestion("Paracetamol", "Analgesik", null, 10, "x").isValid());
        assertFalse(new ProcurementSuggestion("Paracetamol", "Analgesik", " ", 10, "x").isValid());
        assertFalse(new ProcurementSuggestion("Paracetamol", "Analgesik", "strip", 0, "x").isValid());
        assertFalse(new ProcurementSuggestion("Paracetamol", "Analgesik", "strip", -1, "x").isValid());
    }

    @Test
    void draftEnumAndExceptionBasics() {
        MedicineDraft draft = new MedicineDraft("A", "B", "C", 1, 2, null, null);
        assertEquals("A", draft.name());
        assertEquals("B", draft.category());
        assertEquals("C", draft.unit());
        assertEquals(1, draft.stock());
        assertEquals(2, draft.minStock());
        assertEquals(null, draft.expiryDate());
        assertEquals(null, draft.imagePath());

        assertEquals("Terbaru", MedicineSort.NEWEST.label());
        assertEquals("Nama A-Z", MedicineSort.NAME.label());
        assertEquals("Stok terendah", MedicineSort.STOCK.label());
        assertEquals("Kedaluwarsa terdekat", MedicineSort.EXPIRY.label());
        assertEquals(4, MedicineSort.values().length);
        assertEquals(2, Role.values().length);
        assertEquals(2, MovementType.values().length);
        assertEquals(Role.ADMIN, Role.valueOf("ADMIN"));
        assertEquals(MovementType.IN, MovementType.valueOf("IN"));

        DomainException domain = new DomainException("domain");
        ValidationException validation = new ValidationException("validation");
        EntityNotFoundException missing = new EntityNotFoundException("missing");
        assertEquals("domain", domain.getMessage());
        assertEquals("validation", validation.getMessage());
        assertEquals("missing", missing.getMessage());
        assertTrue(domain instanceof RuntimeException);
        assertTrue(validation instanceof DomainException);
        assertTrue(missing instanceof DomainException);
    }

    @Test
    void symptomRecommendationValidationAvailabilityAndInventoryHelpers() {
        SymptomRecommendation recommendation = new SymptomRecommendation("Paracetamol", "Analgesik",
                "tablet", "1 tablet, 3x sehari", "Membantu demam", "Jangan melebihi 4 gram", 5);

        assertTrue(recommendation.isValid());
        assertTrue(recommendation.isAvailable());
        assertEquals("Paracetamol", recommendation.medicineName());
        assertEquals("Analgesik", recommendation.category());
        assertEquals("tablet", recommendation.unit());
        assertEquals("1 tablet, 3x sehari", recommendation.dosage());
        assertEquals("Membantu demam", recommendation.reason());
        assertEquals("Jangan melebihi 4 gram", recommendation.warning());
        assertEquals(5, recommendation.availableStock());
        assertEquals(recommendation, new SymptomRecommendation("Paracetamol", "Analgesik",
                "tablet", "1 tablet, 3x sehari", "Membantu demam", "Jangan melebihi 4 gram", 5));
        assertEquals(recommendation.hashCode(), recommendation.hashCode());
        assertTrue(recommendation.toString().contains("Paracetamol"));

        SymptomRecommendation unavailable = recommendation.withAvailability(0);
        assertFalse(unavailable.isAvailable());
        assertEquals(0, unavailable.availableStock());
        assertEquals(0, recommendation.withAvailability(-4).availableStock());
        assertTrue(new SymptomRecommendation("A", "B", "C", "D", "E", null, 0).isValid());

        Medicine medicine = new Medicine(9, "Paracetamol 500mg", "Analgesik", "strip", 12, 4,
                null, null, NOW);
        SymptomRecommendation aligned = recommendation.withInventory(medicine);
        assertEquals("Paracetamol 500mg", aligned.medicineName());
        assertEquals("Analgesik", aligned.category());
        assertEquals("strip", aligned.unit());
        assertEquals(12, aligned.availableStock());
        assertEquals("1 tablet, 3x sehari", aligned.dosage());

        assertFalse(new SymptomRecommendation(null, "B", "C", "D", "E", null, 1).isValid());
        assertFalse(new SymptomRecommendation(" ", "B", "C", "D", "E", null, 1).isValid());
        assertFalse(new SymptomRecommendation("A", null, "C", "D", "E", null, 1).isValid());
        assertFalse(new SymptomRecommendation("A", " ", "C", "D", "E", null, 1).isValid());
        assertFalse(new SymptomRecommendation("A", "B", null, "D", "E", null, 1).isValid());
        assertFalse(new SymptomRecommendation("A", "B", " ", "D", "E", null, 1).isValid());
        assertFalse(new SymptomRecommendation("A", "B", "C", null, "E", null, 1).isValid());
        assertFalse(new SymptomRecommendation("A", "B", "C", " ", "E", null, 1).isValid());
        assertFalse(new SymptomRecommendation("A", "B", "C", "D", null, null, 1).isValid());
        assertFalse(new SymptomRecommendation("A", "B", "C", "D", " ", null, 1).isValid());
        assertFalse(new SymptomRecommendation("A", "B", "C", "D", "E", null, -1).isValid());
    }
}
