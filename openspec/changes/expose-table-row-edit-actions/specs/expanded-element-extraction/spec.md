## MODIFIED Requirements

### Requirement: Tables emit inline-edit row-action testids

The generator SHALL emit a synthetic `editActions` sub-object on every `Table` branch node in the generated `VisualElementIds.ts`. The sub-object SHALL contain exactly three leaves — `edit`, `save`, `cancel` — each shaped as `{ id, label }`. The `id` values SHALL be deterministically derived from the `Table` element's XMI ID with the suffixes `-row-edit`, `-row-save`, `-row-cancel`. The `label` values SHALL be the React template's `defaultValue` strings for the corresponding `t(...)` calls: `"Edit"`, `"Save"`, `"Undo / Cancel"`.

The `editActions` block SHALL be emitted regardless of whether the `Table` is editable at runtime; runtime editability is context-dependent and cannot be statically determined from the EMF model. Unused leaves are accepted as harmless per the existing `BinaryTypeInput` precedent (which unconditionally emits `download` / `upload` / `view` / `remove` regardless of whether the runtime renders all four).

The `editActions` block SHALL NOT be emitted on non-`Table` branch nodes (e.g. `Container`, `TabController`, `ButtonGroup`).

#### Scenario: Table branch node with no other children emits editActions block

- **GIVEN** a `PageContainer` whose only child is a `Table` with XMI ID `"tbl-1"`, empty columns and filters, and no table or row action button groups
- **WHEN** the generator runs
- **THEN** the generated branch node for the table SHALL contain a sub-object exactly of the form (whitespace not significant):
  ```ts
  editActions: {
    edit:   { id: "tbl-1-row-edit",   label: "Edit" },
    save:   { id: "tbl-1-row-save",   label: "Save" },
    cancel: { id: "tbl-1-row-cancel", label: "Undo / Cancel" }
  }
  ```
- **AND** the three `id` literals SHALL match the React template's runtime-rendered `data-testid` values for the inline-edit Edit / Save / Cancel buttons on this same table.

#### Scenario: editActions appears alongside columns / filters / toolbarActions / rowActions on a fully-populated Table

- **GIVEN** a `Table` with XMI ID `"tbl-2"` that has at least one `Column`, one `Filter`, one toolbar action `Button`, and one row action `Button`
- **WHEN** the generator runs
- **THEN** the generated branch node SHALL contain ALL five sub-objects: `columns`, `filters`, `toolbarActions`, `rowActions`, AND `editActions`
- **AND** the `editActions` sub-object SHALL retain the exact shape and id-suffix conventions defined in the previous scenario.

#### Scenario: editActions NOT emitted on non-Table branch nodes

- **GIVEN** a `PageContainer` whose only child is a `Container` (a branch node that is not a `Table`) containing one `Button`
- **WHEN** the generator runs
- **THEN** the generated output SHALL NOT contain any `editActions: {` substring anywhere in the `Container` branch node.

**NOTE** — `id` suffixes (`-row-edit` / `-row-save` / `-row-cancel`) are the source of truth. The React template emits these via `` `${uniqueId}-row-edit` `` template literals at `components/table/LazyTable.tsx.hbs:263,276,288` and `components/table/EagerTable.tsx.hbs:220,233,245`, surfaced to DOM as `<Button data-testid={a.id}>` in `components/table/table-row-actions.tsx.hbs:79`. The `uniqueId` prop is sourced from `containers/widget-fragments/table.hbs:40,61` as `{{ getXMIID child }}` — the same XMI ID this catalogue uses for the `Table`'s `_id`. If the React template ever renames a suffix, both the React-template-side unit test and this catalogue-side test (`VisualElementHelperTest#tableEditActionsBlock`) must be updated in lock-step; otherwise downstream `getByTestId(<Table>.editActions.{edit|save|cancel}.id)` calls fail with "no element found" (audit finding F11 in `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md`).
