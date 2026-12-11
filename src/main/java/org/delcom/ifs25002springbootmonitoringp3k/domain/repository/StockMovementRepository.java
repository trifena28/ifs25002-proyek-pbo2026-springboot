package org.delcom.ifs25002springbootmonitoringp3k.domain.repository;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;

import java.util.List;

public interface StockMovementRepository extends IRepository<StockMovement, Integer> {

    List<StockMovement> findAllDetailed();

    List<StockMovement> findByUserIdDetailed(int userId);

    /**
     * Menyimpan pergerakan sekaligus memperbarui stok obat dalam satu transaksi.
     */
    StockMovement record(StockMovement movement);

    /**
     * Menghapus pergerakan sekaligus menyesuaikan kembali stok obat dalam satu transaksi.
     */
    void deleteAndAdjust(int movementId);
}
