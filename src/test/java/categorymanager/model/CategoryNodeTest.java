package categorymanager.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CategoryNodeTest {

    private CategoryNode node(long id, String name) {
        return new CategoryNode(Category.builder().id(id).name(name).build());
    }

    @Test
    void newNodeHasNoChildren() {
        CategoryNode node = node(1, "Електроніка");

        assertTrue(node.getChildren().isEmpty());
        assertEquals("Електроніка", node.getCategory().name());
    }

    @Test
    void singleNodeCountsItself() {
        assertEquals(1, node(1, "Електроніка").countAll());
    }

    @Test
    void countAllIncludesAllLevels() {
        CategoryNode electronics = node(1, "Електроніка");
        CategoryNode phones = node(2, "Телефони");
        CategoryNode laptops = node(3, "Ноутбуки");
        phones.addChild(node(4, "Смартфони"));
        phones.addChild(node(5, "Кнопкові"));
        electronics.addChild(phones);
        electronics.addChild(laptops);

        assertEquals(5, electronics.countAll());
        assertEquals(3, phones.countAll());
        assertEquals(1, laptops.countAll());
    }

    @Test
    void addChildKeepsOrder() {
        CategoryNode parent = node(1, "Електроніка");
        CategoryNode first = node(2, "Телефони");
        CategoryNode second = node(3, "Ноутбуки");

        parent.addChild(first);
        parent.addChild(second);

        assertEquals(2, parent.getChildren().size());
        assertSame(first, parent.getChildren().get(0));
        assertSame(second, parent.getChildren().get(1));
    }
}
