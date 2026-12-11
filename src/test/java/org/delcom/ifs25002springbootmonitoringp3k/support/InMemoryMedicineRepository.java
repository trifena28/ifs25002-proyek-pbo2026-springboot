package org.delcom.ifs25002springbootmonitoringp3k.support;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.MedicineRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryMedicineRepository implements MedicineRepository {

    private final Map<Integer, Medicine> medicines = new LinkedHashMap<>();
    private int sequence = 1;

    @Override
    public Medicine save(Medicine medicine) {
        Medicine stored = medicine;
        if (medicine.id() == null) {
            stored = new Medicine(sequence++, medicine.name(), medicine.category(), medicine.unit(),
                    medicine.stock(), medicine.minStock(), medicine.expiryDate(), medicine.imagePath(),
                    medicine.updatedAt());
        }
        medicines.put(stored.id(), stored);
        return stored;
    }

    @Override
    public Optional<Medicine> findById(Integer id) {
        return Optional.ofNullable(medicines.get(id));
    }

    @Override
    public Optional<Medicine> findByName(String name) {
        return medicines.values().stream()
                .filter(medicine -> medicine.name().equalsIgnoreCase(name))
                .findFirst();
    }

    @Override
    public List<Medicine> findAll() {
        return new ArrayList<>(medicines.values());
    }

    @Override
    public Medicine updateStock(int id, int newStock) {
        Medicine medicine = findById(id).orElseThrow(() -> new EntityNotFoundException("Obat tidak ditemukan"));
        Medicine updated = medicine.withStock(newStock);
        medicines.put(id, updated);
        return updated;
    }

    @Override
    public long count() {
        return medicines.size();
    }

    @Override
    public void deleteById(Integer id) {
        medicines.remove(id);
    }
}
