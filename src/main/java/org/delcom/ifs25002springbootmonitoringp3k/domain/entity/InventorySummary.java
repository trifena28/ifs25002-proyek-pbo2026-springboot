package org.delcom.ifs25002springbootmonitoringp3k.domain.entity;

import java.time.LocalDate;
import java.util.List;

public record InventorySummary(
        int totalTypes,
        int totalUnits,
        int lowStockCount,
        int expiringSoonCount) {

    public static InventorySummary of(List<Medicine> medicines, LocalDate today, int expiryWindowDays) {
        int totalTypes = medicines.size();
        int totalUnits = medicines.stream().mapToInt(Medicine::stock).sum();
        int lowStock = (int) medicines.stream().filter(Medicine::isLowStock).count();
        LocalDate limit = today.plusDays(expiryWindowDays);
        int expiring = (int) medicines.stream()
                .filter(medicine -> medicine.expiryDate() != null && !medicine.expiryDate().isAfter(limit))
                .count();
        return new InventorySummary(totalTypes, totalUnits, lowStock, expiring);
    }
}
