## ADDED Requirements

### Requirement: Flex containers are included in the element tree
The generator SHALL include `Flex` elements in the visual element tree. Each Flex element SHALL appear as a branch node with `_id` and `_label` properties, containing its children.

#### Scenario: Flex container with child inputs
- **WHEN** a PageContainer has a Flex element containing two TextInput children
- **THEN** the generated TypeScript object SHALL include the Flex as a branch node with `_id` set to its XMI ID and both TextInput children nested inside it

#### Scenario: Nested Flex containers
- **WHEN** a Flex element contains another Flex element which contains an Input
- **THEN** both Flex elements SHALL appear in the tree with proper nesting, and the Input SHALL be a leaf inside the inner Flex

### Requirement: Table sub-components are grouped into categorized sub-objects
The generator SHALL partition a Table's children into named sub-objects: `toolbarActions`, `rowActions`, `columns`, and `filters`. Each sub-object SHALL contain only the elements from its respective source in the metamodel.

#### Scenario: Table with toolbar and row actions
- **WHEN** a Table has a TableActionButtonGroup with buttons "Create" and "Filter", and a RowActionButtonGroup with buttons "Delete" and "View"
- **THEN** the generated object for that table SHALL have a `toolbarActions` sub-object containing `create` and `filter` entries, and a `rowActions` sub-object containing `delete` and `view` entries

#### Scenario: Table with columns
- **WHEN** a Table has columns "Name" and "Status"
- **THEN** the generated object SHALL have a `columns` sub-object containing entries for each column with their XMI IDs

#### Scenario: Table with filters
- **WHEN** a Table has Filter elements
- **THEN** the generated object SHALL have a `filters` sub-object containing entries for each filter with their XMI IDs

#### Scenario: Table with no row actions
- **WHEN** a Table has no RowActionButtonGroup
- **THEN** the generated object SHALL omit the `rowActions` sub-object entirely (no empty object)

### Requirement: Page-level action buttons are grouped under actions
The generator SHALL collect buttons from PageContainer's and Container's `getActionButtonGroups()` into an `actions` sub-object at the appropriate level of the tree.

#### Scenario: Page container with save and cancel buttons
- **WHEN** a PageContainer has an ActionButtonGroup containing "Save" and "Cancel" buttons
- **THEN** the generated root object SHALL have an `actions` sub-object containing `save` and `cancel` entries with their XMI IDs

#### Scenario: Container with no action button groups
- **WHEN** a Container has no ActionButtonGroups
- **THEN** no `actions` sub-object SHALL appear for that container

### Requirement: Tab elements emit tab wrapper IDs
The generator SHALL emit each Tab's container element as a branch node. Each tab node SHALL include a `tab` property with the value `{elementXmiId}-tab`, matching the React template's `ModeledTabs.tsx.hbs` pattern.

#### Scenario: TabController with two tabs
- **WHEN** a TabController has tabs "Details" (element ID "God/.../Tab1") and "Relations" (element ID "God/.../Tab2")
- **THEN** the generated object SHALL include `details` and `relations` branch nodes, each with a `tab` property: `"God/.../Tab1-tab"` and `"God/.../Tab2-tab"` respectively, plus their nested content children

### Requirement: BinaryTypeInput emits suffixed sub-action IDs
The generator SHALL emit additional properties on `BinaryTypeInput` leaf nodes for each sub-action: `download`, `upload`, `view`, and `remove`. Each value SHALL be the element's XMI ID suffixed with `-download`, `-upload`, `-view`, and `-remove` respectively.

#### Scenario: Binary input with all sub-actions
- **WHEN** a BinaryTypeInput element has XMI ID "God/.../BinaryTypeInput1"
- **THEN** the generated leaf object SHALL contain:
  - `id: "God/.../BinaryTypeInput1"`
  - `download: "God/.../BinaryTypeInput1-download"`
  - `upload: "God/.../BinaryTypeInput1-upload"`
  - `view: "God/.../BinaryTypeInput1-view"`
  - `remove: "God/.../BinaryTypeInput1-remove"`

### Requirement: Filter elements emit suffixed dialog IDs
The generator SHALL emit additional properties on `Filter` leaf nodes for filter dialog sub-elements: `dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, and `close`. Each value SHALL be the element's XMI ID suffixed with `-dialog-title`, `-action-cancel`, `-action-clear-all`, `-action-apply`, and `-close` respectively.

#### Scenario: Filter with dialog sub-elements
- **WHEN** a Filter element has XMI ID "God/.../Filter1"
- **THEN** the generated leaf object SHALL contain:
  - `id: "God/.../Filter1"`
  - `dialogTitle: "God/.../Filter1-dialog-title"`
  - `actionCancel: "God/.../Filter1-action-cancel"`
  - `actionClearAll: "God/.../Filter1-action-clear-all"`
  - `actionApply: "God/.../Filter1-action-apply"`
  - `close: "God/.../Filter1-close"`

### Requirement: Existing leaf and branch node format is preserved
The generator SHALL continue to use `{ id, label }` for leaf nodes and `{ _id, _label, ...children }` for branch nodes. New categorized sub-objects and suffixed IDs are additions to this format, not replacements.

#### Scenario: Simple input element unchanged
- **WHEN** a TextInput element has no special sub-components
- **THEN** the generated leaf object SHALL contain exactly `id` and `label` properties, matching the current output format

#### Scenario: Branch node with mixed children
- **WHEN** a Container has both regular child inputs and ActionButtonGroups
- **THEN** the regular children SHALL appear inline (as today) and the action buttons SHALL appear under the `actions` sub-object, both within the same parent branch node

### Requirement: Generated TypeScript is syntactically valid
The generated `VisualElementIds.ts` SHALL be valid TypeScript that passes `pnpm install` (which includes type checking) in the integration test.

#### Scenario: Integration test passes
- **WHEN** `mvn clean install` is run on the e2e template project
- **THEN** the build SHALL succeed, including the itest module which runs `pnpm install` on the generated Playwright project

### Requirement: Duplicate name resolution applies within categories
The existing duplicate name resolution (using expanded names when short names collide) SHALL apply within each category sub-object independently. Names in different categories (e.g., a toolbar action "delete" and a row action "delete") SHALL NOT conflict because they are in separate sub-objects.

#### Scenario: Same-named buttons in different action groups
- **WHEN** a Table has a toolbar action named "export" and a row action also named "export"
- **THEN** each SHALL use its short name (`export`) within its respective sub-object (`toolbarActions.export` and `rowActions.export`) without triggering expanded name resolution
