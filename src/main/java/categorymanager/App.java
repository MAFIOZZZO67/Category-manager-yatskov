package categorymanager;

import categorymanager.export.JsonExporter;
import categorymanager.export.TextExporter;
import categorymanager.export.TreeExporter;
import categorymanager.model.Category;
import categorymanager.repository.DatabaseException;
import categorymanager.repository.JdbcCategoryRepository;
import categorymanager.service.CategoryException;
import categorymanager.service.CategoryService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class App {

    private static final String DB_URL = "jdbc:h2:./data/categories";
    private static final String EXPORT_FILE_NAME = "categories.";

    private final CategoryService service;
    private final Map<String, TreeExporter> exporters;
    private final Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);

    public App(CategoryService service, Map<String, TreeExporter> exporters) {
        this.service = service;
        this.exporters = exporters;
    }

    public static void main(String[] args) {
        CategoryService service = new CategoryService(new JdbcCategoryRepository(DB_URL));
        Map<String, TreeExporter> exporters = Map.of(
                "txt", new TextExporter(),
                "json", new JsonExporter());
        new App(service, exporters).run();
    }

    public void run() {
        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            try {
                running = handle(choice);
            } catch (CategoryException | DatabaseException e) {
                System.out.println("Помилка: " + e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("Помилка: id має бути числом");
            }
        }
    }

    private boolean handle(String choice) {
        switch (choice) {
            case "1" -> addRoot();
            case "2" -> addSubcategory();
            case "3" -> rename();
            case "4" -> delete();
            case "5" -> showTree();
            case "6" -> search();
            case "7" -> export();
            case "0" -> {
                return false;
            }
            default -> System.out.println("Невідомий пункт меню");
        }
        return true;
    }

    private void printMenu() {
        System.out.println();
        System.out.println("1 - додати категорію");
        System.out.println("2 - додати підкатегорію");
        System.out.println("3 - перейменувати");
        System.out.println("4 - видалити");
        System.out.println("5 - показати дерево");
        System.out.println("6 - пошук");
        System.out.println("7 - експорт у файл");
        System.out.println("0 - вихід");
        System.out.print("> ");
    }

    private void addRoot() {
        Category category = service.addRoot(ask("Назва: "));
        System.out.println("Додано: " + category.name() + " (id " + category.id() + ")");
    }

    private void addSubcategory() {
        long parentId = askId("id батьківської категорії: ");
        Category category = service.addSubcategory(parentId, ask("Назва: "));
        System.out.println("Додано: " + category.name() + " (id " + category.id() + ")");
    }

    private void rename() {
        long id = askId("id категорії: ");
        service.rename(id, ask("Нова назва: "));
        System.out.println("Перейменовано");
    }

    private void delete() {
        String input = ask("id категорій через кому або пробіл: ").trim();
        if (input.isEmpty()) {
            System.out.println("Не вказано жодного id");
            return;
        }
        List<Long> ids = new ArrayList<>();
        for (String part : input.split("[,\\s]+")) {
            ids.add(Long.parseLong(part));
        }
        System.out.println("Видалено категорій: " + service.delete(ids));
    }

    private void showTree() {
        String tree = new TextExporter().export(service.buildTree());
        System.out.print(tree.isEmpty() ? "Категорій ще немає\n" : tree);
    }

    private void search() {
        List<String> found = service.search(ask("Що шукаємо: "));
        if (found.isEmpty()) {
            System.out.println("Нічого не знайдено");
        }
        found.forEach(System.out::println);
    }

    private void export() {
        String format = ask("Формат " + exporters.keySet() + ": ").toLowerCase();
        TreeExporter exporter = exporters.get(format);
        if (exporter == null) {
            System.out.println("Невідомий формат");
            return;
        }
        Path file = Path.of(EXPORT_FILE_NAME + exporter.fileExtension());
        try {
            Files.writeString(file, exporter.export(service.buildTree()), StandardCharsets.UTF_8);
            System.out.println("Збережено у " + file.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Не вдалося записати файл: " + e.getMessage());
        }
    }

    private String ask(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine();
    }

    private long askId(String prompt) {
        return Long.parseLong(ask(prompt).trim());
    }
}
