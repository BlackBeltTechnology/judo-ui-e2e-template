## MODIFIED Requirements

### Requirement: Relation-field Tables emit inline action testid anchors

The generator SHALL emit a synthetic `fieldActions` sub-object on every `Table` branch node in the generated `VisualElementIds.ts` WHEN the `Table` is rendered as a relation-field (i.e. its `eContainer()` chain identifies an enclosing relation-field carrier — typically a non-`PageContainer` `Container` representing a form/view embedding). The sub-object SHALL contain exactly three leaves — `inlineCreate`, `openSelector`, `clearAll` — each shaped as `{ id, label }`. The `id` values SHALL be deterministically derived from the relation-field `Table` element's XMI ID with the suffixes `-inline-create`, `-open-selector`, `-clear-all`. The `label` values SHALL be the React template's IconButton tooltip/aria-label `defaultValue` strings for the corresponding actions: `"Create"`, `"Add"`, `"Clear"`.

The `fieldActions` block SHALL NOT be emitted on top-level table-page `Table` branch nodes (those whose immediate enclosing context is a `PageContainer` with no relation-field ancestor), because such Tables do not render the inline IconButtons in `components/widgets/Tags.tsx.hbs`.

The `fieldActions` block SHALL NOT contain a `view` leaf. The view IconButton in `Tags.tsx.hbs` is rendered from an `OpenPageAction` whose model-derived testid is already exported by the catalogue via the per-button enumeration on the relation-field Table's enclosing container — that existing anchor is the canonical view-button locator.

#### Scenario: Relation-field Table emits fieldActions block

- **GIVEN** a relation-field `Table` with XMI ID `"fld-1"`, empty columns and filters, no table or row action button groups, whose `eContainer()` chain contains a relation-field carrier ancestor (e.g. `RelationFeatureTable`)
- **WHEN** the generator runs
- **THEN** the generated branch node for the table SHALL contain a sub-object exactly of the form (whitespace not significant):
  ```ts
  fieldActions: {
    inlineCreate: { id: "fld-1-inline-create", label: "Create" },
    openSelector: { id: "fld-1-open-selector", label: "Add" },
    clearAll:     { id: "fld-1-clear-all",    label: "Clear" }
  }
  ```
- **AND** the three `id` literals SHALL match the React template's runtime-rendered `data-testid` values for the inline create / open selector / clear all IconButtons in `components/widgets/Tags.tsx.hbs` on this same field.

#### Scenario: Regular table-page Table does NOT emit fieldActions block

- **GIVEN** a `Table` with XMI ID `"tbl-page-1"` whose `eContainer()` chain terminates at a `PageContainer` with no relation-field carrier ancestor (i.e. a top-level table-page Table)
- **WHEN** the generator runs
- **THEN** the generated branch node for the table SHALL NOT contain a `fieldActions: {` substring
- **AND** any other existing sub-objects (`columns`, `filters`, `toolbarActions`, `rowActions`, `editActions`) on this same table-page Table SHALL remain unchanged.

#### Scenario: fieldActions coexists with editActions / columns / filters / toolbarActions / rowActions on a fully-populated relation-field Table

- **GIVEN** a relation-field `Table` with XMI ID `"fld-2"` that has at least one `Column`, one `Filter`, one toolbar action `Button`, one row action `Button`, AND whose `eContainer()` chain marks it as a relation-field
- **WHEN** the generator runs
- **THEN** the generated branch node SHALL contain ALL six sub-objects: `columns`, `filters`, `toolbarActions`, `rowActions`, `editActions` (from F11), AND `fieldActions`
- **AND** the `fieldActions` sub-object SHALL retain the exact shape and id-suffix conventions defined in the first scenario
- **AND** the `editActions` sub-object SHALL retain its F11-defined shape (`edit` / `save` / `cancel` leaves with `-row-edit` / `-row-save` / `-row-cancel` suffixes).

**NOTE** — `id` suffixes (`-inline-create` / `-open-selector` / `-clear-all`) are the source of truth. The React template emits these via `` `${id}-inline-create` `` template literals on the three IconButtons in `components/widgets/Tags.tsx.hbs`, where `${id}` is the relation-field `Table`'s XMI ID — the same identifier this catalogue uses for the `Table`'s `_id`. The DOM-side emission is shipped by the companion change `judo-ui-react-template/openspec/changes/testid-tabular-reference-field-actions/`; this catalogue change is gated on that DOM change shipping (or co-merging). If the React template ever renames a suffix, both the React-template-side unit test and this catalogue-side test (`VisualElementHelperTest#relationFieldTableFieldActionsBlock`) must be updated in lock-step; otherwise downstream `getByTestId(<Table>.fieldActions.{inlineCreate|openSelector|clearAll}.id)` calls fail with "no element found" (audit finding F6 in `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md`).

**NOTE — view button exclusion** — Spec authors searching for `fieldActions.view` will NOT find such a leaf. The fourth IconButton in `Tags.tsx.hbs` (ArrowForward icon, navigates to the selected target's view page) is rendered from an `OpenPageAction` model element; its testid is exported by the catalogue's existing per-button enumeration on the relation-field Table's enclosing container. That existing `OpenPageAction`-derived anchor is the canonical view-button locator. See `design.md` D3 for the full rationale.

**NOTE — fallback policy** — If `isRelationField(...)` detection proves unreliable in practice (the `eContainer()` chain fails to cleanly distinguish relation-field from table-page Tables in some judo-meta-ui model shapes), this Requirement may be relaxed in a follow-up change to permit unconditional emission on every `Table`, mirroring the `editActions` (F11) policy. Such a follow-up would convert the second scenario above ("Regular table-page Table does NOT emit") into an OPTIONAL clause. This change does NOT enact that fallback — it documents the option only.
