## Context

`VisualElementHelper.java` builds a filtered tree from the UI metamodel and renders it as TypeScript `export const` objects in `VisualElementIds.ts`. The current implementation:

1. Filters out all `Flex` elements (line 166: `!(v instanceof Flex)`)
2. Collects all children into a flat list via `collectChildNodes()`
3. Renders every child uniformly — leaf nodes get `{ id, label }`, branch nodes get `{ _id, _label, ...children }`
4. Has no concept of categorized sub-components (e.g., table toolbar vs row actions)

The React template already emits `data-testid` on Flex containers, binary input sub-actions (`-download`, `-upload`, `-view`, `-remove`), tab elements (`${id}-tab`), dialog actions (`-action-confirm`, `-action-cancel`), filter dialog elements, and page-level buttons. None of these appear in the generated `VisualElementIds.ts`.

All changes are confined to `VisualElementHelper.java`. The Handlebars template (`VisualElementIds.hbs`) just calls `{{{getTsObjectExport pageContainer}}}` and requires no modification.

## Goals / Non-Goals

**Goals:**
- Every element with a `data-testid` in generated React output should have a corresponding entry in `VisualElementIds.ts`
- Table sub-components (toolbar actions, row actions, columns, filters) appear as named groups, not mixed into a flat child list
- Suffixed IDs for composite widgets (binary inputs, dialogs, filter dialogs, tabs) are emitted so tests can target sub-actions without string concatenation
- Backward-compatible: existing `ViewName.fieldName.id` access patterns continue to work

**Non-Goals:**
- Modifying the React template (`judo-ui-react-template`) — that's Part 1 of the parent effort, out of scope here
- Generating selectors or Playwright helper functions — this change only expands the ID registry
- Navigation menu items (these use runtime `popperId` values, not model XMI IDs)
- Hardcoded singleton test IDs (`"profile"`, `"submenu"`, `"application-breadcrumb"`) — these are application-level, not per-page

## Decisions

### D1: Remove the Flex filter entirely

**Decision**: Change the predicate from `!(v instanceof Flex)` to `v -> true` (accept all elements).

**Rationale**: Flex containers already have `data-testid="{{ getXMIID this }}"` in `flex.hbs`. They provide structural grouping that tests need (e.g., "find the input inside the address card"). The original filter was likely a simplification to keep output small, but tests need this context.

**Alternative considered**: Keep Flex filtered but add a separate "containers" group. Rejected — adds complexity without benefit. Flex elements are just branch nodes with `_id`/`_label` in the existing rendering logic.

### D2: Type-aware rendering for structured sub-objects

**Decision**: In `generateTsChildren()`, detect specific parent element types (`Table`, `PageContainer`) and render their children into categorized sub-objects instead of a flat list.

When the current node is a `Table`, its children are partitioned into:
- `toolbarActions: { ... }` — buttons from `getTableActionButtonGroup()`
- `rowActions: { ... }` — buttons from `getRowActionButtonGroup()`
- `columns: { ... }` — from `getColumns()`
- `filters: { ... }` — from `getFilters()`

When the current node is a `PageContainer` (root), page-level action buttons from `getActionButtonGroups()` go into `actions: { ... }`.

**Implementation**: Add a `generateStructuredChildren()` method that wraps `generateTsChildren()` with category-aware logic. The child classification uses the model's own structure (`Table.getColumns()` etc.) rather than relying on `instanceof` checks on children — the tree already has the right children, we just need to know which group each came from.

To achieve this, tag `VisualElementNode` with an optional `category` string during collection. In `collectChildNodes`, when processing a `Table`:
- Children from `getColumns()` are tagged `"columns"`
- Children from `getFilters()` are tagged `"filters"`
- Children from `getTableActionButtonGroup()` are tagged `"toolbarActions"`
- Children from `getRowActionButtonGroup()` are tagged `"rowActions"`

Similarly for `PageContainer`/`Container`:
- Children from `getActionButtonGroups()` are tagged `"actions"`
- Children from `getChildren()` remain untagged (rendered inline as today)

In `generateTsChildren()`, group tagged children by category and emit each group as a sub-object. Untagged children render exactly as today.

**Alternative considered**: Categorize by `instanceof` checks on the child element type (e.g., `Column` → columns group). Rejected because a `Button` could be either a toolbar action or a row action — the source (`getTableActionButtonGroup` vs `getRowActionButtonGroup`) is the only reliable discriminator.

### D3: Suffixed IDs as synthetic leaf properties

**Decision**: For element types that have sub-actions in the React template, emit additional properties alongside `id` and `label`:

**`BinaryTypeInput`** — matches `BinaryInput.tsx.hbs`:
```typescript
avatar: {
  id: "God/.../BinaryTypeInput",
  label: "Avatar",
  download: "God/.../BinaryTypeInput-download",
  upload: "God/.../BinaryTypeInput-upload",
  view: "God/.../BinaryTypeInput-view",
  remove: "God/.../BinaryTypeInput-remove"
}
```

**`TabController`** — matches `ModeledTabs.tsx.hbs` (`data-testid={id}` on the tab container, `data-testid={\`${c.id}-tab\`}` on each tab):
Each tab child gets a `tab` property with the suffixed ID:
```typescript
detailsTab: {
  _id: "God/.../TabElement",
  _label: "Details",
  tab: "God/.../TabElement-tab",
  // ... tab content children
}
```

**`Filter`** — matches `FilterDialog.tsx.hbs`:
```typescript
nameFilter: {
  id: "God/.../Filter",
  label: "Name",
  dialogTitle: "God/.../Filter-dialog-title",
  actionCancel: "God/.../Filter-action-cancel",
  actionClearAll: "God/.../Filter-action-clear-all",
  actionApply: "God/.../Filter-action-apply",
  close: "God/.../Filter-close"
}
```

**Implementation**: In `generateTsChildren()`, after writing `id`/`label` for a leaf, check the element type. If it's a `BinaryTypeInput`, append the extra suffixed properties. Same for `Filter`. For `TabController` children (tabs), the tab wrapper rendering handles the `tab` suffix.

**Alternative considered**: Create virtual `VisualElementNode` children for each suffix. Rejected — these aren't real model elements, they're fixed UI patterns. Emitting them as sibling properties on the leaf is simpler and more natural for test consumers.

### D4: Tab handling — emit Tab wrappers, not just tab content

**Decision**: Currently `collectChildNodes` for `TabController` does:
```java
for (Tab tab : tabController.getTabs()) {
    children.addAll(buildFilteredVisualElementTree(tab.getElement(), condition));
}
```
This skips the `Tab` object itself and goes straight to its content. Change to create a node for the `Tab`'s element (the container) and tag it with `"tab"` category, plus add a `tab` suffix property for the `${c.id}-tab` pattern from `ModeledTabs.tsx.hbs`.

The `Tab` metamodel object itself isn't a `VisualElement`, but `tab.getElement()` is. We use the tab element's ID and add a `-tab` suffixed property.

### D5: No changes to VisualElementNode for backward compatibility

**Decision**: Add a single `category` field to `VisualElementNode` (nullable `String`). All existing code that doesn't set category continues to work as before — null category means "render inline as today."

```java
public static class VisualElementNode {
    private final VisualElement element;
    private final List<VisualElementNode> children = new ArrayList<>();
    private String category; // null = inline (default)
    // ... getter/setter
}
```

## Risks / Trade-offs

**Larger generated output** → Acceptable. The TS file is consumed by test code, not shipped to production. Larger files are better for test coverage than missing elements.

**Name collisions with grouped children** → Mitigated by the existing `duplicatedNames()` + expanded name logic. Within a category group, names are locally unique. Across groups, they're separated by the group wrapper object.

**Flex containers add tree depth** → Some pages may have deeply nested Flex→Flex→Flex structures. This adds verbosity but provides accurate structural context. Tests can ignore intermediate levels by drilling into `ViewName.someFlex.someInput.id`.

**Suffix pattern drift** → If the React template changes its suffix conventions (e.g., `-download` becomes `-dl`), the e2e template must be updated to match. Low risk since suffixes are stable conventions, but worth noting as a maintenance coupling.

**EMF API availability** → All methods used (`getTableActionButtonGroup()`, `getRowActionButtonGroup()`, `getActionButtonGroups()`, `getTabs()`, `getColumns()`, `getFilters()`) already exist in the `hu.blackbelt.judo.meta.ui` metamodel. No new metamodel dependencies.
