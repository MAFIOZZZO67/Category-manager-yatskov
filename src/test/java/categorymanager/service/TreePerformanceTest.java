package categorymanager.service;

import categorymanager.model.Category;
import categorymanager.model.CategoryNode;
import categorymanager.repository.CategoryRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** NFR-2: дерево з 1000 категорій будується за 1 секунду одним запитом. */
class TreePerformanceTest {

    private static final int CATEGORY_COUNT = 1000;
    private static final long MAX_MILLIS = 1000;

    /** Репозиторій у пам'яті, який рахує виклики findAll. */
    private static class CountingRepository implements CategoryRepository {
        private final List<Category> data = new ArrayList<>();
        private int findAllCalls;

        @Override
        public Category save(Category category) {
            Category saved = category.toBuilder().id((long) data.size() + 1).build();
            data.add(saved);
            return saved;
        }

        @Override
        public Optional<Category> findById(long id) {
            return data.stream().filter(c -> c.id() == id).findFirst();
        }

        @Override
        public List<Category> findAll() {
            findAllCalls++;
            return new ArrayList<>(data);
        }

        @Override
        public void rename(long id, String newName) {
        }

        @Override
        public void delete(long id) {
        }

        @Override
        public void resetIdCounterIfEmpty() {
        }
    }

    @Test
    void treeOf1000CategoriesIsBuiltFastWithOneQuery() {
        CountingRepository repository = new CountingRepository();
        // 10 коренів, у кожного 99 дітей
        for (int i = 0; i < 10; i++) {
            Category root = repository.save(Category.builder().name("Корінь " + i).build());
            for (int j = 0; j < 99; j++) {
                repository.save(Category.builder().name("Дитина " + j).parentId(root.id()).build());
            }
        }
        CategoryService service = new CategoryService(repository);

        long start = System.currentTimeMillis();
        List<CategoryNode> tree = service.buildTree();
        long millis = System.currentTimeMillis() - start;

        assertEquals(1, repository.findAllCalls);
        assertTrue(millis <= MAX_MILLIS, "дерево будувалось " + millis + " мс");
        int total = 0;
        for (CategoryNode root : tree) {
            total += root.countAll();
        }
        assertEquals(CATEGORY_COUNT, total);
    }
}
