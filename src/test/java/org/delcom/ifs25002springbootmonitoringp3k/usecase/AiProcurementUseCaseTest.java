package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.ProcurementSuggestion;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Role;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.MedicineAiService;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryMedicineRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryStockMovementRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.TestClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiProcurementUseCaseTest {

    private InMemoryMedicineRepository medicines;
    private InMemoryStockMovementRepository movements;
    private StockMovementUseCase stockMovementUseCase;
    private StubAiService aiService;
    private AiProcurementUseCase useCase;
    private User admin;
    private User user;

    @BeforeEach
    void setUp() {
        medicines = new InMemoryMedicineRepository();
        medicines.save(new Medicine(null, "Paracetamol 500mg", "Analgesik", "strip", 2, 5,
                null, null, LocalDateTime.of(2026, 5, 1, 8, 0)));
        movements = new InMemoryStockMovementRepository(medicines);
        stockMovementUseCase = new StockMovementUseCase(medicines, movements, TestClock.fixed());
        aiService = new StubAiService();
        useCase = new AiProcurementUseCase(aiService, medicines, stockMovementUseCase, TestClock.fixed());
        admin = new User(1, "admin", "h", "Admin", Role.ADMIN, null);
        user = new User(2, "budi", "h", "Budi", Role.USER, null);
    }

    @Test
    void generateValidatesPromptAndAiResult() {
        assertThrows(ValidationException.class, () -> useCase.generate(null));
        assertThrows(ValidationException.class, () -> useCase.generate("  "));

        aiService.response = List.of();
        assertThrows(DomainException.class, () -> useCase.generate("stok tipis"));

        ProcurementSuggestion suggestion = new ProcurementSuggestion("Paracetamol 500mg", "Analgesik",
                "strip", 10, "stok tipis");
        aiService.response = List.of(suggestion);
        assertEquals(List.of(suggestion), useCase.generate("  stok tipis  "));
        assertTrue(aiService.lastPrompt.get().startsWith("stok tipis"));
        assertTrue(aiService.lastPrompt.get().contains("Konteks inventaris P3K"));
        assertTrue(aiService.lastPrompt.get().contains("Paracetamol 500mg"));
        assertTrue(aiService.lastPrompt.get().contains("kedaluwarsa -"));
    }

    @Test
    void generateEmbedsExpiryDateAndHandlesEmptyInventory() {
        medicines.save(new Medicine(null, "Vitamin C", "Suplemen", "botol", 20, 5,
                LocalDate.of(2026, 7, 1), null, LocalDateTime.of(2026, 6, 1, 9, 0)));
        ProcurementSuggestion suggestion = new ProcurementSuggestion("Vitamin C", "Suplemen",
                "botol", 4, "preventif");
        aiService.response = List.of(suggestion);

        useCase.generate("pengadaan");
        assertTrue(aiService.lastPrompt.get().contains("kedaluwarsa 2026-07-01"));

        InMemoryMedicineRepository emptyMedicines = new InMemoryMedicineRepository();
        StockMovementUseCase emptyMovements = new StockMovementUseCase(emptyMedicines,
                new InMemoryStockMovementRepository(emptyMedicines), TestClock.fixed());
        StubAiService emptyAi = new StubAiService();
        emptyAi.response = List.of(suggestion);
        AiProcurementUseCase emptyUseCase = new AiProcurementUseCase(emptyAi, emptyMedicines,
                emptyMovements, TestClock.fixed());

        emptyUseCase.generate("pengadaan");
        assertTrue(emptyAi.lastPrompt.get().contains("Belum ada data obat."));
    }

    @Test
    void applyRequiresAdminAndNonEmptyValidList() {
        List<ProcurementSuggestion> list = List.of(new ProcurementSuggestion("A", "B", "C", 1, "x"));
        assertThrows(ValidationException.class, () -> useCase.apply(list, null));
        assertThrows(ValidationException.class, () -> useCase.apply(list, user));
        assertThrows(ValidationException.class, () -> useCase.apply(null, admin));
        assertThrows(ValidationException.class, () -> useCase.apply(List.of(), admin));
        assertThrows(ValidationException.class, () -> useCase.apply(
                List.of(new ProcurementSuggestion("", "B", "C", 1, "x")), admin));
    }

    @Test
    void applyAddsStockForExistingMedicine() {
        ProcurementSuggestion suggestion = new ProcurementSuggestion("paracetamol 500mg", "Analgesik",
                "strip", 5, "stok tipis");

        assertEquals(1, useCase.apply(List.of(suggestion), admin));
        assertEquals(7, medicines.findByName("Paracetamol 500mg").orElseThrow().stock());

        List<StockMovement> recorded = movements.findAll();
        assertEquals(1, recorded.size());
        assertEquals(MovementType.IN, recorded.getFirst().type());
        assertEquals(5, recorded.getFirst().quantity());
        assertEquals("Rekomendasi AI: stok tipis", recorded.getFirst().note());
        assertEquals(admin.id(), recorded.getFirst().userId());
    }

    @Test
    void applyCreatesNewMedicineForUnknownSuggestion() {
        ProcurementSuggestion suggestion = new ProcurementSuggestion("Vitamin C", "Suplemen", "botol",
                4, "belum ada");

        assertEquals(1, useCase.apply(List.of(suggestion), admin));
        Medicine created = medicines.findByName("Vitamin C").orElseThrow();
        assertEquals("Suplemen", created.category());
        assertEquals("botol", created.unit());
        assertEquals(4, created.stock());
        assertEquals(0, created.minStock());
        assertEquals(null, created.expiryDate());
        assertEquals(LocalDateTime.of(2026, 6, 1, 10, 0), created.updatedAt());
        assertTrue(movements.findAll().isEmpty());
    }

    @Test
    void applyHandlesMixedSuggestionsAndNullReason() {
        List<ProcurementSuggestion> list = new ArrayList<>();
        list.add(new ProcurementSuggestion("Vitamin C", "Suplemen", "botol", 4, null));
        list.add(new ProcurementSuggestion("Paracetamol 500mg", "Analgesik", "strip", 2, "tipis"));

        assertEquals(2, useCase.apply(list, admin));
        assertEquals(4, medicines.findByName("Vitamin C").orElseThrow().stock());
        assertEquals(4, medicines.findByName("Paracetamol 500mg").orElseThrow().stock());
        assertTrue(movements.findAll().stream()
                .anyMatch(movement -> "Rekomendasi AI: tipis".equals(movement.note())));
    }

    private static final class StubAiService implements MedicineAiService {
        private List<ProcurementSuggestion> response = List.of();
        private final AtomicReference<String> lastPrompt = new AtomicReference<>();

        @Override
        public List<ProcurementSuggestion> generate(String prompt) {
            lastPrompt.set(prompt);
            return response;
        }
    }
}
