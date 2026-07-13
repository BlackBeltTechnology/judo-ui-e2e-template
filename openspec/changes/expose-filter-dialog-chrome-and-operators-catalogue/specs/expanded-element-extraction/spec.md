## MODIFIED Requirements

### Requirement: Filter leaves emit dialog-chrome wrapper testids

The generator SHALL emit each `Filter` model element as a leaf node containing the standard `id` and `label` properties PLUS six suffix-derived sibling testids: `dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close`, AND `addNewFilter`. Each sibling value SHALL be deterministically derived from the `Filter` element's XMI ID with the corresponding suffix:

- `dialogTitle` → `"<filterXmiId>-dialog-title"`
- `actionCancel` → `"<filterXmiId>-action-cancel"`
- `actionClearAll` → `"<filterXmiId>-action-clear-all"`
- `actionApply` → `"<filterXmiId>-action-apply"`
- `close` → `"<filterXmiId>-close"`
- `addNewFilter` → `"<filterXmiId>-add-new-filter"`

The `addNewFilter` sibling is the addition introduced by this change; the other five siblings continue to be emitted exactly as before. All six SHALL match the React template's runtime-rendered `data-testid` values on the corresponding dialog-chrome elements.

#### Scenario: Filter leaf exposes addNewFilter alongside the existing five sibling testids

- **GIVEN** a `PageContainer` whose tree contains a `Filter` model element with XMI ID `"filter-1"` and label `"My Filter"`
- **WHEN** the generator runs
- **THEN** the generated leaf node for this Filter SHALL contain (whitespace not significant):
  ```ts
  {
    id: "filter-1",
    label: "My Filter",
    dialogTitle: "filter-1-dialog-title",
    actionCancel: "filter-1-action-cancel",
    actionClearAll: "filter-1-action-clear-all",
    actionApply: "filter-1-action-apply",
    close: "filter-1-close",
    addNewFilter: "filter-1-add-new-filter"
  }
  ```
- **AND** the `addNewFilter` value SHALL match the React template's `data-testid` interpolation `{\`${id}-add-new-filter\`}` on the per-Filter Add-new-filter DropdownButton wrapper (shipped by the companion change `judo-ui-react-template/openspec/changes/testid-filter-dialog-chrome-and-operators/`).

#### Scenario: addNewFilter is derived from the Filter's XMI ID with the suffix '-add-new-filter'

- **GIVEN** two distinct `Filter` model elements with XMI IDs `"filter-A"` and `"filter-B"` respectively
- **WHEN** the generator runs
- **THEN** their respective leaf nodes SHALL contain `addNewFilter: "filter-A-add-new-filter"` and `addNewFilter: "filter-B-add-new-filter"` respectively
- **AND** the suffix `-add-new-filter` SHALL be byte-for-byte the only string appended after the Filter's XMI ID — no other interpolation, no additional namespace prefix, no truncation of the XMI ID.

**NOTE** — `addNewFilter` is per-Filter (model-derived), unlike the platform-universal operator testids exposed under `PlatformTestIds.filterDialog.operators.*`. Each column has its own Filter dialog with its own `<filterXmiId>-add-new-filter` button, so per-Filter scoping is the correct granularity. The suffix `-add-new-filter` is the source of truth for the DOM testid value emitted by the companion React-template change at the DropdownButton wrapper render site (exact file path to be confirmed in the companion change's design.md). If the React template ever renames the suffix, both the React-template-side unit test and this catalogue-side test (`VisualElementHelperTest#filterLeafExportsAddNewFilter`) must be updated in lock-step; otherwise downstream `getByTestId(<Filter>.addNewFilter)` calls fail with "no element found" (audit finding F9 in `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md`).
