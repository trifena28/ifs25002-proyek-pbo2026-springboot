package org.delcom.ifs25002springbootmonitoringp3k.domain.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record Medicine(
        Integer id,
        String name,
        String category,
        String unit,
        int stock,
        int minStock,
        LocalDate expiryDate,
        String imagePath,
        LocalDateTime updatedAt) {

    public Medicine withStock(int newStock) {
        return new Medicine(id, name, category, unit, newStock, minStock, expiryDate, imagePath, updatedAt);
    }

    public boolean isLowStock() {
        return stock <= minStock;
    }
}
