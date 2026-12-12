package categorymanager.repository;

import categorymanager.model.Category;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcCategoryRepository implements CategoryRepository {

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS categories (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                name VARCHAR(50) NOT NULL,
                parent_id BIGINT,
                created_at TIMESTAMP NOT NULL,
                FOREIGN KEY (parent_id) REFERENCES categories(id) ON DELETE CASCADE
            )""";
    private static final String INSERT = "INSERT INTO categories (name, parent_id, created_at) VALUES (?, ?, ?)";
    private static final String SELECT_BY_ID = "SELECT * FROM categories WHERE id = ?";
    private static final String SELECT_ALL = "SELECT * FROM categories ORDER BY id";
    private static final String UPDATE_NAME = "UPDATE categories SET name = ? WHERE id = ?";
    private static final String DELETE = "DELETE FROM categories WHERE id = ?";
    private static final String COUNT = "SELECT COUNT(*) FROM categories";
    private static final String RESTART_ID = "ALTER TABLE categories ALTER COLUMN id RESTART WITH 1";

    private final String url;

    public JdbcCategoryRepository(String url) {
        this.url = url;
        createTable();
    }

    @Override
    public Category save(Category category) {
        try (Connection connection = connect();
             PreparedStatement ps = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, category.name());
            if (category.parentId() == null) {
                ps.setNull(2, Types.BIGINT);
            } else {
                ps.setLong(2, category.parentId());
            }
            ps.setTimestamp(3, Timestamp.valueOf(category.createdAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return category.toBuilder().id(keys.getLong(1)).build();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не вдалося зберегти категорію", e);
        }
    }

    @Override
    public Optional<Category> findById(long id) {
        try (Connection connection = connect();
             PreparedStatement ps = connection.prepareStatement(SELECT_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не вдалося знайти категорію", e);
        }
    }

    @Override
    public List<Category> findAll() {
        List<Category> result = new ArrayList<>();
        try (Connection connection = connect();
             PreparedStatement ps = connection.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не вдалося прочитати категорії", e);
        }
        return result;
    }

    @Override
    public void rename(long id, String newName) {
        try (Connection connection = connect();
             PreparedStatement ps = connection.prepareStatement(UPDATE_NAME)) {
            ps.setString(1, newName);
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Не вдалося перейменувати категорію", e);
        }
    }

    @Override
    public void delete(long id) {
        try (Connection connection = connect();
             PreparedStatement ps = connection.prepareStatement(DELETE)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Не вдалося видалити категорію", e);
        }
    }

    @Override
    public void resetIdCounterIfEmpty() {
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(COUNT)) {
            rs.next();
            if (rs.getLong(1) == 0) {
                statement.execute(RESTART_ID);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не вдалося скинути лічильник id", e);
        }
    }

    private Category mapRow(ResultSet rs) throws SQLException {
        return Category.builder()
                .id(rs.getLong("id"))
                .name(rs.getString("name"))
                .parentId(rs.getObject("parent_id", Long.class))
                .createdAt(rs.getTimestamp("created_at").toLocalDateTime())
                .build();
    }

    private void createTable() {
        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {
            statement.execute(CREATE_TABLE);
        } catch (SQLException e) {
            throw new DatabaseException("Не вдалося створити таблицю", e);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }
}
