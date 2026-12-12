package categorymanager.repository;

import categorymanager.model.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcCategoryRepositoryTest {

    private static final LocalDateTime DATE = LocalDateTime.of(2024, 10, 1, 12, 30, 15);

    @TempDir
    Path tempDir;

    private JdbcCategoryRepository repository;

    @BeforeEach
    void setUp() {
        // окрема база в пам'яті для кожного тесту
        repository = new JdbcCategoryRepository("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }

    private Category save(String name, Long parentId) {
        return repository.save(Category.builder().name(name).parentId(parentId).createdAt(DATE).build());
    }

    @Test
    void saveAssignsId() {
        Category saved = save("Електроніка", null);

        assertNotNull(saved.id());
        assertEquals("Електроніка", saved.name());
    }

    @Test
    void savedCategoryIsReadBackTheSame() {
        Category root = save("Електроніка", null);
        Category child = save("Телефони і планшети", root.id());

        assertEquals(Optional.of(root), repository.findById(root.id()));
        assertEquals(Optional.of(child), repository.findById(child.id()));
        assertNull(repository.findById(root.id()).get().parentId(), "NULL має лишитись null, а не 0");
    }

    @Test
    void findByIdReturnsEmptyForUnknownId() {
        assertTrue(repository.findById(999).isEmpty());
    }

    @Test
    void findAllOnEmptyDatabaseReturnsEmptyList() {
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void findAllReturnsEverything() {
        Category a = save("Електроніка", null);
        Category b = save("Телефони", a.id());
        Category c = save("Одяг", null);

        assertEquals(List.of(a, b, c), repository.findAll());
    }

    @Test
    void renameChangesOnlyName() {
        Category saved = save("Телефон", null);

        repository.rename(saved.id(), "Телефони");

        Category renamed = repository.findById(saved.id()).orElseThrow();
        assertEquals("Телефони", renamed.name());
        assertEquals(saved.createdAt(), renamed.createdAt());
    }

    @Test
    void deleteRemovesCategoryWithAllSubcategories() {
        Category electronics = save("Електроніка", null);
        Category phones = save("Телефони", electronics.id());
        save("Смартфони", phones.id());
        Category clothes = save("Одяг", null);

        repository.delete(electronics.id());

        assertEquals(List.of(clothes), repository.findAll());
    }

    @Test
    void idCounterRestartsWhenTableIsEmpty() {
        Category first = save("Електроніка", null);
        repository.delete(first.id());

        repository.resetIdCounterIfEmpty();

        assertEquals(1L, save("Одяг", null).id());
    }

    @Test
    void idCounterIsNotRestartedWhenTableHasRows() {
        save("Електроніка", null);
        Category second = save("Одяг", null);
        repository.delete(second.id());

        repository.resetIdCounterIfEmpty();

        assertEquals(3L, save("Книги", null).id());
    }

    @Test
    void nameWithQuotesIsStoredAsText() {
        String tricky = "'; DROP TABLE categories; --";

        Category saved = save(tricky, null);

        assertEquals(tricky, repository.findById(saved.id()).orElseThrow().name());
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void dataSurvivesRestart() {
        String url = "jdbc:h2:" + tempDir.resolve("categories");
        JdbcCategoryRepository first = new JdbcCategoryRepository(url);
        Category root = first.save(Category.builder().name("Електроніка").createdAt(DATE).build());
        Category child = first.save(Category.builder().name("Телефони").parentId(root.id()).createdAt(DATE).build());

        JdbcCategoryRepository afterRestart = new JdbcCategoryRepository(url);

        assertEquals(List.of(root, child), afterRestart.findAll());
    }
}
