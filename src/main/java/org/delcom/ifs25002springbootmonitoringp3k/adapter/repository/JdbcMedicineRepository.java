package org.delcom.ifs25002springbootmonitoringp3k.adapter.repository;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.MedicineRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcMedicineRepository implements MedicineRepository {

    private final DataSource dataSource;

    public JdbcMedicineRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Medicine save(Medicine medicine) {
        if (medicine.id() == null) {
            return insert(medicine);
        }
        update(medicine);
        return medicine;
    }

    private Medicine insert(Medicine medicine) {
        String sql = "INSERT INTO medicines (name, category, unit, stock, min_stock, expiry_date, image_path, "
                + "updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, medicine);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return new Medicine(keys.getInt(1), medicine.name(), medicine.category(), medicine.unit(),
                        medicine.stock(), medicine.minStock(), medicine.expiryDate(), medicine.imagePath(),
                        medicine.updatedAt());
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal menyimpan obat", exception);
        }
    }

    private void update(Medicine medicine) {
        String sql = "UPDATE medicines SET name = ?, category = ?, unit = ?, stock = ?, min_stock = ?, "
                + "expiry_date = ?, image_path = ?, updated_at = ? WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, medicine);
            statement.setInt(9, medicine.id());
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("Obat tidak ditemukan");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memperbarui obat", exception);
        }
    }

    private static void bind(PreparedStatement statement, Medicine medicine) throws SQLException {
        statement.setString(1, medicine.name());
        statement.setString(2, medicine.category());
        statement.setString(3, medicine.unit());
        statement.setInt(4, medicine.stock());
        statement.setInt(5, medicine.minStock());
        LocalDate expiry = medicine.expiryDate();
        if (expiry == null) {
            statement.setNull(6, java.sql.Types.DATE);
        } else {
            statement.setDate(6, Date.valueOf(expiry));
        }
        statement.setString(7, medicine.imagePath());
        statement.setTimestamp(8, Timestamp.valueOf(medicine.updatedAt()));
    }

    @Override
    public Optional<Medicine> findById(Integer id) {
        return findOne("SELECT * FROM medicines WHERE id = ?", id);
    }

    @Override
    public Optional<Medicine> findByName(String name) {
        return findOne("SELECT * FROM medicines WHERE LOWER(name) = LOWER(?)", name);
    }

    private Optional<Medicine> findOne(String sql, Object parameter) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, parameter);
            return queryOne(statement);
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal membaca obat", exception);
        }
    }

    private static Optional<Medicine> queryOne(PreparedStatement statement) throws SQLException {
        ResultSet rows = statement.executeQuery();
        try {
            if (rows.next()) {
                return Optional.of(map(rows));
            }
            return Optional.empty();
        } finally {
            rows.close();
        }
    }

    @Override
    public List<Medicine> findAll() {
        List<Medicine> medicines = new ArrayList<>();
        String sql = "SELECT * FROM medicines ORDER BY updated_at DESC, id DESC";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                medicines.add(map(rows));
            }
            return medicines;
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal membaca obat", exception);
        }
    }

    @Override
    public Medicine updateStock(int id, int newStock) {
        Medicine medicine = findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Obat tidak ditemukan"));
        String sql = "UPDATE medicines SET stock = ?, updated_at = ? WHERE id = ?";
        LocalDateTime updatedAt = LocalDateTime.now();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, newStock);
            statement.setTimestamp(2, Timestamp.valueOf(updatedAt));
            statement.setInt(3, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memperbarui stok", exception);
        }
        return new Medicine(id, medicine.name(), medicine.category(), medicine.unit(), newStock,
                medicine.minStock(), medicine.expiryDate(), medicine.imagePath(), updatedAt);
    }

    @Override
    public long count() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM medicines");
             ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getLong(1);
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal menghitung obat", exception);
        }
    }

    @Override
    public void deleteById(Integer id) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement movements = connection.prepareStatement(
                        "DELETE FROM stock_movements WHERE medicine_id = ?")) {
                    movements.setInt(1, id);
                    movements.executeUpdate();
                }
                try (PreparedStatement medicine = connection.prepareStatement(
                        "DELETE FROM medicines WHERE id = ?")) {
                    medicine.setInt(1, id);
                    medicine.executeUpdate();
                }
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal menghapus obat", exception);
        }
    }

    private static Medicine map(ResultSet rows) throws SQLException {
        Date expiry = rows.getDate("expiry_date");
        return new Medicine(rows.getInt("id"), rows.getString("name"), rows.getString("category"),
                rows.getString("unit"), rows.getInt("stock"), rows.getInt("min_stock"),
                expiry == null ? null : expiry.toLocalDate(), rows.getString("image_path"),
                rows.getTimestamp("updated_at").toLocalDateTime());
    }
}
