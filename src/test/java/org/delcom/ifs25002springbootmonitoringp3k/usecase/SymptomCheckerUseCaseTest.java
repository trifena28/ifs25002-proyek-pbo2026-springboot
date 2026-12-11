package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.SymptomRecommendation;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.SymptomAiService;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryMedicineRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SymptomCheckerUseCaseTest {

    private InMemoryMedicineRepository medicines;
    private StubSymptomAiService aiService;
    private SymptomCheckerUseCase useCase;

    @BeforeEach
    void setUp() {
        medicines = new InMemoryMedicineRepository();
        medicines.save(new Medicine(null, "Paracetamol 500mg", "Analgesik", "strip", 2, 5,
                null, null, LocalDateTime.of(2026, 5, 1, 8, 0)));
        medicines.save(new Medicine(null, "Vitamin C", "Vitamin & Suplemen", "botol", 20, 5,
                LocalDate.of(2026, 7, 1), null, LocalDateTime.of(2026, 5, 2, 8, 0)));
        aiService = new StubSymptomAiService();
        useCase = new SymptomCheckerUseCase(aiService, medicines);
    }

    @Test
    void analyzeValidatesSymptomText() {
        assertEquals("Gejala wajib diisi",
                assertThrows(ValidationException.class, () -> useCase.analyze(null)).getMessage());
        assertEquals("Gejala wajib diisi",
                assertThrows(ValidationException.class, () -> useCase.analyze("   ")).getMessage());
        assertEquals("Tuliskan gejala minimal 3 karakter",
                assertThrows(ValidationException.class, () -> useCase.analyze("ab")).getMessage());
        assertEquals("Gejala maksimal 500 karakter",
                assertThrows(ValidationException.class,
                        () -> useCase.analyze("a".repeat(501))).getMessage());
    }

    @Test
    void analyzeRejectsMissingEmptyOrFullyInvalidAiSuggestions() {
        aiService.response = null;
        assertEquals("AI tidak menemukan rekomendasi obat",
                assertThrows(DomainException.class, () -> useCase.analyze("demam")).getMessage());

        aiService.response = List.of();
        assertEquals("AI tidak menemukan rekomendasi obat",
                assertThrows(DomainException.class, () -> useCase.analyze("demam")).getMessage());

        aiService.response = List.of(new SymptomRecommendation("", "Analgesik", "tablet",
                "1 tablet", "demam", "warning", 0));
        assertEquals("AI tidak mengembalikan rekomendasi obat yang valid",
                assertThrows(DomainException.class, () -> useCase.analyze("demam")).getMessage());
    }

    @Test
    void analyzeFiltersInvalidSuggestionsAndKeepsValidOnes() {
        SymptomRecommendation valid = recommendation("Paracetamol 500mg");
        aiService.response = List.of(
                new SymptomRecommendation(" ", "Analgesik", "tablet", "1 tablet", "demam", null, 0),
                valid);

        List<SymptomRecommendation> result = useCase.analyze("demam");

        assertEquals(1, result.size());
        assertEquals("Paracetamol 500mg", result.getFirst().medicineName());
        assertEquals(2, result.getFirst().availableStock());
    }

    @Test
    void analyzeEnrichesPromptWithInventoryContext() {
        aiService.response = List.of(recommendation("Paracetamol 500mg"));

        useCase.analyze("  demam tinggi  ");

        String prompt = aiService.lastPrompt.get();
        assertTrue(prompt.startsWith("Gejala yang dialami pengguna: demam tinggi"));
        assertTrue(prompt.contains("Konteks inventaris P3K"));
        assertTrue(prompt.contains("Paracetamol 500mg"));
        assertTrue(prompt.contains("kedaluwarsa -"));
        assertTrue(prompt.contains("Vitamin C"));
        assertTrue(prompt.contains("kedaluwarsa 2026-07-01"));
        assertTrue(prompt.contains("maksimal 5 saran obat"));
    }

    @Test
    void analyzeHandlesEmptyInventoryContext() {
        InMemoryMedicineRepository emptyMedicines = new InMemoryMedicineRepository();
        StubSymptomAiService emptyAi = new StubSymptomAiService();
        emptyAi.response = List.of(recommendation("Paracetamol"));
        SymptomCheckerUseCase emptyUseCase = new SymptomCheckerUseCase(emptyAi, emptyMedicines);

        emptyUseCase.analyze("demam");

        assertTrue(emptyAi.lastPrompt.get().contains("Belum ada data obat."));
    }

    @Test
    void analyzeAlignsSuggestionsWithInventoryStock() {
        aiService.response = List.of(recommendation("Paracetamol 500mg"));
        assertEquals(2, useCase.analyze("demam").getFirst().availableStock());
        assertEquals("Paracetamol 500mg", useCase.analyze("demam").getFirst().medicineName());

        aiService.response = List.of(recommendation("Paracetamol"));
        SymptomRecommendation containsMatch = useCase.analyze("demam").getFirst();
        assertEquals("Paracetamol 500mg", containsMatch.medicineName());
        assertEquals("strip", containsMatch.unit());
        assertEquals(2, containsMatch.availableStock());

        aiService.response = List.of(recommendation("Paracetamol 500mg Extra"));
        SymptomRecommendation reverseMatch = useCase.analyze("demam").getFirst();
        assertEquals("Paracetamol 500mg", reverseMatch.medicineName());
        assertEquals(2, reverseMatch.availableStock());

        aiService.response = List.of(recommendation("Ibuprofen"));
        SymptomRecommendation noMatch = useCase.analyze("demam").getFirst();
        assertEquals("Ibuprofen", noMatch.medicineName());
        assertEquals(0, noMatch.availableStock());
    }

    private SymptomRecommendation recommendation(String name) {
        return new SymptomRecommendation(name, "Analgesik", "tablet", "1 tablet",
                "Membantu meredakan demam", "Ikuti aturan pakai", 0);
    }

    private static final class StubSymptomAiService implements SymptomAiService {

        private List<SymptomRecommendation> response = List.of();
        private final AtomicReference<String> lastPrompt = new AtomicReference<>();

        @Override
        public List<SymptomRecommendation> analyze(String symptoms) {
            lastPrompt.set(symptoms);
            return response;
        }
    }
}
