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
     * Hierarchical {@code data-testid} id builders. These mirror the React template's
     * {@code src/utilities/transfer-id.ts} helpers ({@code buildFieldTestId} /
     * {@code buildTableTestId}) so the generated catalogue's ids are byte-identical to the
     * DOM {@code data-testid} attributes. Field-level nodes are prefixed {@code field::},
     * tables {@code table::}, and role suffixes are joined with {@code ::}.
     */
    private static String fieldId(String xmiId) {
        return "field::" + xmiId;
    }

    private static String fieldId(String xmiId, String role) {
        return "field::" + xmiId + "::" + role;
    }

    private static String tableTestId(String xmiId) {
        return "table::" + xmiId;
    }

    /**
     * Represents a node in the VisualElement hierarchy, preserving the tree structure.
     * The 'element' in this node is guaranteed to be non-null.
     */
    public static class VisualElementNode {
        private final VisualElement element;
        private final List<VisualElementNode> children = new ArrayList<>();
        private String category;
        private boolean tabElement;
        /** The XMI ID of the outer Tab model element (set on TabController-derived branch nodes); used for the -tab DOM testid suffix. Null for non-tab nodes. */
        private String tabXmiId;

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

        public String getTabXmiId() {
            return tabXmiId;
        }

        public void setTabXmiId(String tabXmiId) {
            this.tabXmiId = tabXmiId;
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
                    String tabId = getXMIID(tab);
                    for (VisualElementNode node : nodes) {
                        node.setTabElement(true);
                        // F4 fix: the -tab DOM suffix is interpolated from the outer Tab element's XMI ID
                        // (matching ModeledTabs.tsx.hbs's c.id, sourced from getXMIID(tab) in tabcontroller.hbs:25),
                        // NOT from the inner VisualElement's XMI ID which the rest of the node uses for _id.
                        node.setTabXmiId(tabId);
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
        // Root node is a PageContainer -> field:: prefix (never a Table).
        sb.append("  _id: \"").append(fieldId(rootId)).append("\",\n");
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
        String parentId = getXMIID(node.getElement());
        Set<String> untaggedDuplicates = duplicatedNamesInList(untagged);
        for (VisualElementNode child : untagged) {
            sb.append(renderChildNode(child, untaggedDuplicates, indent, parentId));
        }

        // JNG-6391: synthetic editActions sub-object on every Table branch node.
        // The React template renders inline-edit Edit/Save/Cancel buttons with
        //   data-testid = `table::<tableXmiId>::row::<resolveTransferId(row)>::button::{edit|save|cancel}`
        // (table-row-actions.tsx.hbs uses `${buildRowTestId(id, row)}::button::${a.testId}`,
        //  and Eager/LazyTable set the built-in actions' testId to edit/save/cancel).
        // The row id is only known at runtime, so the catalogue exposes composable
        // idPrefix + idSuffix parts; spec authors build the full id as
        //   editActions.edit.idPrefix + resolveTransferId(row) + editActions.edit.idSuffix.
        if (node.getElement() instanceof Table) {
            String rowPrefix = tableTestId(getXMIID(node.getElement())) + "::row::";
            sb.append(indent).append("editActions: {\n");
            sb.append(indent).append("  edit:   { idPrefix: \"").append(rowPrefix).append("\", idSuffix: \"::button::edit\",   label: \"Edit\" },\n");
            sb.append(indent).append("  save:   { idPrefix: \"").append(rowPrefix).append("\", idSuffix: \"::button::save\",   label: \"Save\" },\n");
            sb.append(indent).append("  cancel: { idPrefix: \"").append(rowPrefix).append("\", idSuffix: \"::button::cancel\", label: \"Undo / Cancel\" }\n");
            sb.append(indent).append("},\n");
            // NOTE: the legacy selectActions (-select-row-/-select-all) and fieldActions
            // (-inline-create/-open-selector/-clear-all) synthetic blocks were removed here:
            // the React DOM no longer renders those testids (row selection uses MUI's built-in
            // checkboxSelection; inline relation-field actions now live on the relation-field
            // widget node as field::<id>::button::{create,selector,clear-all}). Confirmed absent
            // from both the DOM and the runtime spec (dataid-template-runtime.pdf §3).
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
                groupContent.append(renderChildNode(child, groupDuplicates, indent + "  ", parentId));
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

    private static String renderChildNode(VisualElementNode child, Set<String> duplicateNames, String indent, String parentId) {
        StringBuilder sb = new StringBuilder();
        VisualElement ve = child.getElement();

        String name = visualElementName(ve, false);
        if (duplicateNames.contains(name)) {
            name = visualElementName(ve, true);
        }

        String id = getXMIID(ve);
        String label = ve.getLabel() != null ? ve.getLabel().replace("\"", "\\\"") : "";
        // F11: Tables are always emitted as branch nodes so the synthetic `editActions`
        // sub-object (added in generateTsChildren) has a valid `_id`/`_label` parent shape
        // to live under, even when the Table has no real columns/filters/actions children.
        boolean isLeaf = child.getChildren().isEmpty() && !(ve instanceof Table);

        sb.append(indent).append(name).append(": {\n");

        if (isLeaf) {
            // Leaf nodes are field-level -> field:: prefix (Tables are never leaves).
            sb.append(indent).append("  id: \"").append(fieldId(id)).append("\",\n");
            if (ve instanceof BinaryTypeInput) {
                sb.append(indent).append("  label: \"").append(label).append("\",\n");
                sb.append(indent).append("  download: \"").append(fieldId(id, "button::download")).append("\",\n");
                sb.append(indent).append("  upload: \"").append(fieldId(id, "button::upload")).append("\",\n");
                sb.append(indent).append("  view: \"").append(fieldId(id, "button::view")).append("\",\n");
                sb.append(indent).append("  remove: \"").append(fieldId(id, "button::remove")).append("\"\n");
            } else if (ve instanceof Filter) {
                // NOTE: the filter dialog testids (dialogTitle/actionApply/...) are rendered
                // in the DOM off the filter *toolbar-button* id, not this Filter *definition*
                // id, and the per-row operator/value controls use runtime-composed ids. The
                // catalogue keeps them on this node (reformatted to the hierarchical scheme)
                // for helper compatibility; re-basing onto the filter-action button is a
                // separate follow-up. See dataid-template-runtime.pdf (filters are out of the
                // §3 unified scheme).
                sb.append(indent).append("  label: \"").append(label).append("\",\n");
                sb.append(indent).append("  dialogTitle: \"").append(fieldId(id, "dialog-title")).append("\",\n");
                sb.append(indent).append("  actionCancel: \"").append(fieldId(id, "button::cancel")).append("\",\n");
                sb.append(indent).append("  actionClearAll: \"").append(fieldId(id, "button::clear-all")).append("\",\n");
                sb.append(indent).append("  actionApply: \"").append(fieldId(id, "button::apply")).append("\",\n");
                sb.append(indent).append("  close: \"").append(fieldId(id, "button::close")).append("\",\n");
                sb.append(indent).append("  addNewFilter: \"").append(fieldId(id, "button::add-new-filter")).append("\"\n");
            } else {
                sb.append(indent).append("  label: \"").append(label).append("\"\n");
            }
        } else {
            // Branch nodes: tables get table:: prefix, everything else field::.
            String branchId = (ve instanceof Table) ? tableTestId(id) : fieldId(id);
            sb.append(indent).append("  _id: \"").append(branchId).append("\",\n");
            sb.append(indent).append("  _label: \"").append(label).append("\",\n");
            if (child.isTabElement()) {
                // Tab DOM testid is `field::<tabControllerXmiId>::tab::<tabXmiId>` — the base is
                // the parent TabController's id (ModeledTabs `id` prop = getXMIID(tabController)),
                // and the role suffix carries the outer Tab element's XMI ID.
                sb.append(indent).append("  tab: \"").append(fieldId(parentId, "tab::" + child.getTabXmiId())).append("\",\n");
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

    /**
     * Returns the {@code export const PlatformTestIds = { ... };} TypeScript block exposing
     * platform-fixed (model-independent) {@code data-testid} string literals emitted by
     * {@code judo-ui-react-template} on app-global singleton components.
     *
     * <p>The block is appended to every generated {@code VisualElementIds.ts}. It is a pure
     * constant — same content for every actor — and takes no model parameter.
     *
     * <p>The source-of-truth mapping (leaf path ↔ DOM testid ↔ React template .hbs file) is
     * documented in the {@code platform-constant-testids} capability spec.
     */
    public static String getPlatformTestIdsExport() {
        return PLATFORM_TEST_IDS_EXPORT;
    }

    private static final String PLATFORM_TEST_IDS_EXPORT = """
            export const PlatformTestIds = {
              confirmDialog: {
                deleteAction: {
                  confirm:     { id: "delete-action-action-confirm" },
                  cancel:      { id: "delete-action-action-cancel" },
                  dialogTitle: { id: "delete-action-dialog-title" },
                },
                rowDeleteAction: {
                  confirm:     { id: "row-delete-action-action-confirm" },
                  cancel:      { id: "row-delete-action-action-cancel" },
                  dialogTitle: { id: "row-delete-action-dialog-title" },
                },
                scrollDialogDescription: { id: "scroll-dialog-description" },
              },
              bulkOpDialog: {
                execute:  { id: "use-crud-dialog-execute" },
                close:    { id: "use-crud-dialog-close" },
                closeTop: { id: "use-crud-dialog-close-top" },
              },
              operationFaultDialog: {
                title:   { id: "fault-dialog-title" },
                content: { id: "fault-dialog-content" },
                close:   { id: "close-fault-dialog" },
              },
              applicationSelectorDialog: {
                close:  { id: "application-changer-close" },
                submit: { id: "application-changer-submit" },
              },
              applicationChrome: {
                breadcrumb:      { id: "application-breadcrumb" },
                pageHeaderTitle: { id: "application-page-header-title" },
                profile:         { id: "profile" },
                submenu:         { id: "submenu" },
              },
              splitButtonMenu: { id: "split-button-menu" },
              filterDialog: {
                operators: {
                  equal:          { id: "filter-operator-equal" },
                  notEqual:       { id: "filter-operator-not-equal" },
                  lessThan:       { id: "filter-operator-less-than" },
                  lessOrEqual:    { id: "filter-operator-less-or-equal" },
                  greaterThan:    { id: "filter-operator-greater-than" },
                  greaterOrEqual: { id: "filter-operator-greater-or-equal" },
                  like:           { id: "filter-operator-like" },
                  isEmpty:        { id: "filter-operator-is-empty" },
                  isNotEmpty:     { id: "filter-operator-is-not-empty" },
                  equals:         { id: "filter-operator-equals" },
                  notEquals:      { id: "filter-operator-not-equals" },
                },
              },
              inlineBinaryPreviewDialog: {
                closeTop: { id: "close-inline-binary-dialog-top-button" },
                close:    { id: "close-inline-binary-dialog-button" },
              },
            };
            """;

    /**
     * Returns the {@code export const Sidebar = { navItems: { ... } };} TypeScript block exposing
     * every page-navigation item ({@code NavigationItem.getTarget() != null}) in the application's
     * NavigationController. Recursive over nested group items.
     *
     * <p>Companion of the DOM-side change in {@code judo-ui-react-template/openspec/changes/testid-sidebar-and-actor-menu/}
     * which emits {@code data-testid={item.id}} on every {@code <ListItemButton>} in
     * {@code NavItem.tsx.hbs:97,139}. The {@code item.id} prop is sourced from
     * {@code menu-items-recurse.fragment.hbs:2} as {@code createId item} (cleaned XMI ID).
     */
    public static String getSidebarNavItemsExport(Application application) {
        return buildNavExport(application, "Sidebar", "navItems",
                item -> item.getTarget() != null,
                item -> item.getTarget().getName());
    }

    /**
     * Returns the {@code export const ActorMenu = { operations: { ... } };} TypeScript block exposing
     * every operation-invoking navigation item ({@code NavigationItem.getActionDefinition() != null})
     * in the application's NavigationController. Recursive over nested group items.
     *
     * <p>Companion of the same DOM-side change as {@link #getSidebarNavItemsExport(Application)};
     * both nav-page and operation items render via the same {@code <ListItemButton>}, distinguished
     * only by which model property is set.
     */
    public static String getActorMenuOperationsExport(Application application) {
        return buildNavExport(application, "ActorMenu", "operations",
                item -> item.getActionDefinition() != null,
                item -> item.getActionDefinition().getName());
    }

    private static String buildNavExport(Application application, String topLevelName, String subKey,
                                         java.util.function.Predicate<NavigationItem> filter,
                                         java.util.function.Function<NavigationItem, String> keySource) {
        StringBuilder sb = new StringBuilder();
        sb.append("export const ").append(topLevelName).append(" = {\n");
        sb.append("  ").append(subKey).append(": {\n");
        if (application != null && application.getNavigationController() != null) {
            List<NavigationItem> flat = new ArrayList<>();
            flattenNavItems(application.getNavigationController().getItems(), flat);
            // Per-item naming: derive a stable JS-identifier-safe key from `keySource(item)`,
            // disambiguating collisions with numeric suffixes (mirrors the duplicatedNamesInList
            // pattern used elsewhere in this class).
            Set<String> usedKeys = new HashSet<>();
            for (NavigationItem item : flat) {
                if (filter.test(item)) {
                    String baseKey = navItemKey(keySource.apply(item));
                    String key = baseKey;
                    int suffix = 2;
                    while (!usedKeys.add(key)) {
                        key = baseKey + suffix++;
                    }
                    // Nav items render `data-testid={buildFieldTestId(item.id)}` on their
                    // <ListItemButton> (NavItem.tsx.hbs), where item.id = createId(item) =
                    // getXMIID with '@' stripped. Match that exactly: field::<createId>.
                    String id = fieldId(getXMIID(item).replaceAll("@", ""));
                    String label = item.getLabel() != null ? item.getLabel().replace("\"", "\\\"") : "";
                    sb.append("    ").append(key).append(": { id: \"").append(id).append("\", label: \"").append(label).append("\" },\n");
                }
            }
        }
        sb.append("  },\n");
        sb.append("};\n");
        return sb.toString();
    }

    private static void flattenNavItems(List<NavigationItem> items, List<NavigationItem> out) {
        if (items == null) return;
        for (NavigationItem item : items) {
            out.add(item);
            flattenNavItems(item.getItems(), out);
        }
    }

    /**
     * Convert a possibly-FQ name like {@code "God::Galaxies::AccessTablePage"} into a camelCase
     * JS-identifier-safe key like {@code "accessTablePage"}. Falls back to {@code "navItem"}
     * when the source string is null/empty (callers add a numeric suffix for collisions).
     */
    private static String navItemKey(String name) {
        if (name == null || name.isEmpty()) return "navItem";
        String[] parts = name.split(NAME_SPLITTER);
        return firstToLowerCase(StringUtils.capitalize(parts[parts.length - 1]));
    }

    public static String getXMIID(EObject element) {
        if (element == null || element.eResource() == null) {
            return "";
        }
        return ((XMIResource) element.eResource()).getID(element);
    }
}
