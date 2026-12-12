package categorymanager.export;

import categorymanager.model.CategoryNode;

import java.util.List;

public class TextExporter implements TreeExporter {

    private static final String INDENT = "  ";

    @Override
    public String export(List<CategoryNode> roots) {
        StringBuilder sb = new StringBuilder();
        for (CategoryNode root : roots) {
            appendNode(sb, root, 0);
        }
        return sb.toString();
    }

    @Override
    public String fileExtension() {
        return "txt";
    }

    private void appendNode(StringBuilder sb, CategoryNode node, int level) {
        sb.append(INDENT.repeat(level))
                .append(node.getCategory().name())
                .append(" (id ").append(node.getCategory().id()).append(")")
                .append("\n");
        for (CategoryNode child : node.getChildren()) {
            appendNode(sb, child, level + 1);
        }
    }
}
