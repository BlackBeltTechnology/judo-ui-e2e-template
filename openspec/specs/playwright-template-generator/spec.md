# playwright-template-generator Specification

## Purpose

Generates complete Playwright E2E test projects from JUDO UI models. The module contains Handlebars templates and two Java `@TemplateHelper` classes that produce TypeScript test scaffolding including configuration, helpers, and auto-generated visual element identifiers.

## Architecture

The module is packaged as an OSGi bundle and consists of:

- **Generator manifest** (`playwright-e2e.yaml`) — maps 11 Handlebars templates to output file paths
- **`PlaywrightGeneralHelper`** — static naming/path utility methods callable from templates
- **`VisualElementHelper`** — traverses `PageContainer` → `VisualElement` trees and emits TypeScript objects mapping element names to XMI IDs
- **Handlebars templates** (`.hbs` files) — produce the generated project files

The generated output is a self-contained Playwright project with:
- `playwright.config.ts`, `package.json`, `.env`, `pnpm-lock.yaml`
- `helpers/ApiHelper.ts`, `helpers/TableHelper.ts`, `helpers/utils.ts`
- `helpers/visualElementIds/VisualElementIds.ts` (auto-generated from UI model)
- `tests/` directory placeholder

## Requirements

### Requirement: Path Name Generation

`PlaywrightGeneralHelper.pathName()` SHALL convert fully qualified names to snake_case paths by replacing separators (`.`, `::`, `#`, `/`) with `__` and inserting underscores before uppercase letters.

#### Scenario: Convert FQ name with mixed separators
- **GIVEN** a fully qualified name `"com.example::MyComponent#action"`
- **WHEN** `pathName()` is called
- **THEN** the result is `"com__example__my_component__action"`

### Requirement: Application Environment Name

`PlaywrightGeneralHelper.getNameForEnv()` SHALL return the application's model name and actor name concatenated with underscore, all in uppercase.

#### Scenario: Generate env name
- **GIVEN** an `Application` with modelName `"demo"` and name `"Admin"`
- **WHEN** `getNameForEnv(application)` is called
- **THEN** the result is `"DEMO_ADMIN"`

### Requirement: Actor FQ Name for API URL

`PlaywrightGeneralHelper.getActorFqNameForApiUrl()` SHALL return the model name concatenated with the actor's package path and simple name, separated by `/`.

#### Scenario: Generate API URL path
- **GIVEN** an `Application` with modelName `"demo"` and actor with package tokens `["com", "example"]` and simpleName `"Admin"`
- **WHEN** `getActorFqNameForApiUrl(application)` is called
- **THEN** the result is `"demo/com/example/Admin"`

### Requirement: Visual Element Tree Traversal

`VisualElementHelper.getTsObjectExport()` SHALL traverse a `PageContainer`'s visual element tree, filtering out `Flex` layout nodes, and produce a TypeScript `export const` statement.

#### Scenario: Generate TypeScript export for a simple container
- **GIVEN** a `PageContainer` named `"MyPage"` containing a `Button` named `"save"` and a `Flex` containing a `Table` named `"results"`
- **WHEN** `getTsObjectExport(pageContainer)` is called
- **THEN** the output is a TypeScript `export const MyPage = { ... }` with `save` as a leaf (with `id`/`label`) and `results` as a nested object (with `_id`/`_label` and child columns)
- **AND** the `Flex` node itself is excluded from the output

### Requirement: Duplicate Name Resolution

When two sibling visual elements have the same short name, `VisualElementHelper` SHALL expand to the fully qualified name to avoid collisions in the generated TypeScript object.

#### Scenario: Sibling elements with same short name
- **GIVEN** a container with two children both having short name `"name"` but different FQ names `"entity::name"` and `"related::name"`
- **WHEN** `getTsObjectExport()` processes the container
- **THEN** the output uses expanded names `"entityName"` and `"relatedName"` for the two properties

### Requirement: Leaf vs Container Node Format

Leaf elements (no children) SHALL be emitted with `id` and `label` properties. Container elements (with children) SHALL be emitted with `_id` and `_label` prefixed properties plus nested child objects.

#### Scenario: Leaf element output
- **GIVEN** a `Button` visual element with no children
- **WHEN** it is rendered in the TypeScript output
- **THEN** it has `{ id: "<xmi-id>", label: "<label>" }`

#### Scenario: Container element output
- **GIVEN** a `Table` visual element with column children
- **WHEN** it is rendered in the TypeScript output
- **THEN** it has `{ _id: "<xmi-id>", _label: "<label>", <children...> }`

### Requirement: Sorted Page Containers

`VisualElementHelper.sortedPageContainers()` SHALL return the application's page containers sorted by their fully qualified name.

#### Scenario: Multiple page containers
- **GIVEN** an `Application` with page containers named `"Zebra"`, `"Alpha"`, `"Middle"`
- **WHEN** `sortedPageContainers(application)` is called
- **THEN** they are returned in order `["Alpha", "Middle", "Zebra"]`

### Requirement: Child Traversal Coverage

The visual element tree traversal SHALL handle all UI model container types: `Container` (children + actionButtonGroups), `TabController` (tabs), `ButtonGroup` (buttons), and `Table` (columns, filters, tableActionButtonGroup, rowActionButtonGroup).

#### Scenario: Table with action button groups
- **GIVEN** a `Table` with columns, filters, a `tableActionButtonGroup`, and a `rowActionButtonGroup`
- **WHEN** the tree is traversed
- **THEN** all columns, filters, and both button groups are included in the output

### Requirement: Generated Helpers

The generated helpers SHALL provide the following capabilities:

- `ApiHelper.triggerAndWait()` — clicks a locator and waits for an API response matching the actor's URL pattern
- `ApiHelper.gotoWithWait()` — navigates to a URL and waits for network idle
- `TableHelper.getRow()`, `getRows()`, `getCell()`, `getCellInput()`, `getSortButton()` — table element accessors
- `utils.ts` — filter management (`openFilter`, `addFilter`, `applyFilters`), primitive field operations (`fillPrimitiveField`, `fillEnumCombobox`), relation element operations (`fillSingleRelationElement`, `createCollectionRelationElement`), row assertions (`assertRows`, `assertCellContent`), and navigation utilities (`navigateToAccess`, `backNavigation`)
- `testIdHelpers.ts` — typed helper functions that accept `VisualElementIds` entries and use `page.getByTestId()` for element location: field fill/clear/assert (`fillFieldByTestId`, `clearFieldByTestId`, `assertFieldValueByTestId`), checkbox operations (`setCheckboxByTestId`, `assertCheckboxByTestId`), enum combobox (`selectEnumByTestId`, `assertEnumByTestId`), button clicks (`clickByTestId`, `clickByTestIdWithWait`), tab switching (`switchTabByTestId`), container scoping (`getContainerByTestId`), visibility/state assertions (`assertVisibleByTestId`, `assertHiddenByTestId`, `assertEnabledByTestId`, `assertDisabledByTestId`), and filter dialog actions (`applyFilterByTestId`, `clearFilterByTestId`, `closeFilterByTestId`)

#### Scenario: API helper waits for response
- **GIVEN** a generated `ApiHelper` with the application's actor URL regex
- **WHEN** `triggerAndWait(page, locator)` is called
- **THEN** it clicks the locator and waits for a response matching the actor's API endpoint pattern

#### Scenario: TestId helpers are generated
- **WHEN** the generator processes a UI model
- **THEN** `helpers/testIdHelpers.ts` SHALL be generated alongside `helpers/utils.ts`, `helpers/ApiHelper.ts`, and `helpers/TableHelper.ts`

### Requirement: Playwright Configuration

The generated `playwright.config.ts` SHALL configure Chromium with a 4-minute test timeout, 10-second action timeout, 2 workers on CI (unlimited locally), HTML reporter, trace on first retry, and `APP_URL` from environment variables defaulting to `http://localhost:8181`.

#### Scenario: CI configuration
- **WHEN** the generated project runs in a CI environment (`process.env.CI` is truthy)
- **THEN** test.only is forbidden and workers are limited to 2
