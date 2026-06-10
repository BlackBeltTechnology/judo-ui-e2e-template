# visual-element-helper-tests Specification

## Purpose

Unit test suite for `VisualElementHelper.java` covering naming logic, tree traversal, TypeScript output generation, duplicate name resolution, category partitioning, suffix generation, and edge cases. Tests use JUnit 5 and Mockito to mock EMF model interfaces.

## ADDED Requirements

### Requirement: Test dependencies available

The module `judo-ui-playwright-e2e-template/pom.xml` SHALL include JUnit 5 (`junit-jupiter`) and Mockito (`mockito-core`) as test-scoped dependencies so that `mvn test` runs the unit tests.

#### Scenario: Dependencies resolve
- **WHEN** `mvn test` is run on the `judo-ui-playwright-e2e-template` module
- **THEN** JUnit 5 and Mockito classes SHALL be available on the test classpath

### Requirement: visualElementName short name

`visualElementName(element, false)` SHALL return the last segment of a `::` separated name in camelCase (first letter lowercase).

#### Scenario: Simple name without separator
- **WHEN** `visualElementName(element, false)` is called with `element.getName()` returning `"save"`
- **THEN** the result SHALL be `"save"`

#### Scenario: Name with namespace separator
- **WHEN** `visualElementName(element, false)` is called with `element.getName()` returning `"entity::fieldName"`
- **THEN** the result SHALL be `"fieldName"`

#### Scenario: Name with multiple separators
- **WHEN** `visualElementName(element, false)` is called with `element.getName()` returning `"a::b::myField"`
- **THEN** the result SHALL be `"myField"`

### Requirement: visualElementName expanded name

`visualElementName(element, true)` SHALL join all segments of a `::` separated name in camelCase (each segment capitalized, first letter of result lowercase).

#### Scenario: Expanded name with two segments
- **WHEN** `visualElementName(element, true)` is called with `element.getName()` returning `"entity::name"`
- **THEN** the result SHALL be `"entityName"`

#### Scenario: Expanded name with single segment
- **WHEN** `visualElementName(element, true)` is called with `element.getName()` returning `"save"`
- **THEN** the result SHALL be `"save"` (same as short name since there is only one segment)

### Requirement: containerName PascalCase conversion

`containerName(element)` SHALL join all segments of a `::` separated name in PascalCase (each segment capitalized).

#### Scenario: Two-segment name
- **WHEN** `containerName(element)` is called with `element.getName()` returning `"my::page"`
- **THEN** the result SHALL be `"MyPage"`

#### Scenario: Single-segment name
- **WHEN** `containerName(element)` is called with `element.getName()` returning `"dashboard"`
- **THEN** the result SHALL be `"Dashboard"`

### Requirement: getXMIID null safety

`getXMIID(element)` SHALL return an empty string when the element is null or has no resource, and the XMI ID string otherwise.

#### Scenario: Null element
- **WHEN** `getXMIID(null)` is called
- **THEN** the result SHALL be `""`

#### Scenario: Element with no resource
- **WHEN** `getXMIID(element)` is called and `element.eResource()` returns null
- **THEN** the result SHALL be `""`

#### Scenario: Element with valid XMI resource
- **WHEN** `getXMIID(element)` is called and the XMI resource returns `"xmi-123"` for this element
- **THEN** the result SHALL be `"xmi-123"`

### Requirement: getTsObjectExport leaf node output

`getTsObjectExport()` SHALL emit leaf elements (no children) with `id` and `label` properties.

#### Scenario: Simple leaf element
- **WHEN** `getTsObjectExport(pageContainer)` is called with a container holding one leaf `Button` named `"save"` with label `"Save"` and XMI ID `"btn-1"`
- **THEN** the output SHALL contain `save: { id: "btn-1", label: "Save" }`

### Requirement: getTsObjectExport branch node output

`getTsObjectExport()` SHALL emit branch elements (with children) with `_id`, `_label`, and nested child properties.

#### Scenario: Container with nested children
- **WHEN** `getTsObjectExport(pageContainer)` is called with a container holding a nested `Container` named `"group"` that itself contains a leaf `Button` named `"ok"`
- **THEN** the output SHALL contain `group: { _id: "...", _label: "...", ok: { id: "...", label: "..." } }`

### Requirement: getTsObjectExport BinaryTypeInput suffix generation

Leaf elements that are `BinaryTypeInput` instances SHALL emit additional suffixed ID properties: `download`, `upload`, `view`, `remove`.

#### Scenario: BinaryTypeInput leaf
- **WHEN** `getTsObjectExport()` processes a `BinaryTypeInput` leaf with XMI ID `"bin-1"`
- **THEN** the output SHALL contain `download: "bin-1-download"`, `upload: "bin-1-upload"`, `view: "bin-1-view"`, `remove: "bin-1-remove"`

### Requirement: getTsObjectExport Filter suffix generation

Leaf elements that are `Filter` instances SHALL emit additional suffixed ID properties: `dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close`.

#### Scenario: Filter leaf
- **WHEN** `getTsObjectExport()` processes a `Filter` leaf with XMI ID `"flt-1"`
- **THEN** the output SHALL contain `dialogTitle: "flt-1-dialog-title"`, `actionCancel: "flt-1-action-cancel"`, `actionClearAll: "flt-1-action-clear-all"`, `actionApply: "flt-1-action-apply"`, `close: "flt-1-close"`

### Requirement: getTsObjectExport Tab element

Tab elements SHALL emit a `tab` property with the XMI ID suffixed by `-tab`.

#### Scenario: Tab container
- **WHEN** `getTsObjectExport()` processes a `TabController` with a `Tab` whose element has XMI ID `"tab-1"`
- **THEN** the output SHALL contain `tab: "tab-1-tab"` in the tab element's branch object

### Requirement: getTsObjectExport duplicate name resolution

When two sibling elements have the same short name, `getTsObjectExport()` SHALL use expanded names (all segments joined) to avoid collisions.

#### Scenario: Two siblings with same short name
- **WHEN** a container has two leaf children both with short name `"name"` but FQ names `"entity::name"` and `"related::name"`
- **THEN** the output SHALL use `entityName` and `relatedName` as property keys

### Requirement: getTsObjectExport category partitioning

Table children SHALL be partitioned into category sub-objects: `columns`, `filters`, `toolbarActions`, `rowActions`. Container action button groups SHALL be partitioned into `actions`.

#### Scenario: Table with columns and filters
- **WHEN** `getTsObjectExport()` processes a `Table` with columns and filters
- **THEN** the output SHALL contain `columns: { ... }` and `filters: { ... }` sub-objects

#### Scenario: Container with action button group
- **WHEN** `getTsObjectExport()` processes a `Container` with an action button group containing a button
- **THEN** the output SHALL contain `actions: { ... }` sub-object

### Requirement: sortedPageContainers ordering

`sortedPageContainers(application)` SHALL return page containers sorted by fully qualified name.

#### Scenario: Multiple page containers
- **WHEN** `sortedPageContainers(application)` is called with containers having FQ names `"Zebra"`, `"Alpha"`, `"Middle"`
- **THEN** they SHALL be returned in order `["Alpha", "Middle", "Zebra"]`

### Requirement: Root node format

The root `PageContainer` SHALL be emitted as `export const <PascalCaseName> = { _id: "...", _label: "...", ... };`.

#### Scenario: Root export statement
- **WHEN** `getTsObjectExport(pageContainer)` is called with a container named `"my::page"`
- **THEN** the output SHALL start with `export const MyPage = {` and end with `};`
