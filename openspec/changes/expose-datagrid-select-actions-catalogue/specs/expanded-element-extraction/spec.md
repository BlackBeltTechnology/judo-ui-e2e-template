## MODIFIED Requirements

### Requirement: Tables emit DataGrid row-select / header-select testid anchors

The generator SHALL emit a synthetic `selectActions` sub-object on every `Table` branch node in the generated `VisualElementIds.ts`. The sub-object SHALL contain exactly two leaves — `selectRow` and `selectAll` — each shaped as documented below.

- The `selectRow` leaf SHALL be shaped `{ idPrefix, label }`. Its `idPrefix` value SHALL be deterministically derived from the `Table` element's XMI ID as `<tableXmiId>-select-row-` (literal trailing dash included). The field is named `idPrefix` (NOT `id`) because the per-row DOM testid is a TEMPLATE — spec authors compose the full testid by appending a row identifier (e.g. ``getByTestId(`${T.selectActions.selectRow.idPrefix}${rowId}`)``).
- The `selectAll` leaf SHALL be shaped `{ id, label }`. Its `id` value SHALL be `<tableXmiId>-select-all` (a single fixed string — one header per Table).
- The `label` values SHALL be `"Select row"` and `"Select all rows"` respectively. These are descriptive metadata for spec-author documentation, not faithful copies of any rendered DOM string (see design.md Decision D4).

The `selectActions` block SHALL be emitted regardless of whether the `Table` has `checkboxSelection` enabled at runtime; runtime checkbox-selection state is context-dependent and cannot be statically determined from the EMF model. Unused leaves are accepted as harmless per the existing `editActions` and `BinaryTypeInput` precedents (which unconditionally emit their leaf set regardless of runtime rendering).

The `selectActions` block SHALL NOT be emitted on non-`Table` branch nodes (e.g. `Container`, `TabController`, `ButtonGroup`).

#### Scenario: Table branch node with no other children emits selectActions block

- **GIVEN** a `PageContainer` whose only child is a `Table` with XMI ID `"tbl-1"`, empty columns and filters, and no table or row action button groups
- **WHEN** the generator runs
- **THEN** the generated branch node for the table SHALL contain a sub-object exactly of the form (whitespace not significant):
  ```ts
  selectActions: {
    selectRow: { idPrefix: "tbl-1-select-row-", label: "Select row" },
    selectAll: { id:       "tbl-1-select-all",     label: "Select all rows" }
  }
  ```
- **AND** the `selectRow.idPrefix` literal SHALL, when concatenated with a runtime row identifier, equal the React template's per-row DataGrid checkbox `data-testid`.
- **AND** the `selectAll.id` literal SHALL equal the React template's header DataGrid checkbox `data-testid`.

#### Scenario: selectActions appears alongside columns / filters / toolbarActions / rowActions / editActions on a fully-populated Table

- **GIVEN** a `Table` with XMI ID `"tbl-2"` that has at least one `Column`, one `Filter`, one toolbar action `Button`, and one row action `Button`
- **WHEN** the generator runs
- **THEN** the generated branch node SHALL contain ALL six sub-objects: `columns`, `filters`, `toolbarActions`, `rowActions`, `editActions`, AND `selectActions`
- **AND** the `selectActions` sub-object SHALL retain the exact shape (`selectRow` with `idPrefix`, `selectAll` with `id`) and suffix conventions defined in the previous scenario.

#### Scenario: selectActions NOT emitted on non-Table branch nodes

- **GIVEN** a `PageContainer` whose only child is a `Container` (a branch node that is not a `Table`) containing one `Button`
- **WHEN** the generator runs
- **THEN** the generated output SHALL NOT contain any `selectActions: {` substring anywhere in the `Container` branch node.

**NOTE** — `id` / `idPrefix` suffixes (`-select-row-` and `-select-all`) are the source of truth. The React template emits these via a custom `baseCheckbox` passed through `slots` / `slotProps` on the MUI DataGrid, at `components/table/LazyTable.tsx.hbs:~675-680` and `components/table/EagerTable.tsx.hbs:~520-525`. Both render sites are added by the companion change `judo-ui-react-template/openspec/changes/testid-datagrid-row-select-checkboxes/`. The `uniqueId` prop powering both literals is sourced from `containers/widget-fragments/table.hbs` as `{{ getXMIID child }}` — the same XMI ID this catalogue uses for the `Table`'s `_id`. If the React template ever renames a suffix, both the React-template-side unit test and this catalogue-side test (`VisualElementHelperTest#tableSelectActionsBlock`) must be updated in lock-step; otherwise downstream `getByTestId(...)` calls fail with "no element found" (audit finding F3 in `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md`, ~120 spec sites).
