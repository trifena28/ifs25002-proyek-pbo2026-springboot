package org.delcom.ifs25002springbootmonitoringp3k.adapter.repository;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.ValidationException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.StockMovementRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcStockMovementRepository implements StockMovementRepository {

    private static final String SELECT_DETAILED = "SELECT s.id, s.medicine_id, m.name AS medicine_name, "
            + "s.user_id, u.full_name AS user_name, s.type, s.quantity, s.note, s.proof_path, s.created_at "
            + "FROM stock_movements s "
            + "JOIN medicines m ON m.id = s.medicine_id "
            + "JOIN users u ON u.id = s.user_id ";

    private final DataSource dataSource;

    public JdbcStockMovementRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public StockMovement save(StockMovement movement) {
        if (movement.id() == null) {
            try (Connection connection = dataSource.getConnection()) {
                connection.setAutoCommit(false);
                try {
                    StockMovement saved = insert(connection, movement);
                    connection.commit();
                    return saved;
                } catch (SQLException exception) {
                    connection.rollback();
                    throw exception;
                }
            } catch (SQLException exception) {
                throw new IllegalStateException("Gagal menyimpan pergerakan", exception);
            }
        }
        update(movement);
        return movement;
    }

    private void update(StockMovement movement) {
        String sql = "UPDATE stock_movements SET medicine_id = ?, user_id = ?, type = ?, quantity = ?, "
                + "note = ?, proof_path = ?, created_at = ? WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, movement);
            statement.setInt(8, movement.id());
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("Pergerakan tidak ditemukan");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memperbarui pergerakan", exception);
        }
    }

    @Override
    public StockMovement record(StockMovement movement) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int stockDelta = movement.type() == MovementType.IN ? movement.quantity() : -movement.quantity();
                if (!updateStock(connection, movement.medicineId(), stockDelta)) {
                    int currentStock = findStock(connection, movement.medicineId());
                    if (stockDelta < 0) {
                        throw new ValidationException("Stok tidak cukup (tersisa " + currentStock + ")");
                    }
                    throw new ValidationException("Stok melebihi batas maksimum");
                }
                StockMovement saved = insert(connection, movement);
                connection.commit();
                return saved;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal mencatat pergerakan", exception);
        }
    }

    @Override
    public void deleteAndAdjust(int movementId) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                MovementAdjustment adjustment = findMovementForUpdate(connection, movementId);
                if (!updateStock(connection, adjustment.medicineId(), adjustment.stockDelta())) {
                    findStock(connection, adjustment.medicineId());
                    if (adjustment.stockDelta() < 0) {
                        throw new ValidationException("Stok tidak cukup untuk membatalkan pergerakan");
                    }
                    throw new ValidationException("Stok melebihi batas maksimum");
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM stock_movements WHERE id = ?")) {
                    statement.setInt(1, movementId);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal menghapus pergerakan", exception);
        }
    }

    private static MovementAdjustment findMovementForUpdate(Connection connection, int movementId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT medicine_id, type, quantity FROM stock_movements WHERE id = ? FOR UPDATE")) {
            statement.setInt(1, movementId);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    MovementType type = MovementType.valueOf(rows.getString("type"));
                    int quantity = rows.getInt("quantity");
                    int stockDelta = type == MovementType.IN ? -quantity : quantity;
                    return new MovementAdjustment(rows.getInt("medicine_id"), stockDelta);
                }
                throw new EntityNotFoundException("Pergerakan tidak ditemukan");
            }
        }
    }

    private static boolean updateStock(Connection connection, int medicineId, int stockDelta) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE medicines SET stock = stock + ?, updated_at = ? "
                        + "WHERE id = ? AND CAST(stock AS BIGINT) + ? BETWEEN 0 AND 2147483647")) {
            statement.setInt(1, stockDelta);
            statement.setTimestamp(2, Timestamp.valueOf(java.time.LocalDateTime.now()));
            statement.setInt(3, medicineId);
            statement.setInt(4, stockDelta);
            return statement.executeUpdate() == 1;
        }
    }

    private static int findStock(Connection connection, int medicineId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT stock FROM medicines WHERE id = ?")) {
            statement.setInt(1, medicineId);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return rows.getInt("stock");
                }
                throw new EntityNotFoundException("Obat tidak ditemukan");
            }
        }
    }

    private static StockMovement insert(Connection connection, StockMovement movement) throws SQLException {
        String sql = "INSERT INTO stock_movements (medicine_id, user_id, type, quantity, note, proof_path, "
                + "created_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, movement);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return new StockMovement(keys.getInt(1), movement.medicineId(), movement.medicineName(),
                        movement.userId(), movement.userName(), movement.type(), movement.quantity(),
                        movement.note(), movement.proofPath(), movement.createdAt());
            }
        }
    }

    private static void bind(PreparedStatement statement, StockMovement movement) throws SQLException {
        statement.setInt(1, movement.medicineId());
        statement.setInt(2, movement.userId());
        statement.setString(3, movement.type().name());
        statement.setInt(4, movement.quantity());
        statement.setString(5, movement.note());
        statement.setString(6, movement.proofPath());
        statement.setTimestamp(7, Timestamp.valueOf(movement.createdAt()));
    }

    @Override
    public Optional<StockMovement> findById(Integer id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_DETAILED + "WHERE s.id = ?")) {
            statement.setInt(1, id);
            return queryOne(statement);
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal membaca pergerakan", exception);
        }
    }

    private static Optional<StockMovement> queryOne(PreparedStatement statement) throws SQLException {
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
    public List<StockMovement> findAll() {
        return findAllDetailed();
    }

    @Override
    public List<StockMovement> findAllDetailed() {
        return query(SELECT_DETAILED + "ORDER BY s.created_at DESC, s.id DESC", null);
    }

    @Override
    public List<StockMovement> findByUserIdDetailed(int userId) {
        return query(SELECT_DETAILED + "WHERE s.user_id = ? ORDER BY s.created_at DESC, s.id DESC", userId);
    }

    private List<StockMovement> query(String sql, Integer userId) {
        List<StockMovement> movements = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (userId != null) {
                statement.setInt(1, userId);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    movements.add(map(rows));
                }
            }
            return movements;
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal membaca pergerakan", exception);
        }
    }

    @Override
    public void deleteById(Integer id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM stock_movements WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal menghapus pergerakan", exception);
        }
    }

    private static StockMovement map(ResultSet rows) throws SQLException {
        return new StockMovement(rows.getInt("id"), rows.getInt("medicine_id"), rows.getString("medicine_name"),
                rows.getInt("user_id"), rows.getString("user_name"),
                MovementType.valueOf(rows.getString("type")), rows.getInt("quantity"), rows.getString("note"),
                rows.getString("proof_path"), rows.getTimestamp("created_at").toLocalDateTime());
    }

    private record MovementAdjustment(int medicineId, int stockDelta) {
    }
}
