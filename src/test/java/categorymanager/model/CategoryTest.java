package categorymanager.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class CategoryTest {

    private static final LocalDateTime DATE = LocalDateTime.of(2024, 10, 1, 12, 0);

    @Test
    void builderSetsAllFields() {
        Category category = Category.builder()
                .id(7L)
                .name("Смартфони")
                .parentId(3L)
                .createdAt(DATE)
                .build();

        assertEquals(7L, category.id());
        assertEquals("Смартфони", category.name());
        assertEquals(3L, category.parentId());
        assertEquals(DATE, category.createdAt());
    }

    @Test
    void idAndParentIdAreNotMixedUp() {
        Category category = Category.builder().id(1L).parentId(2L).name("А").build();

        assertEquals(1L, category.id());
        assertEquals(2L, category.parentId());
    }

    @Test
    void newCategoryHasNoIdAndNoParent() {
        Category category = Category.builder().name("Електроніка").build();

        assertNull(category.id());
        assertNull(category.parentId());
        assertTrue(category.isRoot());
    }

    @Test
    void categoryWithParentIsNotRoot() {
        Category category = Category.builder().name("Телефони").parentId(1L).build();

        assertFalse(category.isRoot());
    }

    @Test
    void createdAtIsFilledAutomatically() {
        Category category = Category.builder().name("Електроніка").build();

        assertNotNull(category.createdAt());
        assertEquals(0, category.createdAt().getNano(), "час без долей секунди");
    }

    @Test
    void toBuilderCopiesFieldsAndDoesNotChangeOriginal() {
        Category original = Category.builder().id(5L).name("Ноутбуки").parentId(1L).createdAt(DATE).build();

        Category copy = original.toBuilder().name("Лептопи").build();

        assertEquals(new Category(5L, "Лептопи", 1L, DATE), copy);
        assertEquals("Ноутбуки", original.name());
    }

    @Test
    void nameIsRequired() {
        assertThrows(IllegalStateException.class, () -> Category.builder().build());
    }
}
