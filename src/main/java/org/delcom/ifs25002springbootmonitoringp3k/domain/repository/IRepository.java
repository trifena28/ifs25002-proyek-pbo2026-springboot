package org.delcom.ifs25002springbootmonitoringp3k.domain.repository;

import java.util.List;
import java.util.Optional;

/**
 * Kontrak repository generik yang dipakai ulang oleh seluruh repository domain.
 */
public interface IRepository<T, ID> {

    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    void deleteById(ID id);
}
