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
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static java.util.Arrays.stream;

@Log
@TemplateHelper
public class VisualElementHelper {
    public static final String NAME_SPLITTER = "::";

    /**
     * Represents a node in the VisualElement hierarchy, preserving the filtered tree structure.
     * The 'element' in this node is guaranteed to be non-null.
     */
    public static class VisualElementNode {
        private final VisualElement element;
        private final List<VisualElementNode> children = new ArrayList<>();

        public VisualElementNode(VisualElement element) {
            if (element == null) {
                throw new IllegalArgumentException("VisualElement cannot be null.");
            }
            this.element = element;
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

    public static String visualElementName(VisualElement element) {
        PageContainer pageContainer = element.getPageContainer();
        String fullName = element.getName();
        if (pageContainer != null) {
            String containerName = pageContainer.getName();
            if (containerName != null && !containerName.isEmpty() && fullName.startsWith(containerName)) {
                fullName = fullName.substring(containerName.length());
            }
        }
        String[] splitted = fullName.split(NAME_SPLITTER);
        // This is a placeholder for the actual firstToLowerCase logic
        String joined = stream(splitted)
                .map(StringUtils::capitalize)
                .collect(Collectors.joining());
        return joined.substring(0, 1).toLowerCase() + joined.substring(1);
    }

    private static List<VisualElementNode> buildFilteredVisualElementTree(VisualElement element, Predicate<VisualElement> condition) {
        if (element == null) {
            return Collections.emptyList();
        }

        if (!condition.test(element)) {
            return collectChildNodes(element, condition);
        }

        VisualElementNode currentNode = new VisualElementNode(element);
        currentNode.addChildren(collectChildNodes(element, condition));

        return Collections.singletonList(currentNode);
    }

    private static List<VisualElementNode> collectChildNodes(VisualElement element, Predicate<VisualElement> condition) {
        List<VisualElementNode> children = new ArrayList<>();

        if (element instanceof Container container) {
            for (VisualElement child : container.getChildren()) {
                children.addAll(buildFilteredVisualElementTree(child, condition));
            }
            if (container.getActionButtonGroup() != null) {
                children.addAll(buildFilteredVisualElementTree(container.getActionButtonGroup(), condition));
            }
        }

        if (element instanceof TabController tabController) {
            for (Tab tab : tabController.getTabs()) {
                children.addAll(buildFilteredVisualElementTree(tab.getElement(), condition));
            }
        }

        if (element instanceof ButtonGroup bg) {
            for (Button button : bg.getButtons()) {
                children.addAll(buildFilteredVisualElementTree(button, condition));
            }
        }

        if (element instanceof Table table) {
            handleChildTraversal(table.getColumns(), children, condition);
            handleChildTraversal(table.getFilters(), children, condition);
            if (table.getTableActionButtonGroup() != null) {
                children.addAll(buildFilteredVisualElementTree(table.getTableActionButtonGroup(), condition));
            }
            if (table.getRowActionButtonGroup() != null) {
                children.addAll(buildFilteredVisualElementTree(table.getRowActionButtonGroup(), condition));
            }
        }

        return children;
    }

    private static void handleChildTraversal(Collection<? extends VisualElement> elements, List<VisualElementNode> collector, Predicate<VisualElement> condition) {
        if (elements != null) {
            for (VisualElement ve : elements) {
                collector.addAll(buildFilteredVisualElementTree(ve, condition));
            }
        }
    }

    public static String getTsObjectExport(PageContainer element) {
        VisualElementNode rootNode = new VisualElementNode(element);

        Predicate<VisualElement> condition = (v) -> !(v instanceof Flex);
        rootNode.addChildren(collectChildNodes(element, condition));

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

    private static String generateTsChildren(VisualElementNode node, String indent) {
        StringBuilder sb = new StringBuilder();

        for (VisualElementNode child : node.getChildren()) {
            VisualElement ve = child.getElement();
            String name = visualElementName(ve);
            String id = getXMIID(ve);
            String label = ve.getLabel() != null ? ve.getLabel().replace("\"", "\\\"") : "";
            boolean isLeaf = child.getChildren().isEmpty();

            sb.append(indent).append(name).append(": {\n");

            if (isLeaf) {
                sb.append(indent).append("  id: \"").append(id).append("\",\n");
                sb.append(indent).append("  label: \"").append(label).append("\"\n");
            } else {

                sb.append(indent).append("  _id: \"").append(id).append("\",\n");
                sb.append(indent).append("  _label: \"").append(label).append("\",\n");
                String nestedContent = generateTsChildren(child, indent + "  ");
                // Remove trailing comma from the nested content before appending.
                if (nestedContent.endsWith(",\n")) {
                    nestedContent = nestedContent.substring(0, nestedContent.length() - 2) + "\n";
                }
                sb.append(nestedContent);
            }
            sb.append(indent).append("},\n");
        }
        return sb.toString();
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