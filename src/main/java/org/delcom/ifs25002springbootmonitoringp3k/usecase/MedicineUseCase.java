package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.InventorySummary;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineDraft;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineSort;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.MedicineRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public class MedicineUseCase {

    public static final int EXPIRY_WINDOW_DAYS = 30;

    private final MedicineRepository medicineRepository;
    private final Clock clock;

    public MedicineUseCase(MedicineRepository medicineRepository, Clock clock) {
        this.medicineRepository = medicineRepository;
        this.clock = clock;
    }

    public List<Medicine> search(String query, String category, MedicineSort sort) {
        String keyword = query == null ? "" : query.trim().toLowerCase();
        String selectedCategory = category == null ? "" : category.trim();
        MedicineSort selectedSort = sort == null ? MedicineSort.NEWEST : sort;

        Comparator<Medicine> comparator = switch (selectedSort) {
            case NAME -> Comparator.comparing(Medicine::name, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(Medicine::id);
            case STOCK -> Comparator.comparingInt(Medicine::stock)
                    .thenComparing(Medicine::name, String.CASE_INSENSITIVE_ORDER);
            case EXPIRY -> Comparator.comparing(Medicine::expiryDate,
                            Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Medicine::name, String.CASE_INSENSITIVE_ORDER);
            case NEWEST -> Comparator.comparing(Medicine::updatedAt).reversed()
                    .thenComparing(Comparator.comparing(Medicine::id).reversed());
        };

        return medicineRepository.findAll().stream()
                .filter(medicine -> keyword.isEmpty()
                        || medicine.name().toLowerCase().contains(keyword))
                .filter(medicine -> selectedCategory.isEmpty()
                        || medicine.category().equalsIgnoreCase(selectedCategory))
                .sorted(comparator)
                .toList();
    }

    public Medicine create(MedicineDraft draft) {
        validate(draft);
        Medicine medicine = new Medicine(null, draft.name().trim(), draft.category().trim(), draft.unit().trim(),
                draft.stock(), draft.minStock(), draft.expiryDate(), draft.imagePath(), LocalDateTime.now(clock));
        return medicineRepository.save(medicine);
    }

    public Medicine update(int id, MedicineDraft draft) {
        Medicine existing = findMedicine(id);
        validate(draft);
        Medicine updated = new Medicine(existing.id(), draft.name().trim(), draft.category().trim(),
                draft.unit().trim(), draft.stock(), draft.minStock(), draft.expiryDate(),
                draft.imagePath() == null ? existing.imagePath() : draft.imagePath(),
                LocalDateTime.now(clock));
        return medicineRepository.save(updated);
    }

    public void delete(int id) {
        findMedicine(id);
        medicineRepository.deleteById(id);
    }

    public InventorySummary summary() {
        return InventorySummary.of(medicineRepository.findAll(), LocalDate.now(clock), EXPIRY_WINDOW_DAYS);
    }

    public List<String> categories() {
        return medicineRepository.findAll().stream()
                .map(Medicine::category)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    public List<String> units() {
        return medicineRepository.findAll().stream()
                .map(Medicine::unit)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    private Medicine findMedicine(int id) {
        return medicineRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Obat tidak ditemukan"));
    }

    private void validate(MedicineDraft draft) {
        if (draft == null) {
            throw new ValidationException("Data obat wajib diisi");
        }
        AuthUseCase.requireText(draft.name(), "Nama obat wajib diisi");
        AuthUseCase.requireText(draft.category(), "Kategori wajib diisi");
        AuthUseCase.requireText(draft.unit(), "Satuan wajib diisi");
        if (draft.stock() < 0) {
            throw new ValidationException("Stok tidak boleh negatif");
        }
        if (draft.minStock() < 0) {
            throw new ValidationException("Stok minimum tidak boleh negatif");
        }
    }
}
