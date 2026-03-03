# Conventions

## Java Code Style

### Annotations
- `@TemplateHelper` on all helper classes — registers them for Handlebars template scanning
- `@Log` (Lombok) for logging
- All helper methods are `public static` — stateless, called directly from templates

### Naming
- Helper classes: `{Domain}Helper.java` (e.g., `PlaywrightGeneralHelper`, `VisualElementHelper`)
- Methods follow camelCase Java convention
- Constants: `UPPER_SNAKE_CASE` (e.g., `NAME_SPLITTER`)

### Patterns
- **Tree traversal with filtering**: `VisualElementHelper` uses a recursive `buildFilteredVisualElementTree()` with a `Predicate<VisualElement>` to skip certain element types (e.g., `Flex`)
- **Node wrapper**: `VisualElementNode` wraps `VisualElement` with a `children` list to represent filtered tree
- **String manipulation**: Heavy use of regex-based name conversion (`pathName()` — replaces `.`, `::`, `#`, `/` with `__`, converts camelCase to snake_case)
- **EMF integration**: Uses `XMIResource.getID()` to extract stable element identifiers

## Handlebars Template Style

### Template Structure
- Each `.hbs` file produces one output file
- `{{> partial}}` syntax for fragment includes (e.g., `{{> actor/playwright/package.json.scripts.fragment.hbs}}`)
- Helper calls: `{{helperMethod argument}}` (e.g., `{{getActorFqNameForApiUrl application}}`)
- Iteration: `{{#each (sortedPageContainers application)}}...{{/each}}`

### Generated TypeScript Style
- Uses `export const` for visual element ID objects
- Nested object structure with `_id` and `_label` for containers, `id` and `label` for leaf elements
- Type aliases for domain concepts: `ElementNameType = string | RegExp`, `FilterType`, `RowType`
- Interface definitions: `RelationCreateElement`, `AddFilterSpec`, `CellAssertData`

## Generated Test Utility Patterns (`utils.ts.hbs`)

### Function Organization
- **Filter operations**: `openFilter`, `clearFilters`, `addFilter`, `applyFilters`, `openAddAndApplyFilters`, `openClearAndApplyFilters`
- **Assertions**: `assertRows`, `assertRowContent`, `assertCellContent`
- **Primitive fields**: `fillPrimitiveField`, `clearPrimitiveField`, `fillPrimitiveCheckBox`, `checkPrimitiveFieldHasValue`
- **Enum fields**: `fillEnumCombobox`, `checkEnumCombobox`, `checkEnumComboboxOptions`
- **Single relations**: `fillSingleRelationElement`, `unsetSingleRelationElement`, `createSingleRelationElement`, `deleteSingleRelationElement`, `navigateToSingleRelation`, `attachOnSingelRelationElement`
- **Collection relations**: `navigateToCollectionRelationButton`, `selectRowsOnTable`, `createCollectionRelationElement`, `bulkRemoveOnTable`, `bulkDeleteOnTable`
- **Navigation**: `navigateToAccess`, `navigateToAnAccessListElement`, `backNavigation`
- **CRUD operations**: `createOnAccesList`, `submitOnAccesListCreate`, `updateAccessViewPage`
- **Operation calls**: `callOperationWithInput`, `submitOperationCall`

### API Wait Pattern
All functions that trigger server calls use `apiHelper.triggerAndWaitWithRegex()` to:
1. Click an element
2. Wait for a matching API response (regex on URL pattern like `/.*~get$/`, `/.*~list$/`)

### Timeout Pattern
Uses `page.waitForTimeout(200)` between operations for UI stabilization.

### Test Data Convention
`TEST_DATA_PREFIX = 'X_TEST_'` — prefix for identifying test data records.

## Error Handling
- TypeScript helpers throw explicit `Error` for unsupported types (e.g., `Unsupported filter type`)
- Java helpers: null-safe with early returns (e.g., `getXMIID` returns `""` for null elements)

## Licensing
- EPL-2.0 OR GPL-2.0 with Classpath-exception-2.0
- License headers managed by `license-maven-plugin`
