package org.delcom.ifs25002springbootmonitoringp3k.adapter.ai;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.SymptomRecommendation;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.SymptomAiService;

import java.util.List;

/**
 * Menjaga konsultasi gejala tetap berjalan saat layanan OpenAI menolak
 * permintaan (HTTP 401/429/5xx atau gangguan jaringan). Bila adapter utama
 * gagal, saran diambil dari mesin AI lokal berbasis aturan gejala.
 */
public class FallbackSymptomAiService implements SymptomAiService {

    private final SymptomAiService primary;
    private final SymptomAiService fallback;

    public FallbackSymptomAiService(SymptomAiService primary, SymptomAiService fallback) {
        this.primary = primary;
        this.fallback = fallback;
    }

    @Override
    public List<SymptomRecommendation> analyze(String symptoms) {
        try {
            return primary.analyze(symptoms);
        } catch (DomainException exception) {
            return fallback.analyze(symptoms);
        }
    }
}
