package categorymanager.export;

import categorymanager.model.Category;
import categorymanager.model.CategoryNode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExporterTest {

    private CategoryNode node(long id, String name) {
        return new CategoryNode(Category.builder().id(id).name(name).build());
    }

    private List<CategoryNode> sampleTree() {
        CategoryNode electronics = node(1, "Електроніка");
        CategoryNode phones = node(2, "Телефони");
        phones.addChild(node(3, "Смартфони"));
        electronics.addChild(phones);
        return List.of(electronics, node(4, "Одяг"));
    }

    @Test
    void textExportUsesIndentForEachLevel() {
        String expected = """
                Електроніка (id 1)
                  Телефони (id 2)
                    Смартфони (id 3)
                Одяг (id 4)
                """;

        assertEquals(expected, new TextExporter().export(sampleTree()));
    }

    @Test
    void jsonExportKeepsNesting() {
        String expected = "[{\"id\":1,\"name\":\"Електроніка\",\"children\":["
                + "{\"id\":2,\"name\":\"Телефони\",\"children\":["
                + "{\"id\":3,\"name\":\"Смартфони\",\"children\":[]}]}]},"
                + "{\"id\":4,\"name\":\"Одяг\",\"children\":[]}]";

        assertEquals(expected, new JsonExporter().export(sampleTree()));
    }

    @Test
    void jsonEscapesQuotesAndBackslash() {
        String json = new JsonExporter().export(List.of(node(1, "Книги \"Класика\" \\ архів")));

        assertEquals("[{\"id\":1,\"name\":\"Книги \\\"Класика\\\" \\\\ архів\",\"children\":[]}]", json);
    }

    @Test
    void emptyTreeExport() {
        assertEquals("", new TextExporter().export(List.of()));
        assertEquals("[]", new JsonExporter().export(List.of()));
    }

    @Test
    void exportersHaveDifferentExtensions() {
        assertEquals("txt", new TextExporter().fileExtension());
        assertEquals("json", new JsonExporter().fileExtension());
    }
}
