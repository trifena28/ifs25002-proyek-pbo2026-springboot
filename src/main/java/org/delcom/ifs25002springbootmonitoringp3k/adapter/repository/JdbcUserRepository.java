package org.delcom.ifs25002springbootmonitoringp3k.adapter.repository;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Role;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.EntityNotFoundException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.UserRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcUserRepository implements UserRepository {

    private final DataSource dataSource;

    public JdbcUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public User save(User user) {
        if (user.id() == null) {
            return insert(user);
        }
        update(user);
        return user;
    }

    private User insert(User user) {
        String sql = "INSERT INTO users (username, password_hash, full_name, role, photo_path) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, user.username());
            statement.setString(2, user.passwordHash());
            statement.setString(3, user.fullName());
            statement.setString(4, user.role().name());
            statement.setString(5, user.photoPath());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return new User(keys.getInt(1), user.username(), user.passwordHash(), user.fullName(),
                        user.role(), user.photoPath());
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal menyimpan pengguna", exception);
        }
    }

    private void update(User user) {
        String sql = "UPDATE users SET username = ?, password_hash = ?, full_name = ?, role = ?, photo_path = ? "
                + "WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.username());
            statement.setString(2, user.passwordHash());
            statement.setString(3, user.fullName());
            statement.setString(4, user.role().name());
            statement.setString(5, user.photoPath());
            statement.setInt(6, user.id());
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("Pengguna tidak ditemukan");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memperbarui pengguna", exception);
        }
    }

    @Override
    public Optional<User> findById(Integer id) {
        return findOne("SELECT * FROM users WHERE id = ?", statement -> statement.setInt(1, id));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return findOne("SELECT * FROM users WHERE username = ?", statement -> statement.setString(1, username));
    }

    private Optional<User> findOne(String sql, StatementBinder binder) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            return queryOne(statement);
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal membaca pengguna", exception);
        }
    }

    private static Optional<User> queryOne(PreparedStatement statement) throws SQLException {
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
    public List<User> findAll() {
        List<User> users = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM users");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                users.add(map(rows));
            }
            return users;
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal membaca pengguna", exception);
        }
    }

    @Override
    public void deleteById(Integer id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM users WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal menghapus pengguna", exception);
        }
    }

    private static User map(ResultSet rows) throws SQLException {
        return new User(rows.getInt("id"), rows.getString("username"), rows.getString("password_hash"),
                rows.getString("full_name"), Role.valueOf(rows.getString("role")), rows.getString("photo_path"));
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement statement) throws SQLException;
    }
}
