## Context

Audit finding F6 (`/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §F6) flagged the inline action IconButtons on tabular reference fields (rendered by `judo-ui-react-template`'s `components/widgets/Tags.tsx.hbs`) as the single largest convertibility gap — ~38 of ~75 audit sites (~50%). The fix is Class I-paired: DOM-side testid emission in `judo-ui-react-template` (companion change `testid-tabular-reference-field-actions`) plus catalogue-side anchor export here.

This change mirrors the precedent set by `expose-table-row-edit-actions` (F11, June 2026): a synthetic sub-object emitted on `Table` branch nodes via direct string concatenation inside `generateTsChildren`, with suffix-derived ids and React-template `defaultValue`-derived labels.

## Source-of-truth mapping (catalogue path ↔ DOM testid ↔ React template .hbs file)

Normative mapping for the `fieldActions` sub-object. The catalogue leaf SHALL produce the testid literal in the right-hand column when the relation-field Table's XMI ID is `<fieldXmiId>`. The DOM-side source lines below are added by the companion change `judo-ui-react-template/openspec/changes/testid-tabular-reference-field-actions/`; once that change ships, exact line numbers should be cross-referenced here.

| Catalogue path | DOM testid pattern | React template source |
|---|---|---|
| `<Table>.fieldActions.inlineCreate.id` | `<fieldXmiId>-inline-create` | `components/widgets/Tags.tsx.hbs` — inline-create IconButton (AddCircle icon) |
| `<Table>.fieldActions.openSelector.id` | `<fieldXmiId>-open-selector` | `components/widgets/Tags.tsx.hbs` — open-selector IconButton (Add icon) |
| `<Table>.fieldActions.clearAll.id`     | `<fieldXmiId>-clear-all`     | `components/widgets/Tags.tsx.hbs` — clear-all IconButton (Backspace icon) |

The fourth (view) IconButton in `Tags.tsx.hbs` is NOT in scope here — see D3 below.

## Goals

1. Spec authors can address the relation-field Tag-style inline create / open selector / clear all IconButtons via `getByTestId(<Table>.fieldActions.{inlineCreate|openSelector|clearAll}.id)` instead of icon-name or role-and-name locators.
2. The catalogue contract is locked by spec scenarios so a future React template change (e.g. renaming `-inline-create` → `-create-inline`) fires a unit-test failure in this repo before reaching downstream.
3. `fieldActions` does NOT pollute non-relation-field Tables (top-level table-page Tables). Spec authors who grep the catalogue see `fieldActions` ONLY on Tables that actually render the buttons.
4. Implementation footprint stays minimal — single method change, one new private helper, no new public API.

## Non-Goals

1. NOT exposing `tooltip` text — the React template's `Tooltip` wraps each IconButton but the catalogue convention is `id` + `label` only (mirrors `editActions` / `BinaryTypeInput` / `Filter`).
2. NOT exposing the view button as `fieldActions.view`. See D3.
3. NOT inferring runtime visibility. The three buttons appear/disappear in the DOM based on relation kind (aggregation vs association), read-only state, and selection state — context-dependent and not statically determinable. Mirrors `editActions` and `BinaryTypeInput` unconditional-emission policy on the leaves that ARE emitted; runtime absence is handled by `getByTestId` fail-fast.

## Decisions

### D1 — Sub-object name: `fieldActions`

**Decision**: Use `fieldActions` for the new sub-object key.

**Alternatives considered**:
- `tagActions` — references the `Tags.tsx.hbs` component name; brittle if the React template renames the component, and meaningless to spec authors who don't read .hbs source.
- `relationFieldActions` — more precise but verbose and parallels the unwieldy `inlineEditActions` rejected in F11.
- `referenceActions` — reasonable but `reference` is overloaded in the JUDO vocabulary (reference attributes, reference data, etc.).

`fieldActions` reads cleanly in `<Table>.fieldActions.inlineCreate`, parallels the existing `*Actions` naming (`toolbarActions`, `rowActions`, `editActions`), and is concise.

### D2 — Emission gating: relation-field Tables ONLY

**Decision**: Emit `fieldActions` only when the `Table`'s `eContainer()` chain identifies it as a relation-field (parent is a non-`PageContainer` `Container`, i.e. embedded in a form/view).

**Alternatives considered**:
- **Emit unconditionally on every `Table`** (mirror F11 `editActions` policy). Rejected because top-level table-page Tables do NOT render `Tags.tsx.hbs` and therefore have no DOM testids for these suffixes. Emitting phantom catalogue leaves would mislead spec authors into believing the testids exist; `getByTestId` would always fail on table-page Tables, with no diagnostic to distinguish "this Table never had these buttons" from "the DOM regressed".
- Emit only when a specific EMF attribute is set (`Table.kind`, etc.). Rejected — no such attribute exists in judo-meta-ui as of this writing; relation-field-ness is structural (where the Table sits in the model), not attribute-driven.

The catalogue's clarity-of-intent wins over uniformity with F11 here. Spec authors greping for `fieldActions` see ONLY the Tables that actually have these buttons.

**Fallback**: if `isRelationField(...)` detection proves unreliable in practice (see Risks), revert to unconditional emission on every `Table`, matching the `editActions` policy. The spec is written to permit this fallback by relaxing the "regular Table does NOT emit" scenario into an `OPTIONAL` MAY clause in a follow-up change — NOT in this one.

### D3 — View button excluded

**Decision**: `fieldActions` contains exactly THREE leaves: `inlineCreate`, `openSelector`, `clearAll`. NO `view` leaf.

**Rationale**: The fourth IconButton in `Tags.tsx.hbs` (`ArrowForward` icon, navigates to the selected target's view page) is rendered from an `OpenPageAction` model element. That action already has a model-derived testid emitted by the catalogue's existing per-button enumeration on the relation-field Table's enclosing container. Adding `fieldActions.view` would duplicate the anchor under a different path, creating two valid catalogue references to the same DOM element — a documented anti-pattern.

**Anti-confusion mitigation**: spec authors searching for `fieldActions.view` will find this section of `design.md` (search-indexed via the heading literal "View button excluded"). The spec.md MODIFIED Requirement also includes an explicit NOTE clarifying the exclusion and pointing at the `OpenPageAction`-derived anchor as the canonical view-button locator.

### D4 — Leaf names: `inlineCreate` / `openSelector` / `clearAll`

**Decision**: camelCase leaf keys matching the suffix structure: `inlineCreate`, `openSelector`, `clearAll`.

**Alternatives considered**:
- `create` / `add` / `clear` — shorter but ambiguous: `create` collides with the existing `toolbarActions.inlineCreate` leaf concept, `add` is too generic.
- `inline_create` / `open_selector` / `clear_all` — snake_case is inconsistent with the existing catalogue convention (`toolbarActions`, `rowActions`).

The leaf keys are the kebab-case suffixes flattened to camelCase, matching the React template's `${id}-inline-create` / `-open-selector` / `-clear-all` suffix structure.

### D5 — Label values

**Decision**: Use the React template's IconButton tooltip/aria-label `defaultValue` strings: `"Create"`, `"Add"`, `"Clear"`.

These are the literal labels that appear in the rendered DOM (via `aria-label` or `Tooltip` title) and what spec authors see when they inspect the DOM. If the companion DOM-side change uses different strings, both sides update in lock-step (anti-drift — see D7).

### D6 — Emission point in `generateTsChildren`

**Decision**: Emit `fieldActions` AFTER the categorised loop and AFTER the F11 `editActions` block (if present), inside `generateTsChildren`, gated by `node.getElement() instanceof Table && isRelationField(node.getElement())`.

This mirrors F11's insertion point exactly and lets the existing trailing-comma strip in `renderChildNode` handle the new last entry naturally.

```java
if (node.getElement() instanceof Table && isRelationField(node.getElement())) {
    String fieldId = getXMIID(node.getElement());
    sb.append(indent).append("fieldActions: {\n");
    sb.append(indent).append("  inlineCreate: { id: \"").append(fieldId).append("-inline-create\", label: \"Create\" },\n");
    sb.append(indent).append("  openSelector: { id: \"").append(fieldId).append("-open-selector\", label: \"Add\" },\n");
    sb.append(indent).append("  clearAll:     { id: \"").append(fieldId).append("-clear-all\",    label: \"Clear\" }\n");
    sb.append(indent).append("},\n");
}
```

### D7 — Anti-drift via unit test + companion-change lock-step

**Decision**: The two new unit tests assert the EXACT `-inline-create` / `-open-selector` / `-clear-all` suffix literals AND the regular-Table negative case. The companion change `judo-ui-react-template/openspec/changes/testid-tabular-reference-field-actions/` carries the mirrored unit test on the DOM-emission side. If either side renames a suffix, the other side's test fails and the drift is caught in CI.

## Risks

| Risk | Mitigation |
|---|---|
| `isRelationField(...)` detection is unreliable — the `eContainer()` chain may not cleanly distinguish relation-field Tables from table-page Tables in all model shapes (e.g. nested Tables inside Tables, or unusual judo-meta-ui constructions). The catalogue would then under-emit (missing `fieldActions` on real relation-field Tables) or over-emit (`fieldActions` on table-page Tables). | (1) Verify the EMF model class structure BEFORE implementing — open judo-meta-ui sources and confirm the relation-field-carrier type name. (2) The two unit tests give immediate red/green signal on both directions. (3) Documented fallback in proposal.md and D2: revert to unconditional emission on every `Table`, mirroring the F11 `editActions` policy. (4) The companion DOM-side change is the ground truth for which Tables actually render the buttons; runtime `getByTestId` fail-fast catches catalogue drift. |
| Spec authors grep for `fieldActions.view` expecting symmetry with the other three leaves and fail to find it, then file a "missing leaf" bug. | Documented in D3 above (heading "View button excluded") and in spec.md's NOTE block. The `OpenPageAction`-derived testid is named explicitly as the canonical view-button anchor. |
| Companion change `judo-ui-react-template/openspec/changes/testid-tabular-reference-field-actions/` does not ship, or ships with different suffix literals. | This catalogue change is documented in proposal.md and tasks.md as gated on the companion change. Tasks.md Definition-of-Done requires the companion change to be merged (or at minimum, on a same-PR feature branch) before this one is merged. If suffix literals diverge, the lock-step unit tests on both sides fail in CI. |
| 50% convertibility per audit. The DOM-side change may, in practice, ship testids on only a subset of the three IconButtons (e.g. clearAll first, others deferred). The catalogue would then over-emit. | Accepted. The catalogue side covers all 3 buttons regardless of which the DOM-side actually emits in each iteration; the runtime DOM determines convertibility. Spec authors who hit a missing DOM testid file a follow-up against `judo-ui-react-template`. This mirrors the policy already documented for `editActions` (F11) — catalogue leaves are advisory anchors; runtime `getByTestId` failure is the diagnostic. |
| `isRelationField` walks `eContainer()` chains and may degrade `generateTsChildren` performance on deep models. | The walk is O(depth) per Table and runs once per Table at generation time (not at runtime). Generation is offline and amortised over hundreds of generated files. No mitigation needed unless profiling shows a measurable hit. |

## Implementation sketch

In `VisualElementHelper.java`:

1. New private static helper:

```java
// Returns true when the given Table is rendered as a relation-field
// (embedded inside a form/view Container), false when it is a top-level
// table-page Table (immediate parent is a PageContainer).
//
// Source-of-truth: judo-meta-ui's RelationFeatureTable (or equivalent
// ancestor type). Verify the concrete type name before merging.
private static boolean isRelationField(EObject element) {
    EObject current = element.eContainer();
    while (current != null) {
        if (current instanceof RelationFeatureTable /* or equivalent */) {
            return true;
        }
        current = current.eContainer();
    }
    return false;
}
```

2. New `fieldActions` block inside `generateTsChildren`, immediately after the F11 `editActions` block:

```java
// F6: emit synthetic inline action testids on relation-field Table branch nodes.
// Source-of-truth mapping documented in
// `openspec/changes/expose-tabular-reference-field-actions-catalogue/design.md`
// and locked by `VisualElementHelperTest#relationFieldTableFieldActionsBlock`.
// React-template render site: components/widgets/Tags.tsx.hbs (testids added by
// companion change judo-ui-react-template/openspec/changes/testid-tabular-reference-field-actions).
if (node.getElement() instanceof Table && isRelationField(node.getElement())) {
    String fieldId = getXMIID(node.getElement());
    sb.append(indent).append("fieldActions: {\n");
    sb.append(indent).append("  inlineCreate: { id: \"").append(fieldId).append("-inline-create\", label: \"Create\" },\n");
    sb.append(indent).append("  openSelector: { id: \"").append(fieldId).append("-open-selector\", label: \"Add\" },\n");
    sb.append(indent).append("  clearAll:     { id: \"").append(fieldId).append("-clear-all\",    label: \"Clear\" }\n");
    sb.append(indent).append("},\n");
}
```

The existing trailing-comma strip in `renderChildNode` handles the new last entry naturally — identical to F11's integration point.
