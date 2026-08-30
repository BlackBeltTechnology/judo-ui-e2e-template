package hu.blackbelt.judo.ui.generator.playwright;

/*-
 * #%L
 * JUDO UI React Frontend Generator
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;
import hu.blackbelt.judo.meta.ui.*;
import lombok.extern.java.Log;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.xmi.XMIResource;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

import static hu.blackbelt.judo.generator.commons.StringHelper.firstToLowerCase;
import static java.util.Arrays.stream;

@Log
@TemplateHelper
public class VisualElementHelper {
    public static final String NAME_SPLITTER = "::";

    /**
     * Represents a node in the VisualElement hierarchy, preserving the tree structure.
     * The 'element' in this node is guaranteed to be non-null.
     */
    public static class VisualElementNode {
        private final VisualElement element;
        private final List<VisualElementNode> children = new ArrayList<>();
        private String category;
        private boolean tabElement;

        public VisualElementNode(VisualElement element) {
            this(element, null);
        }

        public VisualElementNode(VisualElement element, String category) {
            if (element == null) {
                throw new IllegalArgumentException("VisualElement cannot be null.");
            }
            this.element = element;
            this.category = category;
        }

        public void addChild(VisualElementNode child) {
            this.children.add(child);
        }

        public void addChildren(List<VisualElementNode> childNodes) {
            this.children.addAll(childNodes);
        }

        public VisualElement getElement() {
            return element;
        }

        public List<VisualElementNode> getChildren() {
            return children;
        }

        public String getCategory() {
            return category;
        }

        public void setCategory(String category) {
            this.category = category;
        }

        public boolean isTabElement() {
            return tabElement;
        }

        public void setTabElement(boolean tabElement) {
            this.tabElement = tabElement;
        }

        @Override
        public String toString() {
            return element.getName() + " (" + children.size() + " children)";
        }
    }

    public static String containerName(VisualElement element) {
        String[] splitted = element.getName().split(NAME_SPLITTER);
        return stream(splitted)
                .map(StringUtils::capitalize)
                .collect(Collectors.joining());
    }

    public static String visualElementName(VisualElement element, boolean expandedName) {
        String[] parts = element.getName().split(NAME_SPLITTER);

        if (parts.length == 0) return "";

        String result;
        if (expandedName && parts.length > 1) {
            result = stream(parts)
                    .map(StringUtils::capitalize)
                    .collect(Collectors.joining());
        } else {
            result = StringUtils.capitalize(parts[parts.length - 1]);
        }
        return firstToLowerCase(result);
    }

    private static List<VisualElementNode> collectChildNodes(VisualElement element) {
        List<VisualElementNode> children = new ArrayList<>();

        if (element instanceof Container container) {
            for (VisualElement child : container.getChildren()) {
                children.addAll(buildVisualElementTree(child, null));
            }
            for (ButtonGroup abg : container.getActionButtonGroups()) {
                for (Button button : abg.getButtons()) {
                    children.addAll(buildVisualElementTree(button, "actions"));
                }
            }
        }

        if (element instanceof TabController tabController) {
            for (Tab tab : tabController.getTabs()) {
                VisualElement tabElement = tab.getElement();
                if (tabElement != null) {
                    List<VisualElementNode> nodes = buildVisualElementTree(tabElement, null);
                    for (VisualElementNode node : nodes) {
                        node.setTabElement(true);
                    }
                    children.addAll(nodes);
                }
            }
        }

        if (element instanceof ButtonGroup bg) {
            for (Button button : bg.getButtons()) {
                children.addAll(buildVisualElementTree(button, null));
            }
        }

        if (element instanceof Table table) {
            handleChildTraversal(table.getColumns(), children, "columns");
            handleChildTraversal(table.getFilters(), children, "filters");
            if (table.getTableActionButtonGroup() != null) {
                for (Button button : table.getTableActionButtonGroup().getButtons()) {
                    children.addAll(buildVisualElementTree(button, "toolbarActions"));
                }
            }
            if (table.getRowActionButtonGroup() != null) {
                for (Button button : table.getRowActionButtonGroup().getButtons()) {
                    children.addAll(buildVisualElementTree(button, "rowActions"));
                }
            }
        }

        return children;
    }

    private static void handleChildTraversal(Collection<? extends VisualElement> elements, List<VisualElementNode> collector, String category) {
        if (elements != null) {
            for (VisualElement ve : elements) {
                collector.addAll(buildVisualElementTree(ve, category));
            }
        }
    }

    private static List<VisualElementNode> buildVisualElementTree(VisualElement element, String category) {
        if (element == null) {
            return Collections.emptyList();
        }

        VisualElementNode currentNode = new VisualElementNode(element, category);
        currentNode.addChildren(collectChildNodes(element));

        return Collections.singletonList(currentNode);
    }

    public static String getTsObjectExport(PageContainer element) {
        VisualElementNode rootNode = new VisualElementNode(element);
        rootNode.addChildren(collectChildNodes(element));

        return toTsObjectExport(rootNode);
    }

    private static String toTsObjectExport(VisualElementNode rootNode) {
        String rootName = containerName(rootNode.getElement());
        String rootId = getXMIID(rootNode.getElement());
        String rootLabel = rootNode.getElement().getLabel() != null ? rootNode.getElement().getLabel().replace("\"", "\\\"") : "";


        StringBuilder sb = new StringBuilder();
        sb.append("export const ").append(rootName).append(" = {\n");
        sb.append("  _id: \"").append(rootId).append("\",\n");
        sb.append("  _label: \"").append(rootLabel).append("\",\n");

        String content = generateTsChildren(rootNode, "  ");
        // Remove the last trailing comma from the last child before appending
        if (content.endsWith(",\n")) {
            content = content.substring(0, content.length() - 2) + "\n";
        }
        sb.append(content);
        sb.append("};");

        return sb.toString();
    }

    public static String getTsNavigationExport(Application application) {
        StringBuilder sb = new StringBuilder("export const NavigationItems = {\n");
        if (application.getNavigationController() != null) {
            sb.append(generateTsNavigationItems(application.getNavigationController().getItems(), "  "));
        }
        if (sb.toString().endsWith(",\n")) {
            sb.setLength(sb.length() - 2);
            sb.append("\n");
        }
        return sb.append("};\n").toString();
    }

    private static String generateTsNavigationItems(List<NavigationItem> items, String indent) {
        StringBuilder sb = new StringBuilder();
        Set<String> names = new HashSet<>();
        Set<String> duplicates = items.stream()
                .map(item -> navigationItemName(item, false))
                .filter(name -> !names.add(name))
                .collect(Collectors.toSet());

        for (NavigationItem item : items) {
            String name = navigationItemName(item, duplicates.contains(navigationItemName(item, false)));
            sb.append(indent).append(tsKey(name)).append(": {\n");
            sb.append(indent).append("  id: \"").append(tsString(getXMIID(item))).append("\",\n");
            sb.append(indent).append("  label: \"").append(tsString(item.getLabel())).append("\"");
            if (!item.getItems().isEmpty()) {
                sb.append(",\n").append(indent).append("  items: {\n");
                String children = generateTsNavigationItems(item.getItems(), indent + "    ");
                if (children.endsWith(",\n")) {
                    children = children.substring(0, children.length() - 2) + "\n";
                }
                sb.append(children).append(indent).append("  }\n");
            } else {
                sb.append("\n");
            }
            sb.append(indent).append("},\n");
        }
        return sb.toString();
    }

    private static String navigationItemName(NavigationItem item, boolean expanded) {
        List<String> parts = new ArrayList<>(Arrays.asList(item.getName().split(NAME_SPLITTER)));
        if (!parts.isEmpty() && "NavigationItem".equals(parts.get(parts.size() - 1))) {
            parts.remove(parts.size() - 1);
        }
        if (!expanded && !parts.isEmpty()) {
            parts = parts.subList(parts.size() - 1, parts.size());
        } else if (expanded && parts.size() > 1) {
            parts = parts.subList(1, parts.size());
        }
        return firstToLowerCase(parts.stream().map(StringUtils::capitalize).collect(Collectors.joining()));
    }

    private static String tsString(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /**
     * Object keys are derived from model element names, which are not constrained to
     * TypeScript identifiers: menu operation items carry names such as
     * {@code menuItemOperation/createRandomGardener}. Emitting those bare produces a
     * file that does not parse, so anything not a plain identifier is quoted.
     */
    private static String tsKey(String name) {
        return name != null && name.matches("[A-Za-z_$][A-Za-z0-9_$]*")
                ? name
                : "\"" + tsString(name) + "\"";
    }

    private static String generateTsChildren(VisualElementNode node, String indent) {
        StringBuilder sb = new StringBuilder();

        // Partition children into untagged and categorized
        List<VisualElementNode> untagged = new ArrayList<>();
        Map<String, List<VisualElementNode>> categorized = new LinkedHashMap<>();

        for (VisualElementNode child : node.getChildren()) {
            if (child.getCategory() == null) {
                untagged.add(child);
            } else {
                categorized.computeIfAbsent(child.getCategory(), k -> new ArrayList<>()).add(child);
            }
        }

        // Render untagged children (same as original behavior)
        Set<String> untaggedDuplicates = duplicatedNamesInList(untagged);
        for (VisualElementNode child : untagged) {
            sb.append(renderChildNode(child, untaggedDuplicates, indent));
        }

        // Render categorized groups as wrapper sub-objects
        for (Map.Entry<String, List<VisualElementNode>> entry : categorized.entrySet()) {
            List<VisualElementNode> group = entry.getValue();
            if (group.isEmpty()) {
                continue;
            }

            String categoryName = entry.getKey();
            sb.append(indent).append(categoryName).append(": {\n");

            Set<String> groupDuplicates = duplicatedNamesInList(group);
            StringBuilder groupContent = new StringBuilder();
            for (VisualElementNode child : group) {
                groupContent.append(renderChildNode(child, groupDuplicates, indent + "  "));
            }
            String groupStr = groupContent.toString();
            if (groupStr.endsWith(",\n")) {
                groupStr = groupStr.substring(0, groupStr.length() - 2) + "\n";
            }
            sb.append(groupStr);
            sb.append(indent).append("},\n");
        }

        return sb.toString();
    }

    private static String renderChildNode(VisualElementNode child, Set<String> duplicateNames, String indent) {
        StringBuilder sb = new StringBuilder();
        VisualElement ve = child.getElement();

        String name = visualElementName(ve, false);
        if (duplicateNames.contains(name)) {
            name = visualElementName(ve, true);
        }

        String id = getXMIID(ve);
        String label = ve.getLabel() != null ? ve.getLabel().replace("\"", "\\\"") : "";
        boolean isLeaf = child.getChildren().isEmpty();

        sb.append(indent).append(tsKey(name)).append(": {\n");

        if (isLeaf) {
            sb.append(indent).append("  id: \"").append(id).append("\",\n");
            if (ve instanceof Button button && button.getActionDefinition() != null) {
                sb.append(indent).append("  label: \"").append(label).append("\",\n");
                sb.append(indent).append("  actionType: \"")
                        .append(button.getActionDefinition().eClass().getName()).append("\"\n");
            } else if (ve instanceof BinaryTypeInput) {
                sb.append(indent).append("  label: \"").append(label).append("\",\n");
                sb.append(indent).append("  download: \"").append(id).append("-download\",\n");
                sb.append(indent).append("  upload: \"").append(id).append("-upload\",\n");
                sb.append(indent).append("  view: \"").append(id).append("-view\",\n");
                sb.append(indent).append("  remove: \"").append(id).append("-remove\"\n");
            } else if (ve instanceof Filter) {
                sb.append(indent).append("  label: \"").append(label).append("\",\n");
                sb.append(indent).append("  dialogTitle: \"").append(id).append("-dialog-title\",\n");
                sb.append(indent).append("  actionCancel: \"").append(id).append("-action-cancel\",\n");
                sb.append(indent).append("  actionClearAll: \"").append(id).append("-action-clear-all\",\n");
                sb.append(indent).append("  actionApply: \"").append(id).append("-action-apply\",\n");
                sb.append(indent).append("  close: \"").append(id).append("-close\"\n");
            } else {
                sb.append(indent).append("  label: \"").append(label).append("\"\n");
            }
        } else {
            sb.append(indent).append("  _id: \"").append(id).append("\",\n");
            sb.append(indent).append("  _label: \"").append(label).append("\",\n");
            if (child.isTabElement()) {
                sb.append(indent).append("  tab: \"").append(id).append("-tab\",\n");
            }
            String nestedContent = generateTsChildren(child, indent + "  ");
            // Remove trailing comma from the nested content before appending.
            if (nestedContent.endsWith(",\n")) {
                nestedContent = nestedContent.substring(0, nestedContent.length() - 2) + "\n";
            }
            sb.append(nestedContent);
        }
        sb.append(indent).append("},\n");

        return sb.toString();
    }

    private static Set<String> duplicatedNamesInList(List<VisualElementNode> nodes) {
        Set<String> names = new HashSet<>();
        return nodes.stream()
                .map(child -> visualElementName(child.getElement(), false))
                .filter(name -> !names.add(name))
                .collect(Collectors.toSet());
    }


    public static List<PageContainer> sortedPageContainers(Application application) {
        return application.getPageContainers().stream()
                .sorted(Comparator.comparing(VisualElement::getFQName))
                .collect(Collectors.toList());
    }

    public static String getXMIID(EObject element) {
        if (element == null || element.eResource() == null) {
            return "";
        }
        return ((XMIResource) element.eResource()).getID(element);
    }
}
