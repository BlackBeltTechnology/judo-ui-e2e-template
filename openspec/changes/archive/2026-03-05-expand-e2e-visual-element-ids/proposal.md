## Why

The generated `VisualElementIds.ts` currently filters out Flex containers entirely and only captures direct visual elements (inputs, buttons, tables, columns, filters). It misses many elements that already have `data-testid` attributes in the React template — table toolbar/row actions, tab elements, binary input sub-actions, dialog action buttons, and page-level actions. E2E tests that need to interact with these elements must hardcode XMI IDs or use fragile CSS selectors, defeating the purpose of the generated ID registry.

## What Changes

- **Include Flex containers**: Remove the `!(v instanceof Flex)` filter so layout containers appear in the tree, giving tests structural context for locating element groups
- **Extract table sub-components**: Emit toolbar actions (`table.getTableActionButtonGroup()`), row actions (`table.getRowActionButtonGroup()`), columns (already partially handled), and filters as named sub-objects under each table node
- **Extract tab elements**: For `TabController` nodes, emit each `Tab` with its element ID and a `{tabId}-tab` suffixed ID matching the React template's `ModeledTabs.tsx.hbs` pattern
- **Extract page-level action buttons**: Traverse `PageContainer.getActionButtonGroups()` and emit page-level buttons (save, cancel, back, etc.) under an `actions` sub-object
- **Emit dialog action suffixed IDs**: For containers used in dialogs, emit conventional suffixed IDs (`-action-confirm`, `-action-cancel`, `-dialog-title`, `-dialog-close-wrapper`) as known patterns
- **Emit binary input sub-action IDs**: For `BinaryTypeInput` leaf nodes, emit suffixed IDs (`-download`, `-upload`, `-view`, `-remove`) matching `BinaryInput.tsx.hbs`
- **Emit filter dialog sub-element IDs**: For filter-related elements, emit suffixed IDs (`-dialog-title`, `-action-cancel`, `-action-clear-all`, `-action-apply`, `-close`) matching `FilterDialog.tsx.hbs`
- **Deepen the generated TypeScript structure**: Extend the existing `_id`/`_label` + `id`/`label` pattern with sub-objects like `toolbarActions`, `rowActions`, `columns`, `actions`, matching the nested output format from the acceptance criteria

## Capabilities

### New Capabilities
- `expanded-element-extraction`: Broader element tree traversal that includes Flex containers, table sub-components, tab elements, page actions, and suffixed ID patterns for binary inputs, dialogs, and filters

### Modified Capabilities

_(none — no existing specs)_

## Impact

- **`VisualElementHelper.java`**: Major changes to `getTsObjectExport()`, `collectChildNodes()`, `generateTsChildren()`, and `buildFilteredVisualElementTree()`. New methods needed for emitting suffixed IDs and sub-component structures.
- **`VisualElementIds.hbs`**: No changes expected (it just calls `getTsObjectExport`)
- **Generated output**: `VisualElementIds.ts` will be significantly larger with deeper nesting. Existing consumers that access `ViewName.fieldName.id` will continue to work, but the tree will have more nodes.
- **Integration tests**: The itest must pass with the expanded output (`mvn clean install`). Generated `pnpm install` must still succeed (valid TypeScript).
- **Downstream dependency**: `judo-ui-react-template` is NOT modified — this change only reads patterns from the React template to know what `data-testid` attributes exist in generated UIs.
