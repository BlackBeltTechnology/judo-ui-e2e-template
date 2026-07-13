## Context

This change is the catalogue half of a two-repo coordination addressing audit findings F9 and F15 (`/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md`). The DOM half lives in `judo-ui-react-template/openspec/changes/testid-filter-dialog-chrome-and-operators/` and:

1. Emits `data-testid={\`${id}-add-new-filter\`}` on the per-Filter Add-new-filter DropdownButton wrapper (F9 DOM).
2. Replaces the current uniform `data-testid={valueId}` on operator `<MenuItem>` elements with per-operator platform-fixed literals `filter-operator-<kebab-name>` (F15 DOM).

Both DOM testids must be exposed in the catalogue for spec authors to reach them via `getByTestId(catalogueEntry)` — the standard interaction pattern in this codebase.

### Where in `VisualElementHelper.java` the changes land

**(a) Per-Filter `addNewFilter` leaf.** Lines 336-349 contain the `else if (ve instanceof Filter)` branch of the leaf renderer:

```java
} else if (ve instanceof Filter) {
    sb.append(indent).append("  label: \"").append(label).append("\",\n");
    sb.append(indent).append("  dialogTitle: \"").append(id).append("-dialog-title\",\n");
    sb.append(indent).append("  actionCancel: \"").append(id).append("-action-cancel\",\n");
    sb.append(indent).append("  actionClearAll: \"").append(id).append("-action-clear-all\",\n");
    sb.append(indent).append("  actionApply: \"").append(id).append("-action-apply\",\n");
    sb.append(indent).append("  close: \"").append(id).append("-close\"\n");          // <- currently last (no comma)
}
```

The fix: add `addNewFilter` as the new terminal entry and move the comma onto `close`:

```java
sb.append(indent).append("  close: \"").append(id).append("-close\",\n");           // <- now has trailing comma
sb.append(indent).append("  addNewFilter: \"").append(id).append("-add-new-filter\"\n");
```

This mirrors the pre-existing pattern exactly. No new helper method, no new public API.

**(b) `PlatformTestIds.filterDialog.operators` namespace.** The constant block `PLATFORM_TEST_IDS_EXPORT` (currently lines ~370-422) gains one new top-level entry between `splitButtonMenu` and `inlineBinaryPreviewDialog` (or appended after `inlineBinaryPreviewDialog`; ordering is not normative — see capability spec §"PlatformTestIds organises testids into N family namespaces"):

```ts
filterDialog: {
  operators: {
    equal:          { id: "filter-operator-equal" },
    notEqual:       { id: "filter-operator-not-equal" },
    lessThan:       { id: "filter-operator-less-than" },
    lessOrEqual:    { id: "filter-operator-less-or-equal" },
    greaterThan:    { id: "filter-operator-greater-than" },
    greaterOrEqual: { id: "filter-operator-greater-or-equal" },
    like:           { id: "filter-operator-like" },
    isEmpty:        { id: "filter-operator-is-empty" },
    isNotEmpty:     { id: "filter-operator-is-not-empty" },
    equals:         { id: "filter-operator-equals" },
    notEquals:      { id: "filter-operator-not-equals" },
  },
},
```

Eleven leaves. The text-block edit is the entire implementation — no Java logic changes.

## Per-operator testid mapping (normative)

Source-of-truth: `judo-ui-react-template/judo-ui-react/src/main/resources/actor/src/utilities/filter-helper.ts.hbs` (grounded against the version pinned in this repo's downstream consumer at change-drafting time).

| Catalogue leaf path                                          | DOM testid                       | React-template enum entry (filter-helper.ts.hbs)         | Used by data type           |
|--------------------------------------------------------------|----------------------------------|-----------------------------------------------------------|------------------------------|
| `PlatformTestIds.filterDialog.operators.equal.id`            | `filter-operator-equal`          | `_FilterOperationType.EQUAL = 'equal'` (line 18)          | numeric, string             |
| `PlatformTestIds.filterDialog.operators.notEqual.id`         | `filter-operator-not-equal`      | `_FilterOperationType.NOT_EQUAL = 'notEqual'` (line 19)   | numeric, string             |
| `PlatformTestIds.filterDialog.operators.isEmpty.id`          | `filter-operator-is-empty`       | `_FilterOperationType.IS_EMPTY = 'isEmpty'` (line 20)     | all                          |
| `PlatformTestIds.filterDialog.operators.isNotEmpty.id`       | `filter-operator-is-not-empty`   | `_FilterOperationType.IS_NOT_EMPTY = 'isNotEmpty'` (line 21) | all                       |
| `PlatformTestIds.filterDialog.operators.lessThan.id`         | `filter-operator-less-than`      | `_FilterOperationType.LESS = 'lessThan'` (line 22)        | numeric                      |
| `PlatformTestIds.filterDialog.operators.lessOrEqual.id`      | `filter-operator-less-or-equal`  | `_FilterOperationType.LESS_OR_EQUAL = 'lessOrEqual'` (line 23) | numeric                  |
| `PlatformTestIds.filterDialog.operators.greaterThan.id`      | `filter-operator-greater-than`   | `_FilterOperationType.GREATER = 'greaterThan'` (line 24)  | numeric                      |
| `PlatformTestIds.filterDialog.operators.greaterOrEqual.id`   | `filter-operator-greater-or-equal` | `_FilterOperationType.GREATER_OR_EQUAL = 'greaterOrEqual'` (line 25) | numeric           |
| `PlatformTestIds.filterDialog.operators.like.id`             | `filter-operator-like`           | `_FilterOperationType.LIKE = 'like'` (line 26)            | string                       |
| `PlatformTestIds.filterDialog.operators.equals.id`           | `filter-operator-equals`         | `_BooleanOperation.equals` / `_EnumerationOperation.equals` (lines 95, 103, 305, 324) | boolean, enumeration |
| `PlatformTestIds.filterDialog.operators.notEquals.id`        | `filter-operator-not-equals`     | `_EnumerationOperation.notEquals` (line 326)              | enumeration                  |

The companion React-template change (`testid-filter-dialog-chrome-and-operators`) is responsible for ensuring the DOM emits exactly these eleven literals on the operator MenuItem elements. This catalogue spec asserts the catalogue leaves match the React template's output; drift is caught by the unit test `platformTestIdsExportsFilterDialogOperators` plus the integration test's `pnpm install` step.

## Goals / Non-Goals

**Goals:**
- Spec authors can address the per-Filter Add-new-filter button via `getByTestId(<Filter>.addNewFilter)` instead of `getByLabel('Add new filter')`.
- Spec authors can address per-operator MenuItems via `getByTestId(PlatformTestIds.filterDialog.operators.<opName>.id)` instead of label-based locators.
- The catalogue contract is locked by spec scenarios so a future React-template change (e.g. renaming `-add-new-filter` to `-new-filter-add`) fires a unit-test failure in this repo before reaching downstream.
- Implementation footprint stays minimal — one new line in the leaf renderer + one new family in the platform-constants text block. No new public API, no new template, no new Handlebars helper.

**Non-Goals:**
- **No React-template changes.** The DOM-side emission lives in the companion change `judo-ui-react-template/openspec/changes/testid-filter-dialog-chrome-and-operators/`.
- **No per-Filter operator leaves.** Operators are platform-universal — see §D1.
- **No `operatorSelect` catalogue entry.** See §D2.
- **No catalogue entries for the attribute-pick MenuItems inside the Add-new-filter dropdown.** Each such MenuItem represents a Column; their testids already derive from the Column's XMI ID via the existing per-Column catalogue entries on the parent Table. No new emission needed.
- **No removal or renaming of existing Filter leaf properties** (`dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close`).

## Decisions

### D1 — Twin-naming of equality operators: BOTH `equal` AND `equals` exposed

**Decision**: Emit two distinct leaves: `equal` → `filter-operator-equal` (singular) AND `equals` → `filter-operator-equals` (plural). Same for `notEqual` (singular) vs `notEquals` (plural).

**Rationale**: The React template's `filter-helper.ts.hbs` has FOUR operator enums:
- `_FilterOperationType` (high-level user-facing enum, line 17): uses `'equal'` / `'notEqual'` (singular forms).
- `_NumericOperation` / `_StringOperation` (line ~225+ / used in `_StringOperation.equal`, `_StringOperation.notEqual` switch arms): uses singular forms.
- `_BooleanOperation` (lines 95, 305): uses `'equals'` (plural).
- `_EnumerationOperation` (lines 103, 324): uses `'equals'` AND `'notEquals'` (plural).

The helper function `getEqualityOperator(filter: Filter): 'equal' | 'equals'` (line 113) returns the singular form for numeric/string types and the plural form for boolean/enumeration types. Both forms surface in the rendered DOM testid because the operator MenuItem's testid in the companion React-template change is computed as `filter-operator-<kebab(operator)>` where `operator` is the value of the enum entry being rendered. A column whose underlying type is `Boolean` renders MenuItems with testids derived from `'equals'` / `'isEmpty'` / `'isNotEmpty'` — `filter-operator-equals` therefore IS a real DOM testid on Boolean columns. A column of type `Numeric` renders MenuItems with `'equal'` / `'notEqual'` / `'lessThan'` / ... — `filter-operator-equal` is a real DOM testid on Numeric columns.

If only the singular forms were exposed in the catalogue, spec authors working on Boolean / Enumeration columns would find that `getByTestId(PlatformTestIds.filterDialog.operators.equal.id)` fails (the DOM emits `filter-operator-equals`, not `filter-operator-equal`). The reverse is also true.

**Alternatives considered**:
- Expose only the `_FilterOperationType` enum entries (singular only). Rejected — leaves Boolean / Enumeration unreachable via the catalogue, defeating the entire change.
- Collapse to a single `equality` leaf with the value `filter-operator-equal-or-equals` and adjust the React template to emit one shared testid. Rejected — would require a much larger React-template change and break compatibility with any future filter operator that genuinely needs to disambiguate between the two equality semantics.
- Emit only ONE of the two equality leaves and document the asymmetry as a known gap. Rejected — same as first alternative; defeats spec authors on the missing-form columns.

**Risk**: A future React-template change could unify the two enums into one (using only the singular form, say). The unit test asserts both literals — if the template diverges and only emits one form, the test still passes (because the catalogue still emits both), but downstream `getByTestId(.equals.id)` calls would fail. Acceptable risk: the test's purpose is to catch catalogue-side drift, not React-template-side drift; React-template-side drift is caught by the integration test's `pnpm install` + downstream spec runs.

### D2 — No `operatorSelect` catalogue entry

**Decision**: Do NOT catalogue the wrapping `<Select>` element that holds the operator MenuItems.

**Rationale**: F9 originally listed an `operatorSelect` testid wrapper as part of the filter-dialog-chrome catalogue gap. After investigation: the wrapping Select is auto-opened by the Filter dialog's render — there is no user-driven "click the Select to open the dropdown" interaction in normal e2e flow. Spec authors interact with the MenuItems directly via `PlatformTestIds.filterDialog.operators.*` once the dialog is open. Cataloguing the wrapping Select would force spec authors to think about an interaction step (click-to-open-dropdown) that the platform performs automatically and that does not gate the next assertion. Skipping it keeps the catalogue surface smaller and the spec-author API simpler.

**Alternatives considered**:
- Catalogue the Select with a per-Filter leaf `<Filter>.operatorSelect`. Rejected — adds noise without enabling any new spec assertion. The Select's open/closed state is internal to the dialog component.
- Catalogue it as a single `PlatformTestIds.filterDialog.operatorSelect.id` literal. Rejected — same reason; not addressable in any spec scenario we can imagine.

### D3 — `addNewFilter` is per-Filter (model-derived); operators are platform-fixed (model-independent)

**Decision**: The `addNewFilter` testid is emitted as a per-Filter leaf property (one per `Filter` model element, prefixed with that Filter's XMI ID). The operator testids are emitted under `PlatformTestIds` (one set, shared across all Filter dialogs in the app).

**Rationale**: The Add-new-filter button is rendered once per Filter dialog instance. Each column has its own Filter dialog, with its own DOM testid `<filterId>-add-new-filter`. Per-Filter scope is therefore the right granularity — spec authors who need to interact with the Add-new-filter button on a specific column reach for `<ColumnFilter>.addNewFilter`, which is unambiguous and matches the existing per-Filter sibling leaves (`dialogTitle`, `actionCancel`, etc.).

The operator MenuItems, in contrast, render the SAME set of operators in every Filter dialog of a given data type (Numeric columns always show `equal` / `notEqual` / `lessThan` / ... etc.). The DOM testid `filter-operator-equal` is platform-universal: it appears identically in every Filter dialog that exposes the Equal operator. Per-Filter scoping would be misleading (suggesting that different Filters have different operator testids when they don't) and would force the catalogue to emit O(numFilters × numOperators) entries instead of O(numOperators).

**Alternatives considered**:
- Per-Filter operator leaves (`<Filter>.operators.equal`, `<Filter>.operators.notEqual`, etc.). Rejected — quadratic catalogue growth with no semantic benefit. The DOM testid is the same `filter-operator-equal` regardless of which Filter dialog is open.
- Platform-fixed `addNewFilter` literal (`PlatformTestIds.filterDialog.addNewFilter.id` = `"add-new-filter"`). Rejected — the React template's emission interpolates the Filter's XMI ID (`{\`${id}-add-new-filter\`}`), so a platform-fixed literal would not match the DOM. The companion React-template change deliberately keeps the per-Filter interpolation to preserve disambiguation when multiple Filter dialogs are open simultaneously (rare but possible in stacked-dialog flows).

### D4 — Eight families in `PlatformTestIds`, not seven

**Decision**: The `PlatformTestIds` export now has EIGHT top-level family keys: the seven introduced by `expose-platform-constant-testids` (`confirmDialog`, `bulkOpDialog`, `operationFaultDialog`, `applicationSelectorDialog`, `applicationChrome`, `splitButtonMenu`, `inlineBinaryPreviewDialog`) plus the new `filterDialog`.

**Rationale**: The freshly-shipped `platform-constant-testids` capability spec contains a "No additional top-level keys leak in" requirement that explicitly states the family list is closed by definition until the spec is updated. This change is exactly such an update — it adds one new family `filterDialog` and bumps the closed-list count from seven to eight. The spec scenario asserting `Object.keys(PlatformTestIds).sort()` is updated correspondingly.

**Alternatives considered**:
- Fold operator testids under the existing `applicationChrome` or a renamed `applicationDialogs` family. Rejected — `applicationChrome` is about app-global navigation (breadcrumb, profile, submenu, page header), not about content dialogs. Filter dialogs are content-level, not chrome-level.
- Create a flat `filterOperators` family without the `operators` nesting. Rejected — leaves future room for adding non-operator filter-dialog testids (e.g. if a future change exposes the `clear` icon inside the operator Select, or the operator-Select's open/close states) under `filterDialog.*` siblings of `operators`. The nesting matches the precedent of `confirmDialog.{deleteAction,rowDeleteAction,scrollDialogDescription}` where one family wraps multiple sub-namespaces.

### D5 — Leaf format `{ id: <string> }`, no `label`

**Decision**: Each operator leaf is `{ id: "<dom-testid>" }`. No `label` property.

**Rationale**: Same as the precedent `expose-platform-constant-testids` change (§D2 in its design.md): platform-fixed testids have no model element and no canonical label. The visible text for "Equal" is `t('judo.filter.operator.equal', { defaultValue: 'Equal' })` — locale-dependent, not stable across template releases. Spec authors interact with testids only.

### D6 — Test strategy: substring assertions, no TypeScript parsing

**Decision**: Unit tests assert that the helper output contains every expected testid literal as a substring. Tests do NOT compile or evaluate the output as TypeScript.

**Rationale**: Mirrors the precedent established by `expose-platform-constant-testids` §D8. The integration test (`./mvnw clean install` running `pnpm install` on generated fixtures) is the TypeScript validity gate. Unit tests catch catalogue-string drift cheaply.

## Risks

| Risk | Mitigation |
|---|---|
| The React template renames `-add-new-filter` (e.g. to `-new-filter-button`) and the catalogue silently goes stale. | Unit test `filterLeafExportsAddNewFilter` asserts the exact `-add-new-filter` suffix. The companion React-template change's own unit test asserts the matching DOM literal. Both must update in lock-step; otherwise downstream `getByTestId` fails noisily. |
| The React template adds a new operator (e.g. `between`, `in`, `regex`) and the catalogue lacks the corresponding leaf. | This change locks the eleven operators present at drafting time. A future operator requires a follow-up change in this repo (one new leaf in the text block, one new substring assertion in the unit test). The downstream `getByTestId(PlatformTestIds.filterDialog.operators.between.id)` would fail with a TypeScript error (property does not exist) — a compile-time failure, which is the desired loud failure mode. |
| Twin-naming confusion (D1): a spec author uses `.equal` on a Boolean column and finds it doesn't match. | Documented in design.md §D1 and in the capability spec NOTE. The companion React-template change's own design.md also documents which enum applies to which data type. Downstream Playwright failures point to the wrong operator name with a clear locator string. |
| The companion React-template change ships LATER than this catalogue change. | This catalogue change is shippable independently — it adds catalogue entries that match DOM testids the React template does not yet emit. Downstream spec authors who try to use the new entries before the React template ships will get `getByTestId` failures with the expected testid name visible in the error message, making the drift obvious. The operator-facing release-notes block in tasks.md §6 documents this ordering constraint. |
| F9 originally listed an `operatorSelect` testid wrapper as part of the filter-dialog-chrome catalogue gap. We intentionally skip it (D2). | If a future use-case emerges where spec authors need to address the wrapping Select directly, a follow-up change can add it under `<Filter>.operatorSelect` or `PlatformTestIds.filterDialog.operatorSelect`. The current decision is "don't catalogue it until we have a concrete spec that needs it" — YAGNI. |

## Source-of-truth links

- DOM testid emission source (after companion React-template change): `judo-ui-react-template`, files `actor/src/utilities/filter-helper.ts.hbs` (operator enum), `actor/src/components/Filter*.tsx.hbs` (operator MenuItem render), `actor/src/components/filter/...` (Add-new-filter DropdownButton render). Exact file paths to be confirmed in the companion change's `design.md`.
- Companion React-template change: `judo-ui-react-template/openspec/changes/testid-filter-dialog-chrome-and-operators/` — DOM-side emission.
- Precedent catalogue change (same shape as the operators namespace): `openspec/changes/expose-platform-constant-testids/` — established the `PlatformTestIds` export and the seven-family closed-list invariant.
- Precedent catalogue change (same shape as the Filter leaf extension): `openspec/changes/expose-table-row-edit-actions/` — established the per-Table sibling-block extension pattern (here we extend a leaf instead of a branch, but the diff shape is similar).
- Downstream audit driving this change: `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §F9 (45 sites) + §F15 (25 sites) = 70 conversion yield combined.
- The capability specs being modified / added: `openspec/changes/expose-filter-dialog-chrome-and-operators-catalogue/specs/expanded-element-extraction/spec.md` (Filter leaf addNewFilter) and `openspec/changes/expose-filter-dialog-chrome-and-operators-catalogue/specs/platform-constant-testids/spec.md` (filterDialog.operators family).
