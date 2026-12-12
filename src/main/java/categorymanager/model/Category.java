package categorymanager.model;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Категорія. Створюється через Builder, бо id і parentId мають однаковий тип Long
 * і в звичайному конструкторі їх легко переплутати.
 */
public record Category(Long id, String name, Long parentId, LocalDateTime createdAt) {

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id)
                .name(name)
                .parentId(parentId)
                .createdAt(createdAt);
    }

    public boolean isRoot() {
        return parentId == null;
    }

    public static class Builder {
        private Long id;
        private String name;
        private Long parentId;
        private LocalDateTime createdAt;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder parentId(Long parentId) {
            this.parentId = parentId;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Category build() {
            if (name == null) {
                throw new IllegalStateException("name is required");
            }
            if (createdAt == null) {
                // до секунд: БД не зберігає наносекунди, і без цього збережена
                // категорія не дорівнювала б прочитаній назад
                createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
            }
            return new Category(id, name, parentId, createdAt);
        }
    }
}
