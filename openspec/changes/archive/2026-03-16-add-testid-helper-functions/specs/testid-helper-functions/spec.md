## ADDED Requirements

### Requirement: TypeScript interfaces for VisualElementIds node shapes
The generated `testIdHelpers.ts` SHALL export interfaces matching the object shapes produced by `VisualElementHelper.java`: `VeidLeaf` (with `id` and `label`), `VeidBranch` (with `_id`, `_label`, optional `tab`, and an index signature for children), `VeidBinaryLeaf` (extending `VeidLeaf` with `download`, `upload`, `view`, `remove`), `VeidFilterLeaf` (extending `VeidLeaf` with `dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close`), and a union type `VeidNode`.

#### Scenario: Leaf interface matches generated output
- **WHEN** a VisualElementIds leaf node has properties `id` and `label`
- **THEN** it SHALL be assignable to the `VeidLeaf` interface without type errors

#### Scenario: Branch interface matches generated output
- **WHEN** a VisualElementIds branch node has properties `_id`, `_label`, and nested children
- **THEN** it SHALL be assignable to the `VeidBranch` interface without type errors

#### Scenario: Binary leaf interface matches generated output
- **WHEN** a VisualElementIds binary input node has properties `id`, `label`, `download`, `upload`, `view`, `remove`
- **THEN** it SHALL be assignable to the `VeidBinaryLeaf` interface without type errors

#### Scenario: Filter leaf interface matches generated output
- **WHEN** a VisualElementIds filter node has properties `id`, `label`, `dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close`
- **THEN** it SHALL be assignable to the `VeidFilterLeaf` interface without type errors

### Requirement: Core locator function
The helper SHALL provide a `locateByTestId(scope, node)` function that accepts a `Page | Locator` scope and a `VeidLeaf` or `VeidBranch` node, returning a Playwright `Locator` using `scope.getByTestId()` with the node's `id` (for leaves) or `_id` (for branches).

#### Scenario: Locate a leaf element
- **WHEN** `locateByTestId(page, { id: "xmi-123", label: "Name" })` is called
- **THEN** it SHALL return `page.getByTestId("xmi-123")`

#### Scenario: Locate a branch element
- **WHEN** `locateByTestId(page, { _id: "xmi-456", _label: "Group" })` is called
- **THEN** it SHALL return `page.getByTestId("xmi-456")`

### Requirement: Primitive field helpers
The helper SHALL provide functions to fill, clear, and assert values on text/numeric input fields located by their `data-testid`.

#### Scenario: Fill a field by testId
- **WHEN** `fillFieldByTestId(page, node, "hello")` is called with a VeidLeaf node
- **THEN** it SHALL locate the element via `getByTestId(node.id)`, click it, fill with "hello", and assert the value is "hello"

#### Scenario: Clear a field by testId
- **WHEN** `clearFieldByTestId(page, node)` is called with a VeidLeaf node
- **THEN** it SHALL locate the element via `getByTestId(node.id)`, select its text, and clear it

#### Scenario: Assert a field value by testId
- **WHEN** `assertFieldValueByTestId(page, node, "expected")` is called
- **THEN** it SHALL assert that the element located by `getByTestId(node.id)` has value "expected"

### Requirement: Checkbox helpers
The helper SHALL provide functions to set and assert checkbox state by `data-testid`.

#### Scenario: Check a checkbox by testId
- **WHEN** `setCheckboxByTestId(page, node, true)` is called
- **THEN** it SHALL locate the checkbox via `getByTestId(node.id)`, check it, and assert it is checked

#### Scenario: Uncheck a checkbox by testId
- **WHEN** `setCheckboxByTestId(page, node, false)` is called
- **THEN** it SHALL locate the checkbox via `getByTestId(node.id)`, uncheck it, and assert it is not checked

#### Scenario: Assert checkbox state by testId
- **WHEN** `assertCheckboxByTestId(page, node, true)` is called
- **THEN** it SHALL assert the checkbox located by `getByTestId(node.id)` is checked

### Requirement: Enum combobox helpers
The helper SHALL provide functions to select and assert enum combobox values by `data-testid`.

#### Scenario: Select an enum option by testId
- **WHEN** `selectEnumByTestId(page, scope, node, "OptionA")` is called
- **THEN** it SHALL locate the combobox via `getByTestId(node.id)`, open the dropdown, and select "OptionA"

#### Scenario: Assert enum value by testId
- **WHEN** `assertEnumByTestId(scope, node, "OptionA")` is called
- **THEN** it SHALL assert the combobox located by `getByTestId(node.id)` has value "OptionA"

### Requirement: Button/action click helpers
The helper SHALL provide functions to click buttons and actions by `data-testid`, with optional API response waiting.

#### Scenario: Simple click by testId
- **WHEN** `clickByTestId(page, node)` is called
- **THEN** it SHALL click the element located by `getByTestId(node.id)`

#### Scenario: Click with API wait by testId
- **WHEN** `clickByTestIdWithWait(page, apiHelper, node, /.*list$/)` is called
- **THEN** it SHALL click the element and wait for a response matching the regex pattern

### Requirement: Tab navigation helper
The helper SHALL provide a function to switch tabs using the `tab` property of a `VeidBranch` node.

#### Scenario: Switch to a tab by testId
- **WHEN** `switchTabByTestId(page, node)` is called with a VeidBranch that has `tab: "xmi-789-tab"`
- **THEN** it SHALL click the element located by `getByTestId("xmi-789-tab")`

### Requirement: Container scoping helper
The helper SHALL provide a function to return a Playwright Locator scoped to a branch element's `data-testid`, enabling nested operations.

#### Scenario: Scope to a container by testId
- **WHEN** `getContainerByTestId(page, branchNode)` is called
- **THEN** it SHALL return `page.getByTestId(branchNode._id)` as a scoped Locator

### Requirement: Visibility and state assertion helpers
The helper SHALL provide functions to assert element visibility and enabled/disabled state by `data-testid`.

#### Scenario: Assert element is visible
- **WHEN** `assertVisibleByTestId(page, node)` is called
- **THEN** it SHALL assert that the element located by testId is visible

#### Scenario: Assert element is hidden
- **WHEN** `assertHiddenByTestId(page, node)` is called
- **THEN** it SHALL assert that the element located by testId is hidden

#### Scenario: Assert element is enabled
- **WHEN** `assertEnabledByTestId(page, node)` is called
- **THEN** it SHALL assert that the element located by testId is enabled

#### Scenario: Assert element is disabled
- **WHEN** `assertDisabledByTestId(page, node)` is called
- **THEN** it SHALL assert that the element located by testId is disabled

### Requirement: Filter dialog helpers
The helper SHALL provide functions to interact with filter dialog sub-elements using the suffixed IDs from `VeidFilterLeaf` nodes.

#### Scenario: Apply filter by testId
- **WHEN** `applyFilterByTestId(page, apiHelper, filterNode)` is called
- **THEN** it SHALL click the element located by `getByTestId(filterNode.actionApply)` and wait for an API response

#### Scenario: Clear all filters by testId
- **WHEN** `clearFilterByTestId(page, filterNode)` is called
- **THEN** it SHALL click the element located by `getByTestId(filterNode.actionClearAll)`

#### Scenario: Close filter dialog by testId
- **WHEN** `closeFilterByTestId(page, filterNode)` is called
- **THEN** it SHALL click the element located by `getByTestId(filterNode.close)`

### Requirement: Generated TypeScript is syntactically valid
The generated `testIdHelpers.ts` SHALL be valid TypeScript that passes `pnpm install` (which includes type checking) in the integration test.

#### Scenario: Integration test passes
- **WHEN** `mvn clean install` is run on the e2e template itest module
- **THEN** the build SHALL succeed, including the `pnpm install` step on the generated Playwright project
