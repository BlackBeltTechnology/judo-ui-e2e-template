## Why

Relation-field Tables (tabular reference fields rendered inside forms/views, NOT top-level table-pages) display up to four inline action IconButtons in `judo-ui-react-template`'s `components/widgets/Tags.tsx.hbs`:

- **Inline create** (`AddCircle` icon) — opens an inline-create dialog for an aggregated relation
- **Open selector** (`Add` icon) — opens a selector dialog for an aggregation/association
- **Clear all** (`Backspace` icon) — clears all selected entries
- **View** (`ArrowForward` icon) — navigates to the selected target's view page

The companion DOM-side change `judo-ui-react-template/openspec/changes/testid-tabular-reference-field-actions/` adds three `data-testid` attributes on the first three IconButtons in `Tags.tsx.hbs`:

- `` `${id}-inline-create` ``
- `` `${id}-open-selector` ``
- `` `${id}-clear-all` ``

where `${id}` is the relation-field Table's XMI ID — the same identifier this catalogue already uses for `_id` on the `Table` branch node. The **view** button is intentionally NOT covered by a new testid: it is rendered from an `OpenPageAction` whose existing model-derived testid is already exported by the per-button enumeration in the catalogue, so spec authors already have a canonical anchor for it.

These DOM testids are deterministic suffix-derivations of the relation-field Table's XMI ID — analogous in shape to F11's `-row-edit` / `-row-save` / `-row-cancel` suffixes. They are not exposed by the catalogue.

The downstream Playwright canonization audit (`/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §F6) attributes ~38 of ~75 audit sites (~50% convertibility) to this gap. F6 is **Class I-paired** — both the React template (DOM emission) and this catalogue (testid export) must change in lock-step. The DOM-side change ships in `judo-ui-react-template`; this proposal closes the catalogue side.

| Finding | Sites blocked | Description |
|---|---:|---|
| **F6 — Tabular reference field actions** | ~38 (~50% of 75) | `<fieldXmiId>-inline-create`, `<fieldXmiId>-open-selector`, `<fieldXmiId>-clear-all` on every relation-field Table |

## What Changes

Single Class I (catalogue-side) change paired with the upstream DOM emission. Extends the existing `expanded-element-extraction` capability with one MODIFIED requirement covering relation-field `Table` branch nodes.

### Emit `fieldActions` sub-object on relation-field `Table` branch nodes

- In `VisualElementHelper.java`, the `Table` branch node emission gains a new `fieldActions` sub-object — but ONLY when the `Table` is rendered as a relation-field (inside a form/view container), NOT when it is a top-level table-page.

```ts
fieldActions: {
  inlineCreate: { id: "<fieldXmiId>-inline-create", label: "Create" },
  openSelector: { id: "<fieldXmiId>-open-selector", label: "Add" },
  clearAll:     { id: "<fieldXmiId>-clear-all",    label: "Clear" }
},
```

- Relation-field detection is performed by a new private static helper `isRelationField(EObject)` that walks the element's `eContainer()` chain. If any ancestor implements a relation-field type (e.g. `RelationFeatureTable` or whatever judo-meta-ui exposes as the relation-field carrier), the Table is treated as a relation-field. If detection proves unreliable (see `design.md` Risks), the fallback is to emit `fieldActions` on every `Table` unconditionally, mirroring the `editActions` (F11) policy.

- The `view` leaf is intentionally NOT included in `fieldActions`. The view button is rendered from an `OpenPageAction` whose model-derived testid is already exported by the catalogue via the per-button enumeration on the relation-field Table's enclosing container. Spec authors address the view button via that existing canonical anchor.

### What this change does NOT do

- Does **not** modify `judo-ui-react-template`. The target DOM testids are added by the companion change `judo-ui-react-template/openspec/changes/testid-tabular-reference-field-actions/`. This catalogue change is gated on that DOM change shipping — without it, the new catalogue leaves resolve to testids that do not appear in the DOM and `getByTestId` fails fast.
- Does **not** add a `fieldActions.view` leaf — see rationale above and `design.md` D3.
- Does **not** emit `fieldActions` on table-page Tables (top-level `Table` whose immediate parent is a `PageContainer`). Those tables do not render the inline action buttons in `Tags.tsx.hbs`; emitting phantom catalogue leaves would mislead spec authors. See `design.md` D2.
- Does **not** introduce a new top-level export, capability spec, or namespace. `fieldActions` is a per-`Table` sub-object indistinguishable in shape from the existing `columns` / `filters` / `toolbarActions` / `rowActions` / `editActions` (F11) blocks.
- Does **not** reclassify F6 in the workflow playbook here — that update lives in `/home/balazs/Asztal/prompts/prompts/upstream-testid-fix-workflow.md`.

## Capabilities

### Modified Capabilities

- **`expanded-element-extraction`** — One new MODIFIED requirement ("Relation-field Tables emit inline action testid anchors") locking the `fieldActions` sub-object's shape, naming, and emission gating. Implementation extends `VisualElementHelper.java`'s existing `Table` branch handling in `generateTsChildren`, parallel to the F11 `editActions` block.

## Impact

- **`VisualElementHelper.java`**: ~10-line addition to `generateTsChildren()` plus one new private static helper `isRelationField(EObject)` (~5-15 lines depending on the judo-meta-ui ancestor types involved). No new public API.
- **`VisualElementHelperTest.java`**: two new tests in `GetTsObjectExportTest`:
  - `relationFieldTableFieldActionsBlock()` — asserts the three leaf entries appear with the correct suffix-derived testids and labels when the Table's `eContainer()` chain marks it as a relation-field.
  - `regularTableNoFieldActionsBlock()` — anti-drift: asserts that a top-level table-page Table (parent is a `PageContainer`) does NOT emit `fieldActions`.
- **Generated `VisualElementIds.ts`** in every actor: one new `fieldActions: { ... }` sub-object per relation-field `Table` branch node. ~5-line addition per relation-field Table.
- **Integration test** (`judo-ui-playwright-e2e-template-itest`): generated output continues to parse as valid TypeScript and pass `pnpm install`. The new sub-object uses literal strings only, no imports.
- **Companion change**: `judo-ui-react-template/openspec/changes/testid-tabular-reference-field-actions/` MUST ship before this catalogue change is useful. Their unit tests lock the `-inline-create` / `-open-selector` / `-clear-all` suffix literals on both sides.
- **Downstream consumer (`BlackBeltTechnology/judo-tatami-tests`)**: no source change. After both changes ship, bump the e2e-template version, regenerate, and back-pass ~38 audit sites from `getByLabel(...)` / role-and-name locators to `getByTestId(<Table>.fieldActions.{inlineCreate|openSelector|clearAll}.id)`.
