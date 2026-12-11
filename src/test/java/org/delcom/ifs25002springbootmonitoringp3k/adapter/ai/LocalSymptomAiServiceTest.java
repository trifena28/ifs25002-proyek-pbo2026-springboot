package org.delcom.ifs25002springbootmonitoringp3k.adapter.ai;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.SymptomRecommendation;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryMedicineRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalSymptomAiServiceTest {

    private InMemoryMedicineRepository medicines;
    private LocalSymptomAiService service;

    @BeforeEach
    void setUp() {
        medicines = new InMemoryMedicineRepository();
        service = new LocalSymptomAiService(medicines);
    }

    @Test
    void emptyInventoryUsesGenericRuleAndFallback() {
        List<SymptomRecommendation> fever = service.analyze("demam dan sakit kepala");

        assertEquals(1, fever.size());
        SymptomRecommendation paracetamol = fever.getFirst();
        assertEquals("Paracetamol", paracetamol.medicineName());
        assertEquals("Analgesik", paracetamol.category());
        assertEquals("tablet", paracetamol.unit());
        assertEquals(0, paracetamol.availableStock());
        assertTrue(paracetamol.isValid());
        assertTrue(paracetamol.warning().contains("Jangan melebihi"));

        List<SymptomRecommendation> fallback = service.analyze(null);
        assertEquals(1, fallback.size());
        assertEquals("Zinc", fallback.getFirst().medicineName());
        assertEquals(0, fallback.getFirst().availableStock());
        assertTrue(fallback.getFirst().reason().contains("belum spesifik"));
    }

    @Test
    void matchesInventoryByNameAndUsesItsStock() {
        save("Paracetamol 500mg", "Analgesik", "strip", 2, null);

        List<SymptomRecommendation> result = service.analyze("demam, panas, dan menggigil");

        assertEquals(1, result.size());
        assertEquals("Paracetamol 500mg", result.getFirst().medicineName());
        assertEquals("strip", result.getFirst().unit());
        assertEquals(2, result.getFirst().availableStock());
        assertTrue(result.getFirst().isAvailable());
    }

    @Test
    void matchesInventoryByCategoryWhenNameDoesNotMatch() {
        save("Obat Lambung X", "saluran cerna", "tablet", 7, null);

        List<SymptomRecommendation> result = service.analyze("maag dan mual");

        assertEquals(1, result.size());
        assertEquals("Obat Lambung X", result.getFirst().medicineName());
        assertEquals(7, result.getFirst().availableStock());
    }

    @Test
    void nameMatchSupportsInventoryNameShorterThanRuleName() {
        save("Spray", "Lainnya", "pcs", 4, null);

        List<SymptomRecommendation> result = service.analyze("batuk");

        assertEquals(1, result.size());
        assertEquals("Spray", result.getFirst().medicineName());
        assertEquals(4, result.getFirst().availableStock());
    }

    @Test
    void duplicateMedicineFromDifferentRulesIsDeduplicated() {
        save("Paracetamol Antasida Doen", "Saluran Cerna", "tablet", 10, null);

        List<SymptomRecommendation> result = service.analyze("demam dan maag");

        assertEquals(1, result.size());
        assertEquals("Paracetamol Antasida Doen", result.getFirst().medicineName());
        assertEquals(10, result.getFirst().availableStock());
    }

    @Test
    void returnsRecommendationsInRuleOrderAndLimitsToFive() {
        List<SymptomRecommendation> result = service.analyze(
                "demam, maag, batuk, diare, luka, gatal, pegal, sembelit, mata merah, sariawan");

        assertEquals(LocalSymptomAiService.MAX_RECOMMENDATIONS, result.size());
        assertEquals(List.of("Paracetamol", "Antasida", "Saline Nasal Spray", "Oralit", "Povidone Iodine"),
                result.stream().map(SymptomRecommendation::medicineName).toList());
    }

    @Test
    void fallbackUsesVitaminCFromInventoryWhenAvailable() {
        save("Vitamin C 1000", "Vitamin & Suplemen", "botol", 20, null);

        List<SymptomRecommendation> result = service.analyze("badan terasa tidak enak");

        assertEquals(1, result.size());
        assertEquals("Vitamin C 1000", result.getFirst().medicineName());
        assertEquals("botol", result.getFirst().unit());
        assertEquals(20, result.getFirst().availableStock());
        assertTrue(result.getFirst().reason().contains("belum spesifik"));
    }

    @Test
    void ignoresInventoryContextFromEnrichedPrompt() {
        save("Plester Luka", "Alat Kesehatan", "pak", 5, null);
        save("Saline Nasal Spray", "Batuk & Flu", "botol", 6, null);
        String prompt = "Gejala yang dialami pengguna: diare sejak pagi"
                + "\n\nKonteks inventaris P3K (utamakan obat yang tersedia):\n"
                + "- Plester Luka | kategori Alat Kesehatan | stok 5 pak | kedaluwarsa -\n"
                + "- Saline Nasal Spray | kategori Batuk & Flu | stok 6 botol | kedaluwarsa -";

        List<SymptomRecommendation> result = service.analyze(prompt);

        assertEquals(List.of("Oralit", "Zinc"),
                result.stream().map(SymptomRecommendation::medicineName).toList());
    }

    @Test
    void analyzesSymptomsFromPromptWithoutInventorySection() {
        List<SymptomRecommendation> result = service.analyze("Gejala yang dialami pengguna: demam");

        assertEquals("Paracetamol", result.getFirst().medicineName());
        assertEquals(1, result.size());
    }

    private void save(String name, String category, String unit, int stock, LocalDate expiryDate) {
        medicines.save(new Medicine(null, name, category, unit, stock, 5, expiryDate, null,
                LocalDateTime.of(2026, 6, 1, 10, 0)));
    }
}
