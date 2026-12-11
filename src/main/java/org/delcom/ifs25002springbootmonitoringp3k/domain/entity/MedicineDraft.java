package org.delcom.ifs25002springbootmonitoringp3k.domain.entity;

import java.time.LocalDate;

/**
 * Data form obat sebelum divalidasi dan disimpan oleh use case.
 */
public record MedicineDraft(
        String name,
        String category,
        String unit,
        int stock,
        int minStock,
        LocalDate expiryDate,
        String imagePath) {
}
