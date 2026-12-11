package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.ProcurementSuggestion;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.MedicineAiService;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.MedicineRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class AiProcurementUseCase {

    private final MedicineAiService medicineAiService;
    private final MedicineRepository medicineRepository;
    private final StockMovementUseCase stockMovementUseCase;
    private final Clock clock;

    public AiProcurementUseCase(MedicineAiService medicineAiService,
                                MedicineRepository medicineRepository,
                                StockMovementUseCase stockMovementUseCase,
                                Clock clock) {
        this.medicineAiService = medicineAiService;
        this.medicineRepository = medicineRepository;
        this.stockMovementUseCase = stockMovementUseCase;
        this.clock = clock;
    }

    public List<ProcurementSuggestion> generate(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt wajib diisi");
        }
        String enrichedPrompt = enrichPrompt(prompt.trim(), medicineRepository.findAll());
        List<ProcurementSuggestion> suggestions = medicineAiService.generate(enrichedPrompt);
        if (suggestions.isEmpty()) {
            throw new DomainException("AI tidak mengembalikan rekomendasi");
        }
        return suggestions;
    }

    /**
     * Menyertakan konteks inventaris agar rekomendasi AI tidak generik.
     */
    private String enrichPrompt(String prompt, List<Medicine> inventory) {
        String context = inventory.stream()
                .limit(20)
                .map(medicine -> "- " + medicine.name()
                        + " | kategori " + medicine.category()
                        + " | stok " + medicine.stock() + "/" + medicine.minStock() + " " + medicine.unit()
                        + " | kedaluwarsa " + (medicine.expiryDate() == null ? "-" : medicine.expiryDate()))
                .collect(Collectors.joining("\n"));
        return prompt
                + "\n\nKonteks inventaris P3K:\n"
                + (context.isEmpty() ? "- Belum ada data obat." : context)
                + "\n\nSusun maksimal 8 rekomendasi pengadaan yang spesifik dan dapat diterapkan.";
    }

    /**
     * Menerapkan rekomendasi: obat yang sudah ada ditambah stoknya (IN),
     * obat baru dimasukkan ke katalog.
     */
    public int apply(List<ProcurementSuggestion> suggestions, User actor) {
        if (actor == null || !actor.isAdmin()) {
            throw new ValidationException("Hanya admin yang boleh menerapkan rekomendasi AI");
        }
        if (suggestions == null || suggestions.isEmpty()) {
            throw new ValidationException("Tidak ada rekomendasi untuk diterapkan");
        }
        int applied = 0;
        for (ProcurementSuggestion suggestion : suggestions) {
            if (!suggestion.isValid()) {
                throw new ValidationException("Rekomendasi AI tidak valid");
            }
            Optional<Medicine> existing = medicineRepository.findByName(suggestion.name());
            if (existing.isPresent()) {
                stockMovementUseCase.record(existing.get().id(), MovementType.IN,
                        suggestion.suggestedQuantity(), "Rekomendasi AI: " + suggestion.reason(), null, actor);
            } else {
                medicineRepository.save(new Medicine(null, suggestion.name(), suggestion.category(),
                        suggestion.unit(), suggestion.suggestedQuantity(), 0, null, null,
                        LocalDateTime.now(clock)));
            }
            applied++;
        }
        return applied;
    }
}
