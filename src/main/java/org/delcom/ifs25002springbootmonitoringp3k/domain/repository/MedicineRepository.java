package org.delcom.ifs25002springbootmonitoringp3k.domain.repository;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;

import java.util.Optional;

public interface MedicineRepository extends IRepository<Medicine, Integer> {

    Optional<Medicine> findByName(String name);

    Medicine updateStock(int id, int newStock);

    long count();
}
