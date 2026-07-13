## Context

Audit finding F11 (`/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §F11) attributed this catalogue gap to MUI internals. Code reading in June 2026 showed the diagnosis was outdated: the inline-edit controls are custom `TableRowAction` entries with stable, suffix-derived testids, NOT MUI built-ins. F11 is therefore Class I — a catalogue-only fix in this repo, identical in shape to the precedent change `expose-platform-constant-testids` (F4 tab fix sub-feature) and the older archived `2026-03-05-expand-e2e-visual-element-ids` (`BinaryTypeInput` / `Filter` suffix emissions).

## Source-of-truth mapping (catalogue path ↔ DOM testid ↔ React template .hbs file:line)

Normative mapping for the `editActions` sub-object. The catalogue leaf SHALL produce the testid literal in the right-hand column when rendered with a `Table` model element whose XMI ID is `<tableXmiId>`.

| Catalogue path | DOM testid pattern | React template source |
|---|---|---|
| `<Table>.editActions.edit.id`   | `<tableXmiId>-row-edit`   | `LazyTable.tsx.hbs:263` (id), `:266` (label), `table-row-actions.tsx.hbs:79` (`data-testid={a.id}`) |
| `<Table>.editActions.save.id`   | `<tableXmiId>-row-save`   | `LazyTable.tsx.hbs:276`, `:278`, same render site |
| `<Table>.editActions.cancel.id` | `<tableXmiId>-row-cancel` | `LazyTable.tsx.hbs:288`, `:290`, same render site |

`EagerTable.tsx.hbs:220,223,233,235,245,247` carries an identical block, kept in sync by hand in the React template repo.

## Goals

1. Spec authors can address the per-row Edit/Save/Cancel inline-edit controls via `getByTestId(<Table>.editActions.{edit|save|cancel}.id)` instead of `getByLabel('Edit'|'Save'|'Undo / Cancel')`.
2. The catalogue contract is locked by spec scenarios so a future React template change (e.g. renaming `-row-edit` to `-edit-action`) fires a unit-test failure in this repo before reaching downstream.
3. Implementation footprint stays minimal — single method, no new public API, no new template, no new capability.

## Non-Goals

1. NOT exposing `tooltip` text — the React template's `Tooltip` wraps the button but the catalogue convention is to expose `id` + `label` only (mirrors `BinaryTypeInput` / `Filter`). Tooltips are decorative.
2. NOT introducing per-row testid disambiguation. The DOM emits one Edit/Save/Cancel testid per Table (not per row); MUI DataGrid renders these inside its action column on whatever row is currently in `GridRowModes.Edit`. Spec authors use `page.getByTestId(...)` and rely on at-most-one row being in edit mode at a time (the React template enforces this via `rowModesModel`).
3. NOT gating emission on the `Table.editable` model attribute. See `proposal.md` Non-Goals — runtime editability is context-dependent, and unused leaves are harmless.

## Decisions

### D1 — Sub-object name: `editActions`

**Decision**: Use `editActions` for the new sub-object key.

**Alternatives considered**:
- `inlineEditActions` — more precise (distinguishes from row-level Edit-as-CRUD actions) but verbose; collides linguistically with `inlineCreate` which is already a `toolbarActions` leaf.
- `rowEditActions` — emphasises per-row scope but adds a redundant `row` qualifier (every sub-object on a Table is implicitly per-row or per-column).
- `editButtons` — discoverable but inconsistent with the existing `*Actions` naming (`toolbarActions`, `rowActions`).

`editActions` parallels `rowActions` (also per-row) and `toolbarActions` (also `*Actions`), reads cleanly in `<Table>.editActions.save`, and avoids the `inline-` prefix which is ambiguous with the existing toolbar `inlineCreate` leaf.

### D2 — Leaf names: `edit` / `save` / `cancel`

**Decision**: Three leaf keys: `edit`, `save`, `cancel`.

**Alternatives considered**:
- `start` / `commit` / `revert` — semantically more accurate (edit *starts* edit mode, save *commits* the row, cancel *reverts*) but unfamiliar.
- `pencil` / `disk` / `undo` — icon-derived; brittle if icons change.
- `edit` / `save` / `undo` — matches the React template's `t('judo.action.{edit,save,undo}')` translation keys, but `cancel` is the more common term in QA documentation and avoids confusion with the `Undo` browser action.

`edit` / `save` / `cancel` matches the React template's id suffix (`-row-edit` / `-row-save` / `-row-cancel`) — the suffix IS the source of truth.

### D3 — Label values

**Decision**: Use the React template's `defaultValue` strings: `"Edit"`, `"Save"`, `"Undo / Cancel"`.

**Alternatives considered**:
- Omit `label` entirely (mirror `PlatformTestIds`' format) — but `label` is the convention for model-derived leaves and the React template provides clear defaults.
- Use `t(...)` translation keys (`"judo.action.edit"`) — would require runtime resolution; spec authors don't have a translator.
- Use a single label per leaf-row (`"Edit"`/`"Save"`/`"Cancel"`) — `"Undo / Cancel"` is what the React template literally renders, matching what spec authors see when they inspect the DOM.

Use the React template literal `defaultValue` strings verbatim. This makes the catalogue's `label` a faithful copy of the React template's fallback text — useful for spec authors writing `getByText(...)`-style fallbacks during development.

### D4 — Emission point in `renderChildNode`

**Decision**: Emit the `editActions` block as additional nested content appended to the existing nested-children string, before the trailing-comma strip.

**Alternatives considered**:
- Emit as a synthetic child of the `Table` node (creating a fake `VisualElementNode` with a special category) — more architecturally pure but requires fabricating an EObject, which conflicts with the `VisualElementNode`'s `element != null` invariant.
- Emit via a new `category` like `editActions` populated in `collectChildNodes()` from synthetic children — same problem.
- Emit via a separate post-processing pass — over-engineered for a 5-line addition.

Direct string concatenation in `renderChildNode` is the lowest-friction option and exactly mirrors how `BinaryTypeInput` / `Filter` emit their suffix-derived siblings (those are leaf-only special cases; `editActions` is the first branch-node special case but the pattern is well-established).

### D5 — Anti-drift via unit test

**Decision**: Assert the exact `-row-edit` / `-row-save` / `-row-cancel` suffix in the unit test, NOT a regex or substring match. If the React template ever renames a suffix, the React-template-side unit test (in `judo-ui-react-template`) and this catalogue-side test diverge — both must be updated in lock-step. This is the explicit "anti-drift" pattern documented in the workflow playbook.

## Risks

| Risk | Mitigation |
|---|---|
| The React template renames `-row-edit` → `-edit-row` (or similar) and the catalogue silently goes stale. | Unit test asserts the exact literal. Operator-visible failure if the literals diverge. Spec authors notice quickly because `getByTestId` fails on the next regenerate-and-run cycle. |
| `LazyTable.tsx.hbs` / `EagerTable.tsx.hbs` diverge from each other on the suffix. | This is a pre-existing concern in `judo-ui-react-template`, not introduced by this change. If they diverge, downstream spec authors find out via failing `getByTestId` on whichever table type uses the diverged suffix. Add a comment-only TODO in `VisualElementHelper.java` pointing at both .hbs files. |
| Non-editable tables get useless `editActions` leaves in the catalogue. | Documented in proposal.md as accepted behaviour, mirroring `BinaryTypeInput`'s unconditional 4-suffix emission. Leaves are harmless — `getByTestId` simply fails fast when the DOM element is absent. |
| Future `Table` subclasses (e.g. a hypothetical `CardTable` or `TreeTable`) might emit different inline-edit testids. | Only `Table` (judo-meta-ui's concrete model element) is targeted. If subclasses appear, this requirement gets extended in a follow-up change. |

## Implementation sketch

In `VisualElementHelper.java`, inside `renderChildNode`, after `String nestedContent = generateTsChildren(child, indent + "  ");`:

```java
if (ve instanceof Table) {
    String pad = indent + "  ";
    nestedContent +=
        pad + "editActions: {\n" +
        pad + "  edit:   { id: \"" + id + "-row-edit\",   label: \"Edit\" },\n" +
        pad + "  save:   { id: \"" + id + "-row-save\",   label: \"Save\" },\n" +
        pad + "  cancel: { id: \"" + id + "-row-cancel\", label: \"Undo / Cancel\" }\n" +
        pad + "},\n";
}
```

This is appended BEFORE the existing trailing-comma strip, so the strip naturally handles whether `editActions` is the last entry (no other Table children) or a middle entry (followed by `columns:` etc., though in practice `columns:` comes from the categorised loop which runs after this nested content — order is fine).

Wait — careful: `generateTsChildren` writes BOTH untagged nested content AND categorised sub-objects (columns/filters/toolbarActions/rowActions). The `editActions` block is conceptually parallel to those four categorised sub-objects but is synthetic (not derived from real children). It MUST appear after `rowActions` (or any other categorised group) to keep the existing trailing-comma logic intact.

The cleanest insertion point is therefore inside `generateTsChildren` itself, AFTER the categorised loop, when the node's element is a `Table`. The existing trailing-comma strip in `renderChildNode` will still see `editActions: { ... },\n` as the final entry and trim it correctly.

Revised plan: emit inside `generateTsChildren`'s final stage. See `tasks.md` Step 3 for the exact diff.
