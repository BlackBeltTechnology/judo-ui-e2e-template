package hu.blackbelt.judo.ui.generator.playwright;

import hu.blackbelt.judo.meta.ui.*;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.xmi.XMIResource;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VisualElementHelperTest {

    /**
     * Creates a mock VisualElement (or subtype) with name, label, and XMI ID stubbed.
     */
    @SuppressWarnings("unchecked")
    static <T extends VisualElement> T mockElement(Class<T> type, String name, String label, String xmiId) {
        T element = mock(type);
        when(element.getName()).thenReturn(name);
        when(element.getLabel()).thenReturn(label);

        if (xmiId != null) {
            XMIResource resource = mock(XMIResource.class);
            when(resource.getID(element)).thenReturn(xmiId);
            when(((EObject) element).eResource()).thenReturn(resource);
        }

        return element;
    }

    /**
     * Creates a mock PageContainer with name, label, XMI ID, and children.
     */
    static PageContainer mockPageContainer(String name, String label, String xmiId, List<VisualElement> children) {
        PageContainer pc = mockElement(PageContainer.class, name, label, xmiId);
        when(pc.getChildren()).thenReturn(asEList(children));
        when(pc.getActionButtonGroups()).thenReturn(asEList(List.of()));
        return pc;
    }

    @SuppressWarnings("unchecked")
    static <T> org.eclipse.emf.common.util.EList<T> asEList(List<T> list) {
        org.eclipse.emf.common.util.BasicEList<T> eList = new org.eclipse.emf.common.util.BasicEList<>();
        eList.addAll(list);
        return eList;
    }

    @Nested
    class VisualElementNameTest {

        @Test
        void shortName_simpleName() {
            VisualElement ve = mockElement(VisualElement.class, "save", "Save", null);
            assertEquals("save", VisualElementHelper.visualElementName(ve, false));
        }

        @Test
        void shortName_withNamespaceSeparator() {
            VisualElement ve = mockElement(VisualElement.class, "entity::fieldName", "Field", null);
            assertEquals("fieldName", VisualElementHelper.visualElementName(ve, false));
        }

        @Test
        void shortName_multipleSeparators() {
            VisualElement ve = mockElement(VisualElement.class, "a::b::myField", "My Field", null);
            assertEquals("myField", VisualElementHelper.visualElementName(ve, false));
        }

        @Test
        void expandedName_twoSegments() {
            VisualElement ve = mockElement(VisualElement.class, "entity::name", "Name", null);
            assertEquals("entityName", VisualElementHelper.visualElementName(ve, true));
        }

        @Test
        void expandedName_singleSegment() {
            VisualElement ve = mockElement(VisualElement.class, "save", "Save", null);
            assertEquals("save", VisualElementHelper.visualElementName(ve, true));
        }
    }

    @Nested
    class ContainerNameTest {

        @Test
        void twoSegmentName() {
            VisualElement ve = mockElement(VisualElement.class, "my::page", "My Page", null);
            assertEquals("MyPage", VisualElementHelper.containerName(ve));
        }

        @Test
        void singleSegmentName() {
            VisualElement ve = mockElement(VisualElement.class, "dashboard", "Dashboard", null);
            assertEquals("Dashboard", VisualElementHelper.containerName(ve));
        }
    }

    @Nested
    class GetXMIIDTest {

        @Test
        void nullElement() {
            assertEquals("", VisualElementHelper.getXMIID(null));
        }

        @Test
        void elementWithNoResource() {
            EObject element = mock(EObject.class);
            when(element.eResource()).thenReturn(null);
            assertEquals("", VisualElementHelper.getXMIID(element));
        }

        @Test
        void elementWithValidXmiResource() {
            EObject element = mock(EObject.class);
            XMIResource resource = mock(XMIResource.class);
            when(element.eResource()).thenReturn(resource);
            when(resource.getID(element)).thenReturn("xmi-123");
            assertEquals("xmi-123", VisualElementHelper.getXMIID(element));
        }
    }

    @Nested
    class GetTsObjectExportTest {

        @Test
        void rootExportFormat() {
            PageContainer pc = mockPageContainer("my::page", "My Page", "root-1", List.of());
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.startsWith("export const MyPage = {"));
            assertTrue(result.endsWith("};"));
            assertTrue(result.contains("_id: \"root-1\""));
            assertTrue(result.contains("_label: \"My Page\""));
        }

        @Test
        void simpleLeafNode() {
            Button button = mockElement(Button.class, "save", "Save", "btn-1");

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(button));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("save: {"));
            assertTrue(result.contains("id: \"btn-1\""));
            assertTrue(result.contains("label: \"Save\""));
        }

        @Test
        void branchNodeWithChildren() {
            Button okButton = mockElement(Button.class, "ok", "OK", "btn-ok");

            Container innerContainer = mockElement(Container.class, "group", "Group", "grp-1");
            when(innerContainer.getChildren()).thenReturn(asEList(List.of(okButton)));
            when(innerContainer.getActionButtonGroups()).thenReturn(asEList(List.of()));

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(innerContainer));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("group: {"));
            assertTrue(result.contains("_id: \"grp-1\""));
            assertTrue(result.contains("_label: \"Group\""));
            assertTrue(result.contains("ok: {"));
            assertTrue(result.contains("id: \"btn-ok\""));
        }

        @Test
        void binaryTypeInputSuffixes() {
            BinaryTypeInput binary = mockElement(BinaryTypeInput.class, "attachment", "Attachment", "bin-1");

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(binary));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("id: \"bin-1\""));
            assertTrue(result.contains("download: \"bin-1-download\""));
            assertTrue(result.contains("upload: \"bin-1-upload\""));
            assertTrue(result.contains("view: \"bin-1-view\""));
            assertTrue(result.contains("remove: \"bin-1-remove\""));
        }

        @Test
        void filterSuffixes() {
            Filter filter = mockElement(Filter.class, "statusFilter", "Status Filter", "flt-1");

            // Filter needs to be inside a Table's filters list
            Table table = mockElement(Table.class, "results", "Results", "tbl-1");
            when(table.getColumns()).thenReturn(asEList(List.<Column>of()));
            when(table.getFilters()).thenReturn(asEList(List.of(filter)));
            when(table.getTableActionButtonGroup()).thenReturn(null);
            when(table.getRowActionButtonGroup()).thenReturn(null);

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(table));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("dialogTitle: \"flt-1-dialog-title\""));
            assertTrue(result.contains("actionCancel: \"flt-1-action-cancel\""));
            assertTrue(result.contains("actionClearAll: \"flt-1-action-clear-all\""));
            assertTrue(result.contains("actionApply: \"flt-1-action-apply\""));
            assertTrue(result.contains("close: \"flt-1-close\""));
        }

        @Test
        void tabElement() {
            Button innerButton = mockElement(Button.class, "save", "Save", "btn-1");

            Container tabContent = mockElement(Container.class, "details", "Details", "tab-content-1");
            when(tabContent.getChildren()).thenReturn(asEList(List.of(innerButton)));
            when(tabContent.getActionButtonGroups()).thenReturn(asEList(List.of()));

            Tab tab = mockTab(tabContent, "outer-tab-1");

            TabController tabController = mockElement(TabController.class, "tabs", "Tabs", "tc-1");
            when(tabController.getTabs()).thenReturn(asEList(List.of(tab)));

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(tabController));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("details: {"));
            assertTrue(result.contains("_id: \"tab-content-1\""));
            // F4 fix: -tab suffix interpolates the outer Tab's XMI ID, not the inner element's.
            assertTrue(result.contains("tab: \"outer-tab-1-tab\""),
                    "expected tab suffix to use outer Tab XMI ID; got:\n" + result);
        }

        @Test
        void tabBranchSuffixUsesTabXmiIdNotInnerElementXmiId() {
            // F4 regression test — see expose-platform-constant-testids change §D7a.
            // Inner element needs at least one child so it renders as a branch node (the `tab:` suffix is only emitted on branches).
            Button childBtn = mockElement(Button.class, "save", "Save", "X/.../ChildBtn");
            Container inner = mockElement(Container.class, "myGroup", "My Group", "X/.../InnerGroup1");
            when(inner.getChildren()).thenReturn(asEList(List.of(childBtn)));
            when(inner.getActionButtonGroups()).thenReturn(asEList(List.of()));

            Tab tab = mockTab(inner, "X/.../OuterTab1");

            TabController tc = mockElement(TabController.class, "tabs", "Tabs", "tc-1");
            when(tc.getTabs()).thenReturn(asEList(List.of(tab)));

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(tc));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("tab: \"X/.../OuterTab1-tab\""),
                    "-tab suffix must use outer Tab XMI ID; got:\n" + result);
            assertFalse(result.contains("X/.../InnerGroup1-tab"),
                    "-tab suffix must NOT use inner VisualElement XMI ID; got:\n" + result);
            // Sanity: inner element's XMI ID still appears as _id of the branch.
            assertTrue(result.contains("_id: \"X/.../InnerGroup1\""),
                    "branch _id should remain the inner element's XMI ID");
        }

        private Tab mockTab(VisualElement element, String tabXmiId) {
            Tab tab = mock(Tab.class);
            when(tab.getElement()).thenReturn(element);
            if (tabXmiId != null) {
                XMIResource resource = mock(XMIResource.class);
                when(resource.getID(tab)).thenReturn(tabXmiId);
                when(((EObject) tab).eResource()).thenReturn(resource);
            }
            return tab;
        }

        @Test
        void duplicateNameResolution() {
            Button btn1 = mockElement(Button.class, "entity::name", "Entity Name", "btn-1");
            Button btn2 = mockElement(Button.class, "related::name", "Related Name", "btn-2");

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(btn1, btn2));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("entityName: {"));
            assertTrue(result.contains("relatedName: {"));
            assertFalse(result.matches("(?s).*(?<!entity|related)name: \\{.*"));
        }

        @Test
        void tableCategoryPartitioning() {
            Column col1 = mockElement(Column.class, "firstName", "First Name", "col-1");
            Filter filter1 = mockElement(Filter.class, "nameFilter", "Name Filter", "flt-1");

            Table table = mockElement(Table.class, "userTable", "User Table", "tbl-1");
            when(table.getColumns()).thenReturn(asEList(List.of(col1)));
            when(table.getFilters()).thenReturn(asEList(List.of(filter1)));
            when(table.getTableActionButtonGroup()).thenReturn(null);
            when(table.getRowActionButtonGroup()).thenReturn(null);

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(table));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("columns: {"));
            assertTrue(result.contains("filters: {"));
        }

        @Test
        void containerActionsCategory() {
            Button actionBtn = mockElement(Button.class, "delete", "Delete", "btn-del");

            ButtonGroup actionGroup = mock(ButtonGroup.class);
            when(actionGroup.getButtons()).thenReturn(asEList(List.of(actionBtn)));

            PageContainer pc = mockElement(PageContainer.class, "page", "Page", "root-1");
            when(pc.getChildren()).thenReturn(asEList(List.of()));
            when(pc.getActionButtonGroups()).thenReturn(asEList(List.of(actionGroup)));

            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("actions: {"));
            assertTrue(result.contains("delete: {"));
        }

        @Test
        void tableEditActionsBlock() {
            // F11: every Table branch node emits a synthetic editActions sub-object with
            // edit/save/cancel leaves whose ids are -row-edit/-row-save/-row-cancel suffixes
            // off the Table's own XMI ID. Source-of-truth: judo-ui-react-template
            // components/table/LazyTable.tsx.hbs:263,276,288 + table-row-actions.tsx.hbs:79.
            Table table = mockElement(Table.class, "users", "Users", "tbl-1");
            when(table.getColumns()).thenReturn(asEList(List.<Column>of()));
            when(table.getFilters()).thenReturn(asEList(List.<Filter>of()));
            when(table.getTableActionButtonGroup()).thenReturn(null);
            when(table.getRowActionButtonGroup()).thenReturn(null);

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(table));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("editActions: {"),
                    "expected editActions sub-object on Table branch node; got:\n" + result);
            assertTrue(result.contains("id: \"tbl-1-row-edit\""),
                    "expected edit leaf with -row-edit suffix; got:\n" + result);
            assertTrue(result.contains("id: \"tbl-1-row-save\""),
                    "expected save leaf with -row-save suffix; got:\n" + result);
            assertTrue(result.contains("id: \"tbl-1-row-cancel\""),
                    "expected cancel leaf with -row-cancel suffix; got:\n" + result);
            assertTrue(result.contains("label: \"Edit\""),
                    "expected edit leaf label \"Edit\"; got:\n" + result);
            assertTrue(result.contains("label: \"Save\""),
                    "expected save leaf label \"Save\"; got:\n" + result);
            assertTrue(result.contains("label: \"Undo / Cancel\""),
                    "expected cancel leaf label \"Undo / Cancel\"; got:\n" + result);
        }

        @Test
        void tableSelectActionsBlock() {
            // F3: every Table branch node emits a synthetic selectActions sub-object with
            // selectRow.idPrefix (per-row testid is composed at runtime) and selectAll.id.
            // Source-of-truth: judo-ui-react-template components/table/SelectCheckbox.tsx.hbs +
            // slot wiring in LazyTable.tsx.hbs / EagerTable.tsx.hbs.
            Table table = mockElement(Table.class, "users", "Users", "tbl-1");
            when(table.getColumns()).thenReturn(asEList(List.<Column>of()));
            when(table.getFilters()).thenReturn(asEList(List.<Filter>of()));
            when(table.getTableActionButtonGroup()).thenReturn(null);
            when(table.getRowActionButtonGroup()).thenReturn(null);

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(table));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("selectActions: {"),
                    "expected selectActions sub-object on Table branch; got:\n" + result);
            assertTrue(result.contains("idPrefix: \"tbl-1-select-row-\""),
                    "expected selectRow.idPrefix with -select-row- suffix; got:\n" + result);
            assertTrue(result.contains("id:       \"tbl-1-select-all\""),
                    "expected selectAll.id with -select-all suffix; got:\n" + result);
            assertTrue(result.contains("label: \"Select row\""),
                    "expected selectRow label; got:\n" + result);
            assertTrue(result.contains("label: \"Select all rows\""),
                    "expected selectAll label; got:\n" + result);
        }

        @Test
        void tableFieldActionsBlock() {
            // F6: every Table branch node emits a synthetic fieldActions sub-object exposing
            // inline relation-field action buttons (clear-all, inline-create, open-selector).
            // Source-of-truth: judo-ui-react-template components/widgets/Tags.tsx.hbs:310,315,320 +
            // SingleRelationInput.tsx.hbs:226,240.
            Table table = mockElement(Table.class, "signs", "Signs", "tbl-2");
            when(table.getColumns()).thenReturn(asEList(List.<Column>of()));
            when(table.getFilters()).thenReturn(asEList(List.<Filter>of()));
            when(table.getTableActionButtonGroup()).thenReturn(null);
            when(table.getRowActionButtonGroup()).thenReturn(null);

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(table));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("fieldActions: {"),
                    "expected fieldActions sub-object on Table branch; got:\n" + result);
            assertTrue(result.contains("id: \"tbl-2-inline-create\""),
                    "expected inlineCreate leaf with -inline-create suffix; got:\n" + result);
            assertTrue(result.contains("id: \"tbl-2-open-selector\""),
                    "expected openSelector leaf with -open-selector suffix; got:\n" + result);
            assertTrue(result.contains("id: \"tbl-2-clear-all\""),
                    "expected clearAll leaf with -clear-all suffix; got:\n" + result);
        }

        @Test
        void filterLeafIncludesAddNewFilter() {
            // F9: every Filter leaf gains an addNewFilter property exposing the FilterDialog's
            // "Add new filter" DropdownButton testid (React template: FilterDialog.tsx.hbs:343).
            Filter filter = mockElement(Filter.class, "nameFilter", "Name Filter", "flt-9");

            Table table = mockElement(Table.class, "results", "Results", "tbl-9");
            when(table.getColumns()).thenReturn(asEList(List.<Column>of()));
            when(table.getFilters()).thenReturn(asEList(List.of(filter)));
            when(table.getTableActionButtonGroup()).thenReturn(null);
            when(table.getRowActionButtonGroup()).thenReturn(null);

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(table));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertTrue(result.contains("addNewFilter: \"flt-9-add-new-filter\""),
                    "expected addNewFilter leaf with -add-new-filter suffix; got:\n" + result);
        }

        @Test
        void editActionsOnlyOnTableElements() {
            // F11 anti-drift: editActions must NOT be emitted on non-Table branch nodes
            // (e.g. Container with children). Otherwise spec authors would hit phantom
            // testids that the DOM never renders.
            Button childBtn = mockElement(Button.class, "save", "Save", "btn-1");
            Container container = mockElement(Container.class, "details", "Details", "cnt-1");
            when(container.getChildren()).thenReturn(asEList(List.of(childBtn)));
            when(container.getActionButtonGroups()).thenReturn(asEList(List.of()));

            PageContainer pc = mockPageContainer("page", "Page", "root-1", List.of(container));
            String result = VisualElementHelper.getTsObjectExport(pc);

            assertFalse(result.contains("editActions: {"),
                    "editActions must not appear on non-Table branches; got:\n" + result);
        }
    }

    @Nested
    class SortedPageContainersTest {

        @Test
        void orderedByFqName() {
            PageContainer zebra = mockElement(PageContainer.class, "Zebra", null, null);
            when(zebra.getFQName()).thenReturn("Zebra");

            PageContainer alpha = mockElement(PageContainer.class, "Alpha", null, null);
            when(alpha.getFQName()).thenReturn("Alpha");

            PageContainer middle = mockElement(PageContainer.class, "Middle", null, null);
            when(middle.getFQName()).thenReturn("Middle");

            Application app = mock(Application.class);
            when(app.getPageContainers()).thenReturn(asEList(List.of(zebra, alpha, middle)));

            List<PageContainer> sorted = VisualElementHelper.sortedPageContainers(app);

            assertEquals(3, sorted.size());
            assertEquals("Alpha", sorted.get(0).getFQName());
            assertEquals("Middle", sorted.get(1).getFQName());
            assertEquals("Zebra", sorted.get(2).getFQName());
        }
    }

    @Nested
    class PlatformTestIdsExportTest {

        private static final String[] EXPECTED_DOM_TESTIDS = {
                "delete-action-action-confirm",
                "delete-action-action-cancel",
                "delete-action-dialog-title",
                "row-delete-action-action-confirm",
                "row-delete-action-action-cancel",
                "row-delete-action-dialog-title",
                "scroll-dialog-description",
                "use-crud-dialog-execute",
                "use-crud-dialog-close",
                "use-crud-dialog-close-top",
                "fault-dialog-title",
                "fault-dialog-content",
                "close-fault-dialog",
                "application-changer-close",
                "application-changer-submit",
                "application-breadcrumb",
                "application-page-header-title",
                "profile",
                "submenu",
                "split-button-menu",
                "close-inline-binary-dialog-top-button",
                "close-inline-binary-dialog-button",
                // F15: filterDialog.operators namespace
                "filter-operator-equal",
                "filter-operator-not-equal",
                "filter-operator-less-than",
                "filter-operator-less-or-equal",
                "filter-operator-greater-than",
                "filter-operator-greater-or-equal",
                "filter-operator-like",
                "filter-operator-is-empty",
                "filter-operator-is-not-empty",
                "filter-operator-equals",
                "filter-operator-not-equals",
        };

        private static final String[] EXPECTED_FAMILY_KEYS = {
                "confirmDialog:",
                "bulkOpDialog:",
                "operationFaultDialog:",
                "applicationSelectorDialog:",
                "applicationChrome:",
                "splitButtonMenu:",
                "inlineBinaryPreviewDialog:",
                "filterDialog:",
        };

        @Test
        void exportStartsWithExpectedDeclaration() {
            String export = VisualElementHelper.getPlatformTestIdsExport();
            assertTrue(export.startsWith("export const PlatformTestIds = {"),
                    "Export does not start with expected declaration. Actual prefix: " +
                            export.substring(0, Math.min(60, export.length())));
        }

        @Test
        void exportEndsWithExpectedClosingPunctuation() {
            String export = VisualElementHelper.getPlatformTestIdsExport();
            String trimmed = export.endsWith("\n") ? export.substring(0, export.length() - 1) : export;
            assertTrue(trimmed.endsWith("};"),
                    "Export does not end with '};'. Actual suffix: " +
                            trimmed.substring(Math.max(0, trimmed.length() - 20)));
        }

        @Test
        void exportContainsAllSevenFamilyNamespaceKeys() {
            String export = VisualElementHelper.getPlatformTestIdsExport();
            for (String key : EXPECTED_FAMILY_KEYS) {
                assertTrue(export.contains(key), "missing family key: " + key);
            }
        }

        @Test
        void exportContainsAllExpectedDomTestidStrings() {
            String export = VisualElementHelper.getPlatformTestIdsExport();
            for (String testid : EXPECTED_DOM_TESTIDS) {
                assertTrue(export.contains("\"" + testid + "\""), "missing: " + testid);
            }
        }

        @Test
        void exportIsIdempotent() {
            String first = VisualElementHelper.getPlatformTestIdsExport();
            String second = VisualElementHelper.getPlatformTestIdsExport();
            assertEquals(first, second);
        }
    }

    @Nested
    class NavExportTest {
        // F1 + F5: Sidebar.navItems / ActorMenu.operations top-level exports.
        // Both helpers traverse Application.getNavigationController().getItems() recursively;
        // the predicate splits them (target != null → Sidebar, actionDefinition != null → ActorMenu).

        private NavigationItem mockNavItem(String name, String label, String xmiId,
                                           PageDefinition target, ActionDefinition actionDefinition,
                                           List<NavigationItem> children) {
            NavigationItem item = mock(NavigationItem.class);
            when(item.getName()).thenReturn(name);
            when(item.getLabel()).thenReturn(label);
            when(item.getTarget()).thenReturn(target);
            when(item.getActionDefinition()).thenReturn(actionDefinition);
            when(item.getItems()).thenReturn(asEList(children == null ? List.of() : children));
            if (xmiId != null) {
                XMIResource resource = mock(XMIResource.class);
                when(resource.getID(item)).thenReturn(xmiId);
                when(((EObject) item).eResource()).thenReturn(resource);
            }
            return item;
        }

        private Application mockAppWithNav(List<NavigationItem> items) {
            Application app = mock(Application.class);
            NavigationController nc = mock(NavigationController.class);
            when(nc.getItems()).thenReturn(asEList(items));
            when(app.getNavigationController()).thenReturn(nc);
            return app;
        }

        @Test
        void sidebarExportContainsPageNavigationItems() {
            PageDefinition dashboardPage = mock(PageDefinition.class);
            when(dashboardPage.getName()).thenReturn("Dashboard");
            PageDefinition reportsPage = mock(PageDefinition.class);
            when(reportsPage.getName()).thenReturn("Reports");
            NavigationItem dashboardNav = mockNavItem("NavigationItem", "Dashboard", "nav-1", dashboardPage, null, null);
            NavigationItem reportsNav = mockNavItem("NavigationItem", "Reports", "nav-2", reportsPage, null, null);

            Application app = mockAppWithNav(List.of(dashboardNav, reportsNav));
            String export = VisualElementHelper.getSidebarNavItemsExport(app);

            assertTrue(export.startsWith("export const Sidebar = {"),
                    "unexpected prefix; got:\n" + export);
            assertTrue(export.contains("navItems: {"),
                    "missing navItems sub-object; got:\n" + export);
            assertTrue(export.contains("dashboard: { id: \"nav-1\", label: \"Dashboard\" }"),
                    "missing dashboard leaf; got:\n" + export);
            assertTrue(export.contains("reports: { id: \"nav-2\", label: \"Reports\" }"),
                    "missing reports leaf; got:\n" + export);
        }

        @Test
        void actorMenuExportContainsOperationItems() {
            ActionDefinition actA = mock(ActionDefinition.class);
            when(actA.getName()).thenReturn("CreateRandomGardener");
            NavigationItem opItem = mockNavItem("NavigationItem", "Create random gardener", "nav-op-1", null, actA, null);

            Application app = mockAppWithNav(List.of(opItem));
            String export = VisualElementHelper.getActorMenuOperationsExport(app);

            assertTrue(export.startsWith("export const ActorMenu = {"),
                    "unexpected prefix; got:\n" + export);
            assertTrue(export.contains("operations: {"),
                    "missing operations sub-object; got:\n" + export);
            assertTrue(export.contains("createRandomGardener: { id: \"nav-op-1\", label: \"Create random gardener\" }"),
                    "missing createRandomGardener leaf; got:\n" + export);
        }

        @Test
        void sidebarAndActorMenuArePartitionedByPredicate() {
            // An item is in EXACTLY ONE of the two exports (never both, never neither).
            PageDefinition page = mock(PageDefinition.class);
            when(page.getName()).thenReturn("Galaxies");
            ActionDefinition action = mock(ActionDefinition.class);
            when(action.getName()).thenReturn("RefreshAll");
            NavigationItem navOnly = mockNavItem("NavigationItem", "Galaxies", "nav-page", page, null, null);
            NavigationItem opOnly = mockNavItem("NavigationItem", "Refresh All", "nav-op", null, action, null);

            Application app = mockAppWithNav(List.of(navOnly, opOnly));

            String sidebar = VisualElementHelper.getSidebarNavItemsExport(app);
            String actorMenu = VisualElementHelper.getActorMenuOperationsExport(app);

            assertTrue(sidebar.contains("galaxies:"));
            assertFalse(sidebar.contains("refreshAll:"));
            assertTrue(actorMenu.contains("refreshAll:"));
            assertFalse(actorMenu.contains("galaxies:"));
        }

        @Test
        void recursiveDescentIntoNestedGroupItems() {
            PageDefinition page = mock(PageDefinition.class);
            when(page.getName()).thenReturn("InnerLeaf");
            NavigationItem leaf = mockNavItem("NavigationItem", "Inner Leaf", "nav-inner", page, null, null);
            NavigationItem group = mockNavItem("NavigationItem", "Group", "nav-group", null, null, List.of(leaf));

            Application app = mockAppWithNav(List.of(group));
            String export = VisualElementHelper.getSidebarNavItemsExport(app);

            assertTrue(export.contains("innerLeaf: { id: \"nav-inner\""),
                    "nested leaf not flattened into sidebar export; got:\n" + export);
            assertFalse(export.contains("group: { id: \"nav-group\""),
                    "group container with no target should not appear in sidebar; got:\n" + export);
        }

        @Test
        void duplicateTargetNamesGetNumericSuffixDisambiguation() {
            // F1: if two navigation items target pages with the same simple name (e.g. nested groups
            // both ending in "AccessTablePage"), the second key SHALL get a numeric suffix to avoid
            // overwriting the first in the emitted TypeScript object.
            PageDefinition pageA = mock(PageDefinition.class);
            when(pageA.getName()).thenReturn("Galaxies::AccessTablePage");
            PageDefinition pageB = mock(PageDefinition.class);
            when(pageB.getName()).thenReturn("Matters::AccessTablePage");
            NavigationItem navA = mockNavItem("NavigationItem", "Galaxies", "nav-a", pageA, null, null);
            NavigationItem navB = mockNavItem("NavigationItem", "Matters", "nav-b", pageB, null, null);

            Application app = mockAppWithNav(List.of(navA, navB));
            String export = VisualElementHelper.getSidebarNavItemsExport(app);

            assertTrue(export.contains("accessTablePage: { id: \"nav-a\""),
                    "first leaf missing; got:\n" + export);
            assertTrue(export.contains("accessTablePage2: { id: \"nav-b\""),
                    "second leaf missing numeric suffix; got:\n" + export);
        }

        @Test
        void emptyNavigationProducesEmptyNamespaces() {
            Application app = mockAppWithNav(List.of());
            String sidebar = VisualElementHelper.getSidebarNavItemsExport(app);
            String actorMenu = VisualElementHelper.getActorMenuOperationsExport(app);

            assertTrue(sidebar.contains("navItems: {"));
            assertTrue(sidebar.contains("};"));
            assertTrue(actorMenu.contains("operations: {"));
            assertTrue(actorMenu.contains("};"));
        }

        @Test
        void nullApplicationProducesEmptyNamespaces() {
            String sidebar = VisualElementHelper.getSidebarNavItemsExport(null);
            String actorMenu = VisualElementHelper.getActorMenuOperationsExport(null);
            assertTrue(sidebar.contains("navItems: {"));
            assertTrue(actorMenu.contains("operations: {"));
        }
    }
}
