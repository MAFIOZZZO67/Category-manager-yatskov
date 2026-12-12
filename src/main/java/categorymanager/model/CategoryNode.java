package categorymanager.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Вузол дерева категорій (патерн Composite).
 * Вузол може містити інші вузли, тому з однією категорією і з цілою гілкою
 * працюємо однаково.
 */
public class CategoryNode {

    private final Category category;
    private final List<CategoryNode> children = new ArrayList<>();

    public CategoryNode(Category category) {
        this.category = category;
    }

    public Category getCategory() {
        return category;
    }

    public List<CategoryNode> getChildren() {
        return children;
    }

    public void addChild(CategoryNode child) {
        children.add(child);
    }

    /** Кількість категорій у гілці разом з цією. */
    public int countAll() {
        int count = 1;
        for (CategoryNode child : children) {
            count += child.countAll();
        }
        return count;
    }
}
