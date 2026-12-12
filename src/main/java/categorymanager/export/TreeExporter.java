package categorymanager.export;

import categorymanager.model.CategoryNode;

import java.util.List;

/** Формат експорту дерева (патерн Strategy). */
public interface TreeExporter {

    String export(List<CategoryNode> roots);

    String fileExtension();
}
