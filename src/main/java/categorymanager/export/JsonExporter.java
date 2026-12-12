package categorymanager.export;

import categorymanager.model.CategoryNode;

import java.util.List;

public class JsonExporter implements TreeExporter {

    @Override
    public String export(List<CategoryNode> roots) {
        return toJsonArray(roots);
    }

    @Override
    public String fileExtension() {
        return "json";
    }

    private String toJsonArray(List<CategoryNode> nodes) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < nodes.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(toJsonObject(nodes.get(i)));
        }
        return sb.append("]").toString();
    }

    private String toJsonObject(CategoryNode node) {
        return "{\"id\":" + node.getCategory().id()
                + ",\"name\":\"" + escape(node.getCategory().name()) + "\""
                + ",\"children\":" + toJsonArray(node.getChildren()) + "}";
    }

    private String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
