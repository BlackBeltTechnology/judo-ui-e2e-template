## Why

The `judo-ui-react-template` emits three stable, model-anchored `data-testid` strings on every editable table's per-row inline-edit controls — Edit (pencil), Save (content-save), Cancel (undo / cancel). They are rendered as `<Button data-testid={a.id}>` in `components/table/table-row-actions.tsx.hbs:79`, where `a.id` is one of:

- `` `${uniqueId}-row-edit` ``
- `` `${uniqueId}-row-save` ``
- `` `${uniqueId}-row-cancel` ``

per `components/table/LazyTable.tsx.hbs:263,276,288` (mirrored in `EagerTable.tsx.hbs:220,233,245`). The `uniqueId` prop is sourced from `containers/widget-fragments/table.hbs:40,61` as `{{ getXMIID child }}` — i.e. the `Table` model element's XMI ID, the same ID the catalogue already uses for `_id` on the `Table` branch node.

These DOM testids **already exist and are stable** — they are deterministic suffix-derivations of the Table's own XMI ID. They are not exposed by the catalogue.

The downstream Playwright canonization audit (`/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §F11) attributed this gap to "MUI DataGrid inline-edit Save/Edit/Undo controls use `aria-label` only" and classified F11 as Class III (react-template-only fix requiring a MUI `GridActionsCellItem` wrapper). **This classification is incorrect.** Code reading (June 2026) confirms the controls are *not* MUI built-ins; they are custom `TableRowAction` entries in `LazyTable.tsx.hbs`/`EagerTable.tsx.hbs` already carrying suffix-derived testids. F11 is therefore Class I (catalogue-only), shippable in this repo with a small, well-scoped extension to `VisualElementHelper.java` — identical in shape to the existing `BinaryTypeInput` / `Filter` suffix-emission patterns.

| Finding | Sites blocked | Description |
|---|---:|---|
| **F11 — Inline-edit row controls** | ~30 | `<tableXmiId>-row-edit`, `<tableXmiId>-row-save`, `<tableXmiId>-row-cancel` on every `manyAggregation*` inline-edit flow |

## What Changes

Single Class I change (per the upstream-testid-fix workflow playbook). Extends the existing `expanded-element-extraction` capability with one new MODIFIED requirement covering `Table` branch nodes.

### Emit `editActions` sub-object on every `Table` branch node

- In `VisualElementHelper.java`, the `Table` branch node emission gains a new sub-object alongside the existing `columns` / `filters` / `toolbarActions` / `rowActions` categorisations:

```ts
editActions: {
  edit:   { id: "<tableXmiId>-row-edit",   label: "Edit" },
  save:   { id: "<tableXmiId>-row-save",   label: "Save" },
  cancel: { id: "<tableXmiId>-row-cancel", label: "Undo / Cancel" }
},
```

  - The three `label` values match the React template's `t(...)` `defaultValue` arguments at `LazyTable.tsx.hbs:266,278,290` / `EagerTable.tsx.hbs:223,235,247`, so spec authors can cross-check the catalogue against the rendered text in development without translating.

- The `editActions` block is emitted for **every** `Table` element regardless of whether the table is editable at runtime. Justification:
  - Editability is determined at runtime by the `editable` prop on `LazyTable`/`EagerTable`, which depends on call-site context (form vs view, container vs table-page) and cannot be statically determined from the `Table` element alone in the EMF model.
  - Spec authors only address `editActions.edit` / `.save` / `.cancel` from specs that exercise inline-edit flows; on non-editable tables the testid simply does not appear in the DOM and `getByTestId` fails fast, matching the platform's existing fail-fast contract.
  - This mirrors `BinaryTypeInput`'s unconditional `download` / `upload` / `view` / `remove` emission — those four suffixes always appear in the catalogue even when the runtime-rendered DOM contains only a subset (read-only fields suppress `upload`/`remove`).

### What this change does NOT do

- Does **not** modify `judo-ui-react-template`. The target DOM testids already exist there (`LazyTable.tsx.hbs:263,276,288`, `EagerTable.tsx.hbs:220,233,245`, `table-row-actions.tsx.hbs:79`).
- Does **not** introduce a new top-level export, capability spec, or namespace. `editActions` is a per-`Table` sub-object indistinguishable in shape from the existing `columns` / `filters` / `toolbarActions` / `rowActions` blocks.
- Does **not** reclassify F11 in the workflow playbook here — that update lives in `/home/balazs/Asztal/prompts/prompts/upstream-testid-fix-workflow.md`. This change closes F11 in source; the playbook update is a doc-only follow-up.
- Does **not** address other Cluster #3 items (F10 duplicate `TransferObjectTableCreateButton`, F14 DebouncedTextField race). Those remain Class III in `judo-ui-react-template`.
- Does **not** emit `editActions` on `Container`s or `ButtonGroup`s — only on `Table` model elements. The inline-edit controls only appear inside `LazyTable`/`EagerTable` renders.

## Capabilities

### Modified Capabilities

- **`expanded-element-extraction`** — One new MODIFIED requirement ("Tables emit inline-edit row-action testids") locking the `editActions` sub-object's shape and naming. Implementation extends `VisualElementHelper.java`'s existing `Table` branch handling.

## Impact

- **`VisualElementHelper.java`**: ~10-line addition to `renderChildNode()` — append the `editActions` block to a `Table` branch node's nested content before the trailing-comma strip step. No new helper method, no new public API.
- **`VisualElementHelperTest.java`**: one new test in `GetTsObjectExportTest` (`tableEditActionsBlock`) asserting the three leaf entries appear with the correct suffix-derived testids and labels. Anti-drift: also asserts no `editActions` block on non-`Table` branch nodes (e.g. `Container`, `TabController`).
- **Generated `VisualElementIds.ts`** in every actor: one new `editActions: { ... }` sub-object per `Table` branch node. ~6-line addition per table. For `ActionGroupTest`'s god actor with ~80 tables, this adds ~480 lines.
- **Integration test** (`judo-ui-playwright-e2e-template-itest`): generated output continues to parse as valid TypeScript and pass `pnpm install`. The new sub-object uses literal strings only, no imports.
- **Downstream consumer (`BlackBeltTechnology/judo-tatami-tests`)**: no source change. After this ships, bump the e2e-template version, regenerate, and back-pass ~30 inline-edit spec sites from `getByLabel('Save' | 'Edit' | 'Undo / Cancel')` to `getByTestId(<table>.editActions.save.id)` etc.
