package org.delcom.ifs25002springbootmonitoringp3k.adapter.ai;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.ProcurementSuggestion;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.MedicineAiService;

import java.util.List;

/**
 * Menjaga fitur AI tetap berjalan saat layanan OpenAI menolak permintaan
 * (misalnya API key salah, kuota habis, atau jaringan bermasalah).
 * Bila adapter utama gagal, rekomendasi diambil dari mesin AI lokal.
 */
public class FallbackMedicineAiService implements MedicineAiService {

    private final MedicineAiService primary;
    private final MedicineAiService fallback;

    public FallbackMedicineAiService(MedicineAiService primary, MedicineAiService fallback) {
        this.primary = primary;
        this.fallback = fallback;
    }

    @Override
    public List<ProcurementSuggestion> generate(String prompt) {
        try {
            return primary.generate(prompt);
        } catch (DomainException exception) {
            return fallback.generate(prompt);
        }
    }
}
