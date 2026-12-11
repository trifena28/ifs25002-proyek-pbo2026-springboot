package org.delcom.ifs25002springbootmonitoringp3k.usecase;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.MedicineRepository;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.StockMovementRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

public class StockMovementUseCase {

    private final MedicineRepository medicineRepository;
    private final StockMovementRepository stockMovementRepository;
    private final Clock clock;

    public StockMovementUseCase(MedicineRepository medicineRepository,
                                StockMovementRepository stockMovementRepository,
                                Clock clock) {
        this.medicineRepository = medicineRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.clock = clock;
    }

    public StockMovement record(int medicineId, MovementType type, int quantity,
                                String note, String proofPath, User actor) {
        if (actor == null || actor.id() == null) {
            throw new ValidationException("Pengguna tidak valid");
        }
        if (type == null) {
            throw new ValidationException("Tipe pergerakan wajib dipilih");
        }
        if (quantity <= 0) {
            throw new ValidationException("Jumlah harus lebih dari 0");
        }
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new EntityNotFoundException("Obat tidak ditemukan"));

        int stockDelta = type == MovementType.IN ? quantity : -quantity;
        long newStock = (long) medicine.stock() + stockDelta;
        if (newStock < 0) {
            throw new ValidationException("Stok tidak cukup (tersisa " + medicine.stock() + ")");
        }
        if (newStock > Integer.MAX_VALUE) {
            throw new ValidationException("Stok melebihi batas maksimum");
        }

        StockMovement movement = new StockMovement(null, medicine.id(), medicine.name(), actor.id(),
                actor.fullName(), type, quantity, note, proofPath, LocalDateTime.now(clock));
        return stockMovementRepository.record(movement);
    }

    public List<StockMovement> findAll() {
        return stockMovementRepository.findAllDetailed();
    }

    public List<StockMovement> findByUser(int userId) {
        if (userId <= 0) {
            throw new ValidationException("Pengguna tidak valid");
        }
        return stockMovementRepository.findByUserIdDetailed(userId);
    }

    public void delete(int movementId, User actor) {
        if (actor == null || !actor.isAdmin()) {
            throw new ValidationException("Hanya admin yang boleh menghapus pergerakan");
        }
        StockMovement movement = stockMovementRepository.findById(movementId)
                .orElseThrow(() -> new EntityNotFoundException("Pergerakan tidak ditemukan"));
        Medicine medicine = medicineRepository.findById(movement.medicineId())
                .orElseThrow(() -> new EntityNotFoundException("Obat tidak ditemukan"));

        int stockDelta = movement.type() == MovementType.IN
                ? -movement.quantity()
                : movement.quantity();
        long adjusted = (long) medicine.stock() + stockDelta;
        if (adjusted < 0) {
            throw new ValidationException("Stok tidak cukup untuk membatalkan pergerakan");
        }
        if (adjusted > Integer.MAX_VALUE) {
            throw new ValidationException("Stok melebihi batas maksimum");
        }
        stockMovementRepository.deleteAndAdjust(movementId);
    }
}
