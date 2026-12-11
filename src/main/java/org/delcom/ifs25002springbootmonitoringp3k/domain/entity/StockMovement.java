package org.delcom.ifs25002springbootmonitoringp3k.domain.entity;

import java.time.LocalDateTime;

public record StockMovement(
        Integer id,
        int medicineId,
        String medicineName,
        int userId,
        String userName,
        MovementType type,
        int quantity,
        String note,
        String proofPath,
        LocalDateTime createdAt) {
}
