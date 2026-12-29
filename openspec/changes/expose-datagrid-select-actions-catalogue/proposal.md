## Why

The companion DOM-side change `judo-ui-react-template/openspec/changes/testid-datagrid-row-select-checkboxes/` adds two stable, model-anchored `data-testid` strings to every MUI DataGrid checkbox-selection rendering — one per-row, one on the header — by passing a custom `baseCheckbox` via `slots` / `slotProps` on `LazyTable`/`EagerTable`. After that change ships:

- Per-row checkbox cell carries `` data-testid=`${uniqueId}-select-row-${rowId}` ``
- Header checkbox cell carries `` data-testid=`${uniqueId}-select-all` ``

where `uniqueId` is sourced from `containers/widget-fragments/table.hbs` as `{{ getXMIID child }}` — i.e. the `Table` model element's XMI ID, the same ID the catalogue already uses for `_id` on the `Table` branch node. The render sites are `components/table/LazyTable.tsx.hbs:~675-680` and `components/table/EagerTable.tsx.hbs:~520-525`, in the `slotProps.baseCheckbox` / `slots.baseCheckbox` block.

These DOM testids are deterministic suffix-derivations of the Table's own XMI ID. They are not yet exposed by the catalogue.

The downstream Playwright canonization audit (`/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §F3) lists ~120 spec sites currently selecting DataGrid row checkboxes via `getByRole('checkbox')` + `:nth(...)` or `aria-label`. F3 is a two-sided fix: a small `slotProps.baseCheckbox` patch on the React-template side (the companion change above) and a small `VisualElementHelper.java` extension on this catalogue side — identical in shape to the F11 `editActions` precedent (`expose-table-row-edit-actions`).

| Finding | Sites blocked | Description |
|---|---:|---|
| **F3 — DataGrid row-select / select-all checkboxes** | ~120 | `<tableXmiId>-select-row-<rowId>` per visible row + `<tableXmiId>-select-all` on the header, on every `checkboxSelection` table |

## What Changes

Single Class I change to this repo (the React-template patch lives in its own openspec change). Extends the existing `expanded-element-extraction` capability with one new MODIFIED requirement covering `Table` branch nodes.

### Emit `selectActions` sub-object on every `Table` branch node

- In `VisualElementHelper.java`, the `Table` branch node emission gains a new sub-object alongside the existing `columns` / `filters` / `toolbarActions` / `rowActions` / `editActions` categorisations:

```ts
selectActions: {
  selectRow: { idPrefix: "<tableXmiId>-select-row-", label: "Select row" },
  selectAll: { id:       "<tableXmiId>-select-all",     label: "Select all rows" }
},
```

  - `selectRow` exposes `idPrefix` (NOT `id`) because the per-row testid is a TEMPLATE — spec authors compose the full testid as `` `${SomeTable.selectActions.selectRow.idPrefix}${rowIdentifier}` ``. The naming convention `idPrefix` makes the compose-step self-documenting.
  - `selectAll` exposes `id` because it is a single fixed value (one header per Table).

- The `selectActions` block is emitted for **every** `Table` element regardless of whether the table has `checkboxSelection` enabled at runtime. Justification:
  - `checkboxSelection` is a runtime prop on `LazyTable`/`EagerTable` that depends on call-site context and cannot be statically determined from the `Table` element alone in the EMF model.
  - Spec authors only address `selectActions.*` from specs exercising selection flows; on non-checkbox tables the testids simply do not appear in the DOM and `getByTestId` fails fast, matching the platform's existing fail-fast contract.
  - This mirrors the precedent set by `editActions` (`expose-table-row-edit-actions`) and `BinaryTypeInput`'s unconditional 4-suffix emission.

### What this change does NOT do

- Does **not** modify `judo-ui-react-template`. The target DOM testids are added by the companion change `judo-ui-react-template/openspec/changes/testid-datagrid-row-select-checkboxes/`. The two changes ship as a coordinated pair.
- Does **not** introduce a new top-level export, capability spec, or namespace. `selectActions` is a per-`Table` sub-object indistinguishable in shape from the existing `editActions`.
- Does **not** modify `editActions`, `columns`, `filters`, `toolbarActions`, or `rowActions` emission. Those remain unchanged.
- Does **not** gate emission on the `Table`'s `checkboxSelection` model attribute (mirrors `editActions`'s unconditional emission; unused leaves are harmless).
- Does **not** emit `selectActions` on `Container`s, `TabController`s, or `ButtonGroup`s — only on `Table` model elements.

## Capabilities

### Modified Capabilities

- **`expanded-element-extraction`** — One new MODIFIED requirement ("Tables emit DataGrid row-select / header-select testid anchors") locking the `selectActions` sub-object's shape and `idPrefix` / `id` naming distinction. Implementation extends `VisualElementHelper.java`'s existing `Table` branch handling in `generateTsChildren()`.

## Impact

- **`VisualElementHelper.java`**: ~6-line addition to `generateTsChildren()` — append the `selectActions` block to a `Table` branch node's nested content, parallel to the existing `editActions` synthetic block (lines ~244-272). No new helper method, no new public API.
- **`VisualElementHelperTest.java`**: one new test in `GetTsObjectExportTest` (`tableSelectActionsBlock`) asserting the two leaf entries appear with the correct suffix-derived testid literals and `idPrefix` vs `id` shape, plus the existing anti-drift assertion that no `selectActions` block appears on non-`Table` branch nodes.
- **Generated `VisualElementIds.ts`** in every actor: one new `selectActions: { ... }` sub-object per `Table` branch node. ~4-line addition per table. For `ActionGroupTest`'s god actor with ~80 tables, this adds ~320 lines.
- **Integration test** (`judo-ui-playwright-e2e-template-itest`): generated output continues to parse as valid TypeScript and pass `pnpm install`. The new sub-object uses literal strings only, no imports.
- **Downstream consumer (`BlackBeltTechnology/judo-tatami-tests`)**: no source change. After both this change AND the companion `testid-datagrid-row-select-checkboxes` ship, bump both template versions, regenerate, and back-pass ~120 selection-flow spec sites from `getByRole('checkbox').nth(...)` to `getByTestId(`${<table>.selectActions.selectRow.idPrefix}${rowId}`)` etc.
