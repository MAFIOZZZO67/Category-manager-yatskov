package categorymanager.repository;

import categorymanager.model.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository {

    Category save(Category category);

    Optional<Category> findById(long id);

    List<Category> findAll();

    void rename(long id, String newName);

    void delete(long id);

    /** Якщо таблиця порожня, наступна категорія знову отримає id 1. */
    void resetIdCounterIfEmpty();
}
