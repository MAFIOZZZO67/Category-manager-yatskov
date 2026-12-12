package categorymanager.service;

import categorymanager.model.Category;
import categorymanager.model.CategoryNode;
import categorymanager.repository.JdbcCategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CategoryServiceTest {

    private JdbcCategoryRepository repository;
    private CategoryService service;

    @BeforeEach
    void setUp() {
        repository = new JdbcCategoryRepository("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        service = new CategoryService(repository);
    }

    // ---------- додавання ----------

    @Test
    void addRootSavesTrimmedName() {
        Category saved = service.addRoot("  Електроніка  ");

        assertEquals("Електроніка", saved.name());
        assertTrue(saved.isRoot());
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void emptyNameIsRejected() {
        assertThrows(CategoryException.class, () -> service.addRoot(""));
        assertThrows(CategoryException.class, () -> service.addRoot("   "));
        assertThrows(CategoryException.class, () -> service.addRoot(null));
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void nameOf50CharsIsAllowedAnd51IsNot() {
        assertDoesNotThrow(() -> service.addRoot("а".repeat(50)));
        assertThrows(CategoryException.class, () -> service.addRoot("б".repeat(51)));
    }

    @Test
    void duplicateRootIsRejectedIgnoringCase() {
        service.addRoot("Електроніка");

        assertThrows(CategoryException.class, () -> service.addRoot("ЕЛЕКТРОНІКА"));
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void addSubcategorySetsParent() {
        Category parent = service.addRoot("Електроніка");

        Category child = service.addSubcategory(parent.id(), "Телефони");

        assertEquals(parent.id(), child.parentId());
    }

    @Test
    void addSubcategoryToUnknownParentFails() {
        CategoryException e = assertThrows(CategoryException.class,
                () -> service.addSubcategory(999, "Телефони"));

        assertTrue(e.getMessage().contains("999"));
    }

    @Test
    void duplicateSubcategoryIsRejected() {
        Category parent = service.addRoot("Електроніка");
        service.addSubcategory(parent.id(), "Телефони");

        assertThrows(CategoryException.class, () -> service.addSubcategory(parent.id(), "телефони"));
    }

    @Test
    void sameNameUnderDifferentParentsIsAllowed() {
        Category men = service.addRoot("Чоловічий одяг");
        Category women = service.addRoot("Жіночий одяг");
        service.addSubcategory(men.id(), "Куртки");

        assertDoesNotThrow(() -> service.addSubcategory(women.id(), "Куртки"));
    }

    @Test
    void subcategoryWithSameNameAsRootIsAllowed() {
        Category root = service.addRoot("Аксесуари");

        assertDoesNotThrow(() -> service.addSubcategory(root.id(), "Аксесуари"));
    }

    @Test
    void fiveLevelsAreAllowedButSixthIsNot() {
        Category level = service.addRoot("Рівень 1");
        for (int i = 2; i <= CategoryService.MAX_DEPTH; i++) {
            level = service.addSubcategory(level.id(), "Рівень " + i);
        }
        long lastId = level.id();

        assertThrows(CategoryException.class, () -> service.addSubcategory(lastId, "Рівень 6"));
        assertEquals(CategoryService.MAX_DEPTH, repository.findAll().size());
    }

    // ---------- перейменування і видалення ----------

    @Test
    void renameChangesName() {
        Category category = service.addRoot("Телефон");

        service.rename(category.id(), "Телефони");

        assertEquals("Телефони", repository.findById(category.id()).orElseThrow().name());
    }

    @Test
    void renameToExistingNameFails() {
        service.addRoot("Електроніка");
        Category other = service.addRoot("Одяг");

        assertThrows(CategoryException.class, () -> service.rename(other.id(), "електроніка"));
        assertEquals("Одяг", repository.findById(other.id()).orElseThrow().name());
    }

    @Test
    void renameUnknownCategoryFails() {
        assertThrows(CategoryException.class, () -> service.rename(999, "Назва"));
    }

    @Test
    void deleteReturnsNumberOfDeletedCategories() {
        Category electronics = service.addRoot("Електроніка");
        Category phones = service.addSubcategory(electronics.id(), "Телефони");
        service.addSubcategory(phones.id(), "Смартфони");
        service.addSubcategory(electronics.id(), "Ноутбуки");
        service.addRoot("Одяг");

        int deleted = service.delete(electronics.id());

        assertEquals(4, deleted);
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void deleteLeafRemovesOnlyIt() {
        Category electronics = service.addRoot("Електроніка");
        Category phones = service.addSubcategory(electronics.id(), "Телефони");

        assertEquals(1, service.delete(phones.id()));
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void deleteUnknownCategoryFails() {
        assertThrows(CategoryException.class, () -> service.delete(999));
    }

    @Test
    void deleteSeveralCategoriesAtOnce() {
        Category electronics = service.addRoot("Електроніка");
        service.addSubcategory(electronics.id(), "Телефони");
        Category clothes = service.addRoot("Одяг");
        Category books = service.addRoot("Книги");

        int deleted = service.delete(List.of(electronics.id(), clothes.id()));

        assertEquals(3, deleted);
        assertEquals(List.of(books), repository.findAll());
    }

    @Test
    void deleteParentAndItsChildTogetherCountsChildOnce() {
        Category electronics = service.addRoot("Електроніка");
        Category phones = service.addSubcategory(electronics.id(), "Телефони");
        service.addSubcategory(phones.id(), "Смартфони");

        int deleted = service.delete(List.of(phones.id(), electronics.id()));

        assertEquals(3, deleted);
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void sameIdTwiceIsDeletedOnce() {
        Category clothes = service.addRoot("Одяг");

        assertEquals(1, service.delete(List.of(clothes.id(), clothes.id())));
    }

    @Test
    void unknownIdInListDeletesNothing() {
        Category clothes = service.addRoot("Одяг");

        CategoryException e = assertThrows(CategoryException.class,
                () -> service.delete(List.of(clothes.id(), 999L)));

        assertTrue(e.getMessage().contains("999"));
        assertEquals(1, repository.findAll().size(), "жодну категорію не мали видалити");
    }

    @Test
    void emptyListOfIdsIsRejected() {
        assertThrows(CategoryException.class, () -> service.delete(List.of()));
    }

    @Test
    void idsStartFromOneAgainAfterEverythingIsDeleted() {
        Category first = service.addRoot("Електроніка");
        Category second = service.addRoot("Одяг");
        service.delete(List.of(first.id(), second.id()));

        Category next = service.addRoot("Книги");

        assertEquals(1L, next.id());
    }

    @Test
    void idsAreNotReusedWhileOtherCategoriesExist() {
        service.addRoot("Електроніка");
        Category second = service.addRoot("Одяг");
        service.delete(second.id());

        Category next = service.addRoot("Книги");

        assertEquals(3L, next.id(), "id 2 не можна віддати іншій категорії, поки таблиця не порожня");
    }

    // ---------- дерево і пошук ----------

    @Test
    void emptyDatabaseGivesEmptyTree() {
        assertTrue(service.buildTree().isEmpty());
    }

    @Test
    void buildTreePutsChildrenUnderParentsSortedByName() {
        Category electronics = service.addRoot("Електроніка");
        service.addRoot("Абетка");
        service.addSubcategory(electronics.id(), "Телефони");
        service.addSubcategory(electronics.id(), "Ноутбуки");

        List<CategoryNode> roots = service.buildTree();

        assertEquals(2, roots.size());
        assertEquals("Абетка", roots.get(0).getCategory().name());
        CategoryNode electronicsNode = roots.get(1);
        assertEquals("Електроніка", electronicsNode.getCategory().name());
        assertEquals("Ноутбуки", electronicsNode.getChildren().get(0).getCategory().name());
        assertEquals("Телефони", electronicsNode.getChildren().get(1).getCategory().name());
    }

    @Test
    void searchReturnsFullPath() {
        Category electronics = service.addRoot("Електроніка");
        Category phones = service.addSubcategory(electronics.id(), "Телефони");
        service.addSubcategory(phones.id(), "Смартфони");

        assertEquals(List.of("Електроніка > Телефони > Смартфони"), service.search("смарт"));
    }

    @Test
    void searchFindsAllMatchesIgnoringCase() {
        Category electronics = service.addRoot("Електроніка");
        service.addSubcategory(electronics.id(), "Телефони");
        service.addRoot("Телевізори");

        List<String> result = service.search("ТЕЛЕ");

        assertEquals(2, result.size());
        assertTrue(result.contains("Електроніка > Телефони"));
        assertTrue(result.contains("Телевізори"));
    }

    @Test
    void searchWithoutMatchesOrWithEmptyTextReturnsEmptyList() {
        service.addRoot("Електроніка");

        assertTrue(service.search("меблі").isEmpty());
        assertTrue(service.search("").isEmpty());
        assertTrue(service.search(null).isEmpty());
    }
}
