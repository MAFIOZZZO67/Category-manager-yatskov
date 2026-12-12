package categorymanager.service;

import categorymanager.model.Category;
import categorymanager.model.CategoryNode;
import categorymanager.repository.CategoryRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CategoryService {

    public static final int MAX_NAME_LENGTH = 50;
    public static final int MAX_DEPTH = 5;
    private static final String PATH_SEPARATOR = " > ";

    private final CategoryRepository repository;

    public CategoryService(CategoryRepository repository) {
        this.repository = repository;
    }

    public Category addRoot(String name) {
        String cleanName = validateName(name);
        checkDuplicate(null, cleanName);
        return repository.save(Category.builder().name(cleanName).build());
    }

    public Category addSubcategory(long parentId, String name) {
        String cleanName = validateName(name);
        Category parent = findOrThrow(parentId);
        if (depthOf(parent) >= MAX_DEPTH) {
            throw new CategoryException("Не можна створити більше ніж " + MAX_DEPTH + " рівнів");
        }
        checkDuplicate(parentId, cleanName);
        return repository.save(Category.builder().name(cleanName).parentId(parentId).build());
    }

    public void rename(long id, String newName) {
        String cleanName = validateName(newName);
        Category category = findOrThrow(id);
        checkDuplicate(category.parentId(), cleanName);
        repository.rename(id, cleanName);
    }

    public int delete(long id) {
        return delete(List.of(id));
    }

    /**
     * Видаляє кілька категорій з усіма підкатегоріями і повертає, скільки категорій видалено.
     * Якщо хоч одного id немає, не видаляється нічого.
     */
    public int delete(List<Long> ids) {
        if (ids.isEmpty()) {
            throw new CategoryException("Не вказано жодної категорії");
        }
        for (long id : ids) {
            findOrThrow(id);
        }
        // рахуємо через множину, щоб дитина, вказана разом з батьком, не врахувалась двічі
        Set<Long> toDelete = new HashSet<>();
        List<CategoryNode> tree = buildTree();
        for (long id : ids) {
            collectIds(findNode(tree, id), toDelete);
        }
        for (long id : ids) {
            // якщо категорія вже зникла разом з батьком (ON DELETE CASCADE),
            // DELETE просто нічого не зробить
            repository.delete(id);
        }
        repository.resetIdCounterIfEmpty();
        return toDelete.size();
    }

    /** Будує дерево з одного запиту findAll(). Корені й діти відсортовані за назвою. */
    public List<CategoryNode> buildTree() {
        Map<Long, CategoryNode> nodes = new HashMap<>();
        for (Category category : repository.findAll()) {
            nodes.put(category.id(), new CategoryNode(category));
        }
        List<CategoryNode> roots = new ArrayList<>();
        for (CategoryNode node : nodes.values()) {
            Long parentId = node.getCategory().parentId();
            if (parentId == null) {
                roots.add(node);
            } else if (nodes.containsKey(parentId)) {
                nodes.get(parentId).addChild(node);
            }
        }
        sortByName(roots);
        return roots;
    }

    /** Повертає повні шляхи категорій, у назві яких є text (без урахування регістру). */
    public List<String> search(String text) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return result;
        }
        String query = text.trim().toLowerCase();
        for (CategoryNode root : buildTree()) {
            collectMatches(root, "", query, result);
        }
        return result;
    }

    private void collectMatches(CategoryNode node, String parentPath, String query, List<String> result) {
        String name = node.getCategory().name();
        String path = parentPath.isEmpty() ? name : parentPath + PATH_SEPARATOR + name;
        if (name.toLowerCase().contains(query)) {
            result.add(path);
        }
        for (CategoryNode child : node.getChildren()) {
            collectMatches(child, path, query, result);
        }
    }

    private String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new CategoryException("Назва не може бути порожньою");
        }
        String cleanName = name.trim();
        if (cleanName.length() > MAX_NAME_LENGTH) {
            throw new CategoryException("Назва довша за " + MAX_NAME_LENGTH + " символів");
        }
        return cleanName;
    }

    private void checkDuplicate(Long parentId, String name) {
        for (Category category : repository.findAll()) {
            boolean sameParent = parentId == null ? category.isRoot() : parentId.equals(category.parentId());
            if (sameParent && category.name().equalsIgnoreCase(name)) {
                throw new CategoryException("Категорія «" + name + "» тут вже є");
            }
        }
    }

    private Category findOrThrow(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new CategoryException("Категорію з id " + id + " не знайдено"));
    }

    /** Рівень категорії: коренева = 1. */
    private int depthOf(Category category) {
        int depth = 1;
        Category current = category;
        while (!current.isRoot()) {
            current = findOrThrow(current.parentId());
            depth++;
        }
        return depth;
    }

    private CategoryNode findNode(List<CategoryNode> nodes, long id) {
        for (CategoryNode node : nodes) {
            if (node.getCategory().id() == id) {
                return node;
            }
            CategoryNode found = findNode(node.getChildren(), id);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private void collectIds(CategoryNode node, Set<Long> ids) {
        ids.add(node.getCategory().id());
        for (CategoryNode child : node.getChildren()) {
            collectIds(child, ids);
        }
    }

    private void sortByName(List<CategoryNode> nodes) {
        nodes.sort((a, b) -> a.getCategory().name().compareToIgnoreCase(b.getCategory().name()));
        for (CategoryNode node : nodes) {
            sortByName(node.getChildren());
        }
    }
}
