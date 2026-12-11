package org.delcom.ifs25002springbootmonitoringp3k.adapter.ai;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.ProcurementSuggestion;
import org.delcom.ifs25002springbootmonitoringp3k.support.InMemoryMedicineRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.TestClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalMedicineAiServiceTest {

    private InMemoryMedicineRepository medicines;
    private LocalMedicineAiService service;

    @BeforeEach
    void setUp() {
        medicines = new InMemoryMedicineRepository();
        service = new LocalMedicineAiService(medicines, TestClock.fixed());
    }

    @Test
    void emptyInventoryReturnsNoSuggestions() {
        assertTrue(service.generate("pengadaan").isEmpty());
    }

    @Test
    void lowStockWithoutExpiryIsPrioritized() {
        save("Paracetamol", "Analgesik", "strip", 2, 5, null);
        List<ProcurementSuggestion> result = service.generate("pengadaan");

        assertEquals(1, result.size());
        ProcurementSuggestion suggestion = result.getFirst();
        assertEquals("Paracetamol", suggestion.name());
        assertEquals(8, suggestion.suggestedQuantity());
        assertTrue(suggestion.reason().contains("di bawah minimum"));
        assertTrue(suggestion.reason().startsWith("Mode lokal:"));
    }

    @Test
    void healthyInventoryFallsBackToPreventiveSuggestions() {
        save("Vitamin C", "Suplemen", "botol", 50, 5, null);
        save("Minyak Kayu Putih", "Tradisional", "botol", 20, 5,
                LocalDate.of(2027, 1, 1));

        List<ProcurementSuggestion> result = service.generate("pengadaan");

        assertEquals(2, result.size());
        assertEquals(3, result.getFirst().suggestedQuantity());
        assertTrue(result.stream().allMatch(suggestion -> suggestion.reason().contains("preventif")));
    }

    @Test
    void expiringMedicineWithEnoughStockIsSuggested() {
        save("Povidone Iodine", "Antiseptik", "botol", 20, 5,
                LocalDate.of(2026, 6, 10));

        List<ProcurementSuggestion> result = service.generate("pengadaan");

        assertEquals(1, result.size());
        assertEquals(3, result.getFirst().suggestedQuantity());
        assertTrue(result.getFirst().reason().contains("Mendekati kedaluwarsa"));
    }

    @Test
    void lowStockAndExpiringMedicineGetsCombinedReason() {
        save("Kasa Steril", "Alat Kesehatan", "pak", 1, 4,
                LocalDate.of(2026, 5, 20));

        List<ProcurementSuggestion> result = service.generate("pengadaan");

        assertEquals(1, result.size());
        assertEquals(9, result.getFirst().suggestedQuantity());
        assertTrue(result.getFirst().reason().contains("di bawah minimum dan mendekati kedaluwarsa"));
    }

    @Test
    void urgentSuggestionsAreLimited() {
        for (int index = 0; index < 8; index++) {
            save("Obat " + index, "Lainnya", "pcs", 0, 5, null);
        }

        assertEquals(6, service.generate("pengadaan").size());
    }

    @Test
    void preventiveSuggestionsAreLimited() {
        for (int index = 0; index < 5; index++) {
            save("Aman " + index, "Lainnya", "pcs", 40, 5, null);
        }

        assertEquals(3, service.generate("pengadaan").size());
    }

    private void save(String name, String category, String unit, int stock, int minStock,
                      LocalDate expiryDate) {
        medicines.save(new Medicine(null, name, category, unit, stock, minStock, expiryDate,
                null, LocalDateTime.of(2026, 6, 1, 10, 0)));
    }
}
