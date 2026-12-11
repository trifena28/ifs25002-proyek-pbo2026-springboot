package org.delcom.ifs25002springbootmonitoringp3k.domain.entity;

/**
 * Saran obat dari AI berdasarkan gejala yang diceritakan pengguna.
 * Data stok dipakai untuk menandai apakah obat tersedia di katalog P3K.
 */
public record SymptomRecommendation(
        String medicineName,
        String category,
        String unit,
        String dosage,
        String reason,
        String warning,
        int availableStock) {

    public boolean isValid() {
        return hasText(medicineName)
                && hasText(category)
                && hasText(unit)
                && hasText(dosage)
                && hasText(reason)
                && availableStock >= 0;
    }

    public boolean isAvailable() {
        return availableStock > 0;
    }

    /**
     * Menyelaraskan saran dengan data stok asli di inventaris.
     */
    public SymptomRecommendation withInventory(Medicine medicine) {
        return new SymptomRecommendation(medicine.name(), medicine.category(), medicine.unit(),
                dosage, reason, warning, medicine.stock());
    }

    /**
     * Dipakai saat obat tidak ditemukan di inventaris.
     */
    public SymptomRecommendation withAvailability(int stock) {
        return new SymptomRecommendation(medicineName, category, unit, dosage, reason, warning,
                Math.max(stock, 0));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
