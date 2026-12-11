package org.delcom.ifs25002springbootmonitoringp3k.support;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.MedicineRepository;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.StockMovementRepository;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryStockMovementRepository implements StockMovementRepository {

    private final Map<Integer, StockMovement> movements = new LinkedHashMap<>();
    private final MedicineRepository medicineRepository;
    private int sequence = 1;

    public InMemoryStockMovementRepository(MedicineRepository medicineRepository) {
        this.medicineRepository = medicineRepository;
    }

    @Override
    public StockMovement save(StockMovement movement) {
        StockMovement stored = movement;
        if (movement.id() == null) {
            stored = copy(movement, sequence++);
        }
        movements.put(stored.id(), stored);
        return stored;
    }

    @Override
    public Optional<StockMovement> findById(Integer id) {
        return Optional.ofNullable(movements.get(id));
    }

    @Override
    public List<StockMovement> findAll() {
        return findAllDetailed();
    }

    @Override
    public List<StockMovement> findAllDetailed() {
        return movements.values().stream()
                .sorted(Comparator.comparing(StockMovement::id).reversed())
                .toList();
    }

    @Override
    public List<StockMovement> findByUserIdDetailed(int userId) {
        return findAllDetailed().stream().filter(movement -> movement.userId() == userId).toList();
    }

    @Override
    public StockMovement record(StockMovement movement) {
        Medicine medicine = medicineRepository.findById(movement.medicineId())
                .orElseThrow(() -> new EntityNotFoundException("Obat tidak ditemukan"));
        int stockDelta = movement.type() == MovementType.IN ? movement.quantity() : -movement.quantity();
        int newStock = medicine.stock() + stockDelta;
        if (newStock < 0) {
            throw new ValidationException("Stok tidak cukup (tersisa " + medicine.stock() + ")");
        }
        StockMovement stored = save(movement);
        medicineRepository.updateStock(movement.medicineId(), newStock);
        return stored;
    }

    @Override
    public void deleteAndAdjust(int movementId) {
        StockMovement movement = movements.get(movementId);
        if (movement == null) {
            throw new EntityNotFoundException("Pergerakan tidak ditemukan");
        }
        Medicine medicine = medicineRepository.findById(movement.medicineId())
                .orElseThrow(() -> new EntityNotFoundException("Obat tidak ditemukan"));
        int stockDelta = movement.type() == MovementType.IN ? -movement.quantity() : movement.quantity();
        int adjustedStock = medicine.stock() + stockDelta;
        if (adjustedStock < 0) {
            throw new ValidationException("Stok tidak cukup untuk membatalkan pergerakan");
        }
        medicineRepository.updateStock(movement.medicineId(), adjustedStock);
        movements.remove(movementId);
    }

    @Override
    public void deleteById(Integer id) {
        movements.remove(id);
    }

    private static StockMovement copy(StockMovement movement, int id) {
        return new StockMovement(id, movement.medicineId(), movement.medicineName(), movement.userId(),
                movement.userName(), movement.type(), movement.quantity(), movement.note(),
                movement.proofPath(), movement.createdAt());
    }
}
