## Context

Audit finding F3 (`/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §F3) covers ~120 spec sites that currently select DataGrid row checkboxes via `getByRole('checkbox').nth(...)` or `aria-label`. F3 is a two-sided fix:

1. **DOM side** — `judo-ui-react-template/openspec/changes/testid-datagrid-row-select-checkboxes/` patches `LazyTable.tsx.hbs` and `EagerTable.tsx.hbs` to pass a custom `baseCheckbox` via `slots` / `slotProps` that stamps `` data-testid=`${uniqueId}-select-row-${rowId}` `` per row and `data-testid=`${uniqueId}-select-all`` on the header.
2. **Catalogue side (THIS change)** — exposes those testids as `<Table>.selectActions.selectRow.idPrefix` + `<Table>.selectActions.selectAll.id` so spec authors don't hand-code the suffix conventions.

This change mirrors the F11 `editActions` precedent (`expose-table-row-edit-actions`) almost verbatim, with one notable shape difference: `selectRow` exposes `idPrefix` rather than `id` (see D1).

## Source-of-truth mapping (catalogue path ↔ DOM testid ↔ React template .hbs file:line)

Normative mapping for the `selectActions` sub-object. The catalogue leaf SHALL produce the testid literal in the right-hand column when rendered with a `Table` model element whose XMI ID is `<tableXmiId>`.

| Catalogue path | DOM testid pattern | React template source |
|---|---|---|
| `<Table>.selectActions.selectRow.idPrefix` + `<rowId>` | `<tableXmiId>-select-row-<rowId>` | `components/table/LazyTable.tsx.hbs:~675-680` (slot-prop block emitting per-cell testid via `baseCheckbox`), `components/table/EagerTable.tsx.hbs:~520-525` (same) |
| `<Table>.selectActions.selectAll.id` | `<tableXmiId>-select-all` | same render sites, header-cell branch of the same custom `baseCheckbox` component |

Both render sites are added by the companion change `judo-ui-react-template/openspec/changes/testid-datagrid-row-select-checkboxes/`. The catalogue tests in this repo MUST be kept in lock-step with that change's testid-suffix literals.

## Goals

1. Spec authors can address the per-row and select-all checkboxes via `getByTestId(`${<Table>.selectActions.selectRow.idPrefix}${rowId}`)` and `getByTestId(<Table>.selectActions.selectAll.id)` instead of `getByRole('checkbox').nth(...)` or `aria-label`.
2. The catalogue contract is locked by spec scenarios so a future React-template rename (e.g. `-select-row-` → `-row-select-`) fires a unit-test failure here before reaching downstream.
3. Implementation footprint stays minimal — single method, no new public API, no new template, no new capability. The change is a verbatim structural mirror of the existing `editActions` synthetic-block emission.

## Non-Goals

1. NOT exposing `tooltip` or `aria-label` text — the React template's `Checkbox` carries its own MUI `aria-label`, but the catalogue convention is to expose `id` (or `idPrefix`) + `label` only (mirrors `editActions` / `BinaryTypeInput` / `Filter`).
2. NOT introducing a `selectRow` helper FUNCTION (e.g. `selectRow(rowId: string): string`). The catalogue's existing convention is leaf objects with primitive fields only. Spec authors compose the full testid with a template literal at call site — a single line, self-documenting via the `idPrefix` field name.
3. NOT gating emission on the `Table.checkboxSelection` model attribute (no such attribute exists at the static layer; the runtime prop is set by the call site). Unused leaves are harmless and match the `editActions` precedent.
4. NOT addressing other audit findings in this change. F3 is scoped to DataGrid checkbox selection only.

## Decisions

### D1 — `selectRow` uses `idPrefix`; `selectAll` uses `id`

**Decision**: The `selectRow` leaf exposes a field named `idPrefix` (value: `"<tableXmiId>-select-row-"`, trailing dash included). The `selectAll` leaf exposes a field named `id` (value: `"<tableXmiId>-select-all"`, single fixed string).

**Rationale**: The per-row testid is a TEMPLATE — there is no single string the catalogue can hand back; the runtime row identifier is only known to spec authors at the call site. Naming the field `idPrefix` (not `id`) signals to spec authors that they MUST append a row identifier:

```ts
// Correct usage:
await page.getByTestId(`${UserTable.selectActions.selectRow.idPrefix}${user.__identifier}`).check();

// Header (single fixed testid):
await page.getByTestId(UserTable.selectActions.selectAll.id).check();
```

If the field were named `id` for both, spec authors might pass the prefix as-is to `getByTestId` and silently match nothing.

**Alternatives considered**:
- Use a static format string with a `{rowId}` placeholder, e.g. `"<tableXmiId>-select-row-{rowId}"`, requiring spec authors to call a `format(...)` helper. **Rejected** — spec authors strongly prefer direct template-literal concat (`` `${prefix}${id}` ``) over format-string parsing; the catalogue convention is to emit primitives only, no embedded parse syntax.
- Use a generator function `selectRow(rowId: string): string` baked into the catalogue. **Rejected** — breaks the catalogue's primitive-only convention (every existing leaf is a literal `{ id, label }` object); functions would require type-import gymnastics in spec files.
- Use the same field name `id` for both, document the template nature in a comment. **Rejected** — comments don't propagate to IDE tooltips at call sites; the field name is the only self-documenting channel.

`idPrefix` is unambiguous, parallels `id`, and reads naturally in template-literal concat.

### D2 — Sub-object name: `selectActions`

**Decision**: Use `selectActions` for the new sub-object key.

**Alternatives considered**:
- `selection` — shorter, but loses the `*Actions` suffix convention shared by `rowActions`, `toolbarActions`, `editActions`.
- `rowSelection` — emphasises per-row scope but the header `selectAll` is not per-row; would mislead.
- `checkboxes` — DOM-language; couples the catalogue to MUI implementation detail (Checkbox component). If MUI ever swaps for a toggle-switch the name becomes wrong.

`selectActions` parallels `editActions` (also synthetic, also per-Table, also a pair of related leaves), preserves the `*Actions` suffix convention, and reads cleanly in `<Table>.selectActions.selectAll`.

### D3 — Leaf names: `selectRow` / `selectAll`

**Decision**: Two leaf keys: `selectRow`, `selectAll`.

**Alternatives considered**:
- `row` / `all` — terse, but ambiguous (`<Table>.selectActions.all.id` reads as "all action IDs of this table").
- `single` / `all` — `single` doesn't capture the per-row semantic; selection is binary (selected/not), not single-vs-multi.
- `checkbox` / `checkboxAll` — DOM-language, see D2.

`selectRow` / `selectAll` matches the testid suffix literals (`-select-row-` / `-select-all`) — the suffix IS the source of truth.

### D4 — Label values

**Decision**: Use the strings `"Select row"` (for `selectRow`) and `"Select all rows"` (for `selectAll`).

**Rationale**: MUI's default `BaseCheckbox` does not carry an `aria-label` that spec authors would naturally read; the React-template-side companion change does not introduce one either (it only stamps `data-testid`). Therefore the `label` field here is descriptive metadata for spec-author documentation, NOT a faithful copy of any rendered string. The values mirror the QA-documentation conventions used in the audit report.

**Alternatives considered**:
- Omit `label` entirely — breaks the catalogue's `{ id, label }` shape convention shared by `editActions` / `BinaryTypeInput` / `Filter`.
- Copy MUI's internal default English (`"Select"`) — minimal information; spec authors can't disambiguate row-vs-header from `label` alone.

### D5 — Emission point in `generateTsChildren`

**Decision**: Emit the `selectActions` block immediately AFTER the existing `editActions` synthetic block in `generateTsChildren()` (lines ~244-272), inside the same `if (node.getElement() instanceof Table)` region. Both blocks share identical preconditions; emitting them sequentially keeps the diff minimal and the order in generated TS stable.

**Alternatives considered**:
- Emit before `editActions` — alphabetical (`selectActions` > `editActions`), but the catalogue ordering convention is "added in time", and `editActions` shipped first. Keeping insertion-order avoids churn in generated `VisualElementIds.ts`.
- Emit in a new dedicated method `appendSelectActions(...)`. **Rejected** as over-engineering for a 6-line block; the existing `editActions` emission is also inline.

### D6 — Anti-drift via unit test

**Decision**: Assert the exact `-select-row-` and `-select-all` suffix literals in the unit test, NOT regex or substring matches. Lock-step with the React-template-side test in `judo-ui-react-template`. If the React template ever renames a suffix, both repos' tests fail together and must be updated as a pair.

## Risks

| Risk | Mitigation |
|---|---|
| The React template's companion change renames a suffix (e.g. `-select-row-` → `-row-select-`) and this catalogue silently goes stale. | Unit test asserts exact literals. Operator-visible failure on next regenerate-and-run cycle. The two changes ship as a coordinated pair with matching suffix literals reviewed together. |
| `LazyTable.tsx.hbs` and `EagerTable.tsx.hbs` diverge on the suffix in the React-template-side change. | Pre-existing concern, not introduced here. Comment-only TODO in `VisualElementHelper.java` points at both .hbs files (mirrors the `editActions` precedent). |
| Spec authors misuse `idPrefix` (pass it raw to `getByTestId`). | The field name is the primary signal; in addition, IDE autocomplete on `selectActions.selectRow.` surfaces `idPrefix` (not `id`), nudging users toward correct template-literal concat. |
| Non-checkbox tables get useless `selectActions` leaves. | Documented as accepted; mirrors `editActions` / `BinaryTypeInput` precedent. Leaves are harmless — `getByTestId` fails fast when the DOM element is absent. |
| Future MUI version replaces `slotProps.baseCheckbox` with a different override mechanism, breaking the DOM-side emission while the catalogue still advertises the testids. | Out of scope here; this is a `judo-ui-react-template` concern. The catalogue's contract is "if you call the testid via this path, it points at the correct DOM element when present"; the DOM-side change is responsible for stamping. |

## Implementation sketch

In `VisualElementHelper.java`, inside `generateTsChildren(VisualElementNode node, String indent)`, in the existing Table-only synthetic-emission region (immediately after the `editActions` block at lines ~244-272), append:

```java
// F3: emit synthetic DataGrid row-select / header-select testid anchors on every Table.
// Source-of-truth mapping documented in
// `openspec/changes/expose-datagrid-select-actions-catalogue/design.md`,
// locked by `VisualElementHelperTest#tableSelectActionsBlock`.
// React-template render sites: components/table/LazyTable.tsx.hbs:~675-680
// and EagerTable.tsx.hbs:~520-525, added by the companion change
// `judo-ui-react-template/openspec/changes/testid-datagrid-row-select-checkboxes/`.
if (node.getElement() instanceof Table) {
    String tableId = getXMIID(node.getElement());
    sb.append(indent).append("selectActions: {\n");
    sb.append(indent).append("  selectRow: { idPrefix: \"").append(tableId).append("-select-row-\", label: \"Select row\" },\n");
    sb.append(indent).append("  selectAll: { id:       \"").append(tableId).append("-select-all\",     label: \"Select all rows\" }\n");
    sb.append(indent).append("},\n");
}
```

The block sits next to (and shares the `instanceof Table` guard pattern with) the existing `editActions` block. The existing trailing-comma strip in `renderChildNode` continues to handle the now-final `selectActions` entry naturally.
