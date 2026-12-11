package org.delcom.ifs25002springbootmonitoringp3k.adapter.ai;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.ProcurementSuggestion;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.SymptomRecommendation;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.MedicineAiService;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.SymptomAiService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FallbackAiServiceTest {

    private static final List<ProcurementSuggestion> PRIMARY_PROCUREMENT = List.of(
            new ProcurementSuggestion("Paracetamol", "Analgesik", "strip", 10, "stok menipis"));
    private static final List<ProcurementSuggestion> FALLBACK_PROCUREMENT = List.of(
            new ProcurementSuggestion("Vitamin C", "Vitamin", "botol", 3, "cadangan"));
    private static final List<SymptomRecommendation> PRIMARY_SYMPTOM = List.of(
            recommendation("Paracetamol"));
    private static final List<SymptomRecommendation> FALLBACK_SYMPTOM = List.of(
            recommendation("Vitamin C"));

    @Test
    void medicineFallbackUsesPrimaryWhenItSucceeds() {
        FallbackMedicineAiService service = new FallbackMedicineAiService(
                prompt -> PRIMARY_PROCUREMENT,
                prompt -> FALLBACK_PROCUREMENT);

        assertSame(PRIMARY_PROCUREMENT, service.generate("pengadaan"));
    }

    @Test
    void medicineFallbackUsesLocalWhenPrimaryFails() {
        FallbackMedicineAiService service = new FallbackMedicineAiService(
                prompt -> {
                    throw new DomainException("Layanan AI gagal (HTTP 401)");
                },
                prompt -> FALLBACK_PROCUREMENT);

        assertSame(FALLBACK_PROCUREMENT, service.generate("pengadaan"));
    }

    @Test
    void medicineFallbackPropagatesFailureWhenBothFail() {
        FallbackMedicineAiService service = new FallbackMedicineAiService(
                prompt -> {
                    throw new DomainException("primer gagal");
                },
                prompt -> {
                    throw new DomainException("lokal gagal");
                });

        assertEquals("lokal gagal",
                assertThrows(DomainException.class, () -> service.generate("pengadaan")).getMessage());
    }

    @Test
    void symptomFallbackUsesPrimaryWhenItSucceeds() {
        FallbackSymptomAiService service = new FallbackSymptomAiService(
                symptoms -> PRIMARY_SYMPTOM,
                symptoms -> FALLBACK_SYMPTOM);

        assertSame(PRIMARY_SYMPTOM, service.analyze("demam"));
    }

    @Test
    void symptomFallbackUsesLocalWhenPrimaryFails() {
        FallbackSymptomAiService service = new FallbackSymptomAiService(
                symptoms -> {
                    throw new DomainException("Layanan AI gagal (HTTP 401)");
                },
                symptoms -> FALLBACK_SYMPTOM);

        assertSame(FALLBACK_SYMPTOM, service.analyze("demam"));
    }

    @Test
    void symptomFallbackPropagatesFailureWhenBothFail() {
        FallbackSymptomAiService service = new FallbackSymptomAiService(
                symptoms -> {
                    throw new DomainException("primer gagal");
                },
                symptoms -> {
                    throw new DomainException("lokal gagal");
                });

        assertEquals("lokal gagal",
                assertThrows(DomainException.class, () -> service.analyze("demam")).getMessage());
    }

    @Test
    void fallbackServicesCanBeTypedAsDomainPorts() {
        MedicineAiService medicineAiService = new FallbackMedicineAiService(
                prompt -> PRIMARY_PROCUREMENT,
                prompt -> FALLBACK_PROCUREMENT);
        SymptomAiService symptomAiService = new FallbackSymptomAiService(
                symptoms -> PRIMARY_SYMPTOM,
                symptoms -> FALLBACK_SYMPTOM);

        assertEquals(PRIMARY_PROCUREMENT, medicineAiService.generate("pengadaan"));
        assertEquals(PRIMARY_SYMPTOM, symptomAiService.analyze("demam"));
    }

    private static SymptomRecommendation recommendation(String name) {
        return new SymptomRecommendation(name, "Analgesik", "tablet", "1 tablet",
                "Membantu gejala", "Ikuti aturan pakai", 2);
    }
}
