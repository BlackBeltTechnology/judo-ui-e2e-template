## 1. VisualElementNode — add category support

- [x] 1.1 Add nullable `category` field (String) with getter/setter to `VisualElementNode`
- [x] 1.2 Add a convenience constructor or factory method: `new VisualElementNode(element, category)` alongside the existing single-arg constructor

## 2. Remove Flex filter

- [x] 2.1 In `getTsObjectExport()`, change the predicate from `(v) -> !(v instanceof Flex)` to `(v) -> true`

## 3. Category-tagged child collection

- [x] 3.1 In `collectChildNodes()` for the `Table` branch, tag children from `getColumns()` with category `"columns"`, children from `getFilters()` with `"filters"`, children from `getTableActionButtonGroup()` with `"toolbarActions"`, and children from `getRowActionButtonGroup()` with `"rowActions"`
- [x] 3.2 In `collectChildNodes()` for the `Container` branch, tag children from `getActionButtonGroups()` with category `"actions"` (keep children from `getChildren()` untagged)
- [x] 3.3 Propagate category tag when building filtered nodes — `buildFilteredVisualElementTree` should pass category through to the created `VisualElementNode`

## 4. Category-aware TypeScript rendering

- [x] 4.1 In `generateTsChildren()`, partition child nodes into two groups: untagged (category == null) and tagged (category != null). Render untagged children exactly as today.
- [x] 4.2 Group tagged children by category name. For each category group, emit a wrapper sub-object (e.g., `toolbarActions: { ... }`) containing the group's children rendered with the standard leaf/branch logic.
- [x] 4.3 Apply `duplicatedNames()` independently within each category group, not across groups
- [x] 4.4 Omit category groups that have zero children (no empty `toolbarActions: {}` objects)

## 5. Suffixed IDs for BinaryTypeInput

- [x] 5.1 In the leaf rendering path of `generateTsChildren()`, detect `BinaryTypeInput` elements and emit additional properties: `download`, `upload`, `view`, `remove` — each the XMI ID suffixed with `-download`, `-upload`, `-view`, `-remove`

## 6. Suffixed IDs for Filter

- [x] 6.1 In the leaf rendering path, detect `Filter` elements and emit additional properties: `dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close` — each the XMI ID suffixed with `-dialog-title`, `-action-cancel`, `-action-clear-all`, `-action-apply`, `-close`

## 7. Tab wrapper with suffix

- [x] 7.1 In `collectChildNodes()` for `TabController`, change from skipping directly to `tab.getElement()` to creating a node for the tab's element and including it as a child (the tab element is a Container, so its own children will be collected recursively)
- [x] 7.2 In the branch rendering path, detect nodes whose parent is a `TabController` (or whose element comes from a Tab) and emit a `tab` property with value `{xmiId}-tab` alongside `_id` and `_label`

## 8. Build verification

- [x] 8.1 Run `mvn clean install` from the project root and verify the build succeeds (Java compilation + itest generation + pnpm install on generated output)
- [x] 8.2 Inspect the generated `VisualElementIds.ts` in the itest target directory to verify: Flex elements present, table sub-objects grouped, suffixed IDs on binary/filter leaves, tab wrappers with `-tab` suffix, page actions grouped
