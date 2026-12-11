package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.InventorySummary;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineDraft;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineSort;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryMedicineRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.TestClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MedicineUseCaseTest {

    private InMemoryMedicineRepository medicines;
    private MedicineUseCase useCase;
    private Medicine paracetamol;
    private Medicine antasida;
    private Medicine kasa;

    @BeforeEach
    void setUp() {
        medicines = new InMemoryMedicineRepository();
        useCase = new MedicineUseCase(medicines, TestClock.fixed());

        paracetamol = medicines.save(new Medicine(null, "Paracetamol", "Analgesik", "strip", 3, 5,
                LocalDate.of(2027, 3, 12), "a.png", LocalDateTime.of(2026, 5, 1, 8, 0)));
        antasida = medicines.save(new Medicine(null, "Antasida Doen", "Saluran Cerna", "tablet", 20, 10,
                LocalDate.of(2026, 6, 20), null, LocalDateTime.of(2026, 5, 2, 8, 0)));
        kasa = medicines.save(new Medicine(null, "Kasa Steril", "Alat Kesehatan", "pak", 15, 5,
                null, null, LocalDateTime.of(2026, 5, 3, 8, 0)));
    }

    @Test
    void searchWithoutFiltersUsesNewestFirst() {
        List<Medicine> result = useCase.search(null, null, null);
        assertEquals(List.of(kasa, antasida, paracetamol), result);
    }

    @Test
    void searchFiltersKeywordAndCategory() {
        assertEquals(List.of(paracetamol), useCase.search(" PARA ", null, MedicineSort.NAME));
        assertEquals(List.of(), useCase.search("tidak ada", null, MedicineSort.NAME));
        assertEquals(3, useCase.search("", "", MedicineSort.NAME).size());
        assertEquals(List.of(antasida), useCase.search(null, "saluran cerna", MedicineSort.NAME));
        assertEquals(List.of(), useCase.search(null, "Tidak Ada", MedicineSort.NAME));
        assertEquals(List.of(), useCase.search("zzz", "zzz", MedicineSort.NAME));
    }

    @Test
    void searchSortsByNameStockAndExpiry() {
        assertEquals(List.of(antasida, kasa, paracetamol), useCase.search(null, null, MedicineSort.NAME));
        assertEquals(List.of(paracetamol, kasa, antasida), useCase.search(null, null, MedicineSort.STOCK));
        assertEquals(List.of(antasida, paracetamol, kasa), useCase.search(null, null, MedicineSort.EXPIRY));
    }

    @Test
    void createTrimsAndStampsMedicine() {
        Medicine created = useCase.create(new MedicineDraft("  Vitamin C  ", " Suplemen ", " botol ",
                4, 2, LocalDate.of(2028, 1, 1), "img.png"));

        assertEquals("Vitamin C", created.name());
        assertEquals("Suplemen", created.category());
        assertEquals("botol", created.unit());
        assertEquals(4, created.stock());
        assertEquals(2, created.minStock());
        assertEquals(LocalDate.of(2028, 1, 1), created.expiryDate());
        assertEquals("img.png", created.imagePath());
        assertEquals(LocalDateTime.of(2026, 6, 1, 10, 0), created.updatedAt());
        assertEquals(4, medicines.count());
    }

    @Test
    void createRejectsInvalidDraft() {
        assertThrows(ValidationException.class, () -> useCase.create(null));
        assertThrows(ValidationException.class, () -> useCase.create(
                new MedicineDraft(null, "A", "B", 1, 1, null, null)));
        assertThrows(ValidationException.class, () -> useCase.create(
                new MedicineDraft(" ", "A", "B", 1, 1, null, null)));
        assertThrows(ValidationException.class, () -> useCase.create(
                new MedicineDraft("A", null, "B", 1, 1, null, null)));
        assertThrows(ValidationException.class, () -> useCase.create(
                new MedicineDraft("A", " ", "B", 1, 1, null, null)));
        assertThrows(ValidationException.class, () -> useCase.create(
                new MedicineDraft("A", "B", null, 1, 1, null, null)));
        assertThrows(ValidationException.class, () -> useCase.create(
                new MedicineDraft("A", "B", " ", 1, 1, null, null)));
        assertThrows(ValidationException.class, () -> useCase.create(
                new MedicineDraft("A", "B", "C", -1, 1, null, null)));
        assertThrows(ValidationException.class, () -> useCase.create(
                new MedicineDraft("A", "B", "C", 1, -1, null, null)));
    }

    @Test
    void updateKeepsOrReplacesImage() {
        Medicine updated = useCase.update(paracetamol.id(), new MedicineDraft("Paracetamol 500mg",
                "Analgesik", "strip", 5, 5, null, null));
        assertEquals("Paracetamol 500mg", updated.name());
        assertEquals(5, updated.stock());
        assertEquals("a.png", updated.imagePath());
        assertEquals(paracetamol.id(), updated.id());

        Medicine replaced = useCase.update(paracetamol.id(), new MedicineDraft("Paracetamol 500mg",
                "Analgesik", "strip", 5, 5, null, "b.png"));
        assertEquals("b.png", replaced.imagePath());
    }

    @Test
    void updateAndDeleteRequireExistingMedicine() {
        assertThrows(EntityNotFoundException.class, () -> useCase.update(999,
                new MedicineDraft("A", "B", "C", 1, 1, null, null)));
        assertThrows(EntityNotFoundException.class, () -> useCase.delete(999));
        assertThrows(ValidationException.class, () -> useCase.update(paracetamol.id(),
                new MedicineDraft(null, "B", "C", 1, 1, null, null)));

        useCase.delete(paracetamol.id());
        assertTrue(medicines.findById(paracetamol.id()).isEmpty());
    }

    @Test
    void summaryAndCategoriesUseCurrentData() {
        InventorySummary summary = useCase.summary();
        assertEquals(3, summary.totalTypes());
        assertEquals(38, summary.totalUnits());
        assertEquals(1, summary.lowStockCount());
        assertEquals(1, summary.expiringSoonCount());

        assertEquals(List.of("Alat Kesehatan", "Analgesik", "Saluran Cerna"), useCase.categories());
        assertEquals(List.of("pak", "strip", "tablet"), useCase.units());
    }
}
