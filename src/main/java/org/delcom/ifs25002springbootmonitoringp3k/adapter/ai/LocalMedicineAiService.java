package org.delcom.ifs25002springbootmonitoringp3k.adapter.ai;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.ProcurementSuggestion;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.MedicineAiService;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.MedicineRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Mode AI lokal: mesin rekomendasi deterministik yang tetap berfungsi tanpa API key.
 * Prioritas dihitung dari stok minimum dan kedaluwarsa, dengan fallback preventif
 * ketika seluruh stok masih aman.
 */
public class LocalMedicineAiService implements MedicineAiService {

    static final int EXPIRY_WINDOW_DAYS = 30;
    static final int MAX_URGENT_SUGGESTIONS = 6;
    static final int PREVENTIVE_LIMIT = 3;
    static final int MINIMUM_RESTOCK = 3;
    static final int DEFAULT_TARGET = 10;

    private static final Comparator<Medicine> BY_RISK = Comparator.comparingInt(Medicine::stock)
            .thenComparing(Medicine::name, String.CASE_INSENSITIVE_ORDER);

    private final MedicineRepository medicineRepository;
    private final Clock clock;

    public LocalMedicineAiService(MedicineRepository medicineRepository, Clock clock) {
        this.medicineRepository = medicineRepository;
        this.clock = clock;
    }

    @Override
    public List<ProcurementSuggestion> generate(String prompt) {
        List<Medicine> inventory = medicineRepository.findAll();
        LocalDate today = LocalDate.now(clock);
        List<Medicine> urgent = inventory.stream()
                .filter(medicine -> needsAttention(medicine, today))
                .sorted(BY_RISK)
                .limit(MAX_URGENT_SUGGESTIONS)
                .toList();
        boolean preventive = urgent.isEmpty();
        List<Medicine> selected = preventive
                ? inventory.stream().sorted(BY_RISK).limit(PREVENTIVE_LIMIT).toList()
                : urgent;
        return selected.stream()
                .map(medicine -> suggestionFor(medicine, today, preventive))
                .toList();
    }

    private boolean needsAttention(Medicine medicine, LocalDate today) {
        return medicine.isLowStock() || isExpiringSoon(medicine, today);
    }

    private boolean isExpiringSoon(Medicine medicine, LocalDate today) {
        return medicine.expiryDate() != null
                && !medicine.expiryDate().isAfter(today.plusDays(EXPIRY_WINDOW_DAYS));
    }

    private ProcurementSuggestion suggestionFor(Medicine medicine, LocalDate today, boolean preventive) {
        int target = Math.max(medicine.minStock() * 2, DEFAULT_TARGET);
        int suggestedQuantity = Math.max(target - medicine.stock(), MINIMUM_RESTOCK);
        String reason;
        if (preventive) {
            reason = "Stok masih aman; restock preventif agar tidak kosong.";
        } else if (medicine.isLowStock() && isExpiringSoon(medicine, today)) {
            reason = "Stok di bawah minimum dan mendekati kedaluwarsa (" + medicine.expiryDate() + ").";
        } else if (medicine.isLowStock()) {
            reason = "Stok " + medicine.stock() + " di bawah minimum " + medicine.minStock() + ".";
        } else {
            reason = "Mendekati kedaluwarsa (" + medicine.expiryDate() + ").";
        }
        return new ProcurementSuggestion(medicine.name(), medicine.category(), medicine.unit(),
                suggestedQuantity, "Mode lokal: " + reason);
    }
}
