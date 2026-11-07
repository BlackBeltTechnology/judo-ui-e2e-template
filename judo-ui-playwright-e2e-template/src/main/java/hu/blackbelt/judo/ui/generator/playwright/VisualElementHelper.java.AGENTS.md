# `VisualElementHelper.java`

`@TemplateHelper` that renders the generated `VisualElementIds.ts` source text from a JUDO UI
`PageContainer` tree, and supplies the name/ID derivation the other Playwright templates reuse.

## Exports

- `getTsObjectExport(PageContainer)` — returns a full `export const <ContainerName> = { ... };`
  TypeScript literal as a `String`. Root object carries `_id` and `_label`.
- `containerName(VisualElement)` — splits `getName()` on `NAME_SPLITTER` (`::`), capitalizes each
  part, concatenates. Used as the exported const name.
- `visualElementName(VisualElement, boolean expandedName)` — last name segment capitalized then
  first-char-lowered; with `expandedName` true, all segments concatenated. Expanded form is used
  automatically only for names that collide inside the same sibling group.
- `sortedPageContainers(Application)` — page containers sorted by `VisualElement::getFQName`, so
  generation order is stable across runs.
- `getXMIID(EObject)` — the emitted `id` value.
- `public static class VisualElementNode` — tree node wrapping a `VisualElement` with `children`,
  `category`, `tabElement`.
- `public static final String NAME_SPLITTER = "::"`.

## Emitted shape

Children are collected by element type, and the `category` a child is tagged with becomes a
wrapper sub-object in the output:

| Source | Category key emitted |
|---|---|
| `Container.getChildren()` | none (untagged, inlined) |
| `Container.getActionButtonGroups()` buttons | `actions` |
| `ButtonGroup.getButtons()` (standalone) | none |
| `Table.getColumns()` | `columns` |
| `Table.getFilters()` | `filters` |
| `Table.getTableActionButtonGroup()` | `toolbarActions` |
| `Table.getRowActionButtonGroup()` | `rowActions` |
| `TabController.getTabs()` element | none, but node flagged `tabElement` |

Leaf nodes emit `id` plus `label`. Two leaf types emit extra derived ids, all suffixed off the
element's XMI id:

- `BinaryTypeInput` → `download`, `upload`, `view`, `remove` (`<id>-download`, …)
- `Filter` → `dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close`

Non-leaf nodes emit `_id`, `_label`, and — when `tabElement` — `tab: "<id>-tab"`, then recurse.

## Contracts a caller can violate

- `new VisualElementNode(null)` throws `IllegalArgumentException`; the node's `element` is
  guaranteed non-null downstream.
- `getXMIID` returns `""` when the element is null or detached (`eResource() == null`), and casts
  the resource to `XMIResource` — a model loaded into a non-XMI resource throws `ClassCastException`.
- `_label` / `label` values escape `"` only; they are emitted into a double-quoted TS string, so a
  label containing a newline or backslash produces invalid TypeScript.
- Sibling name collisions are resolved per group, not globally — two elements in *different*
  category buckets may still produce the same short name.
- Trailing-comma stripping is textual (`endsWith(",\n")`); a change to the indent/append pattern in
  `renderChildNode` breaks the emitted syntax silently.
