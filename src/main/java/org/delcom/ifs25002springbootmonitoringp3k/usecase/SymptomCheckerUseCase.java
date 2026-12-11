package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.SymptomRecommendation;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.SymptomAiService;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.MedicineRepository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Alur konsultasi gejala: validasi keluhan, kirim konteks inventaris ke AI,
 * lalu selaraskan saran dengan stok obat yang benar-benar tersedia.
 */
public class SymptomCheckerUseCase {

    public static final int MIN_SYMPTOM_LENGTH = 3;
    public static final int MAX_SYMPTOM_LENGTH = 500;
    public static final int INVENTORY_CONTEXT_LIMIT = 30;
    public static final int MAX_RECOMMENDATIONS = 5;

    private final SymptomAiService symptomAiService;
    private final MedicineRepository medicineRepository;

    public SymptomCheckerUseCase(SymptomAiService symptomAiService,
                                 MedicineRepository medicineRepository) {
        this.symptomAiService = symptomAiService;
        this.medicineRepository = medicineRepository;
    }

    public List<SymptomRecommendation> analyze(String symptoms) {
        String cleanSymptoms = validate(symptoms);
        List<Medicine> inventory = medicineRepository.findAll();
        List<SymptomRecommendation> suggestions = symptomAiService.analyze(
                enrich(cleanSymptoms, inventory));
        if (suggestions == null || suggestions.isEmpty()) {
            throw new DomainException("AI tidak menemukan rekomendasi obat");
        }
        List<SymptomRecommendation> valid = suggestions.stream()
                .filter(SymptomRecommendation::isValid)
                .toList();
        if (valid.isEmpty()) {
            throw new DomainException("AI tidak mengembalikan rekomendasi obat yang valid");
        }
        return valid.stream()
                .map(recommendation -> reconcile(recommendation, inventory))
                .toList();
    }

    private String validate(String symptoms) {
        if (symptoms == null || symptoms.isBlank()) {
            throw new ValidationException("Gejala wajib diisi");
        }
        String clean = symptoms.trim();
        if (clean.length() < MIN_SYMPTOM_LENGTH) {
            throw new ValidationException("Tuliskan gejala minimal 3 karakter");
        }
        if (clean.length() > MAX_SYMPTOM_LENGTH) {
            throw new ValidationException("Gejala maksimal 500 karakter");
        }
        return clean;
    }

    private String enrich(String symptoms, List<Medicine> inventory) {
        String context = inventory.stream()
                .limit(INVENTORY_CONTEXT_LIMIT)
                .map(medicine -> "- " + medicine.name()
                        + " | kategori " + medicine.category()
                        + " | stok " + medicine.stock() + " " + medicine.unit()
                        + " | kedaluwarsa " + (medicine.expiryDate() == null ? "-" : medicine.expiryDate()))
                .collect(Collectors.joining("\n"));
        return "Gejala yang dialami pengguna: " + symptoms
                + "\n\nKonteks inventaris P3K (utamakan obat yang tersedia):\n"
                + (context.isEmpty() ? "- Belum ada data obat." : context)
                + "\n\nBerikan maksimal " + MAX_RECOMMENDATIONS + " saran obat yang relevan. "
                + "Sertakan dosis umum, alasan, dan peringatan. "
                + "Jangan menyarankan antibiotik tanpa resep dokter. "
                + "Ingatkan bahwa ini bukan diagnosis medis.";
    }

    private SymptomRecommendation reconcile(SymptomRecommendation recommendation, List<Medicine> inventory) {
        String normalizedName = recommendation.medicineName().trim().toLowerCase(Locale.ROOT);
        Optional<Medicine> match = inventory.stream()
                .filter(medicine -> matches(medicine, normalizedName))
                .findFirst();
        return match.map(recommendation::withInventory)
                .orElseGet(() -> recommendation.withAvailability(0));
    }

    private boolean matches(Medicine medicine, String normalizedName) {
        String inventoryName = medicine.name().toLowerCase(Locale.ROOT);
        return inventoryName.equals(normalizedName)
                || inventoryName.contains(normalizedName)
                || normalizedName.contains(inventoryName);
    }
}
