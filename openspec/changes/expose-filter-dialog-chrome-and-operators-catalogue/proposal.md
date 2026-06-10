## Why

The generated `VisualElementIds.ts` catalogue currently exposes five Filter-dialog leaf testids on every `Filter` model element — `dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close` (see `VisualElementHelper.java:336-349`). The dialog's **Add-new-filter** DropdownButton wrapper has **no catalogue entry**, even though the React template emits a stable `data-testid={\`${id}-add-new-filter\`}` on it. Spec authors writing per-Filter dialog interactions must fall back to label-based locators (`getByLabel('Add new filter')`) or hand-construct the testid string — both fragile.

Separately, the Filter dialog's **operator selection MenuItems** (Equal, Not Equal, Less Than, …) currently all carry the same uniform `data-testid={valueId}` (where `valueId` is the parent `<Select>`'s id). Every operator MenuItem in a given dialog shares the same testid — `getByTestId` cannot disambiguate them, forcing label-based fallbacks. The companion React-template change (`judo-ui-react-template/openspec/changes/testid-filter-dialog-chrome-and-operators/`) replaces the uniform per-Select testid with **platform-fixed per-operator literals** `filter-operator-<kebab-name>` (one per entry in the `_FilterOperationType` enum). Those literals are platform-universal — they do not depend on which Filter dialog is open — so they belong under the freshly-shipped `PlatformTestIds` namespace, not as per-Filter leaves.

A downstream Playwright canonization audit (`/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md`) attributed both gaps:

| Finding | Sites blocked | Description |
|---|---:|---|
| **F9 — Filter dialog chrome (Add-new-filter button)** | 45 | Per-Filter `<id>-add-new-filter` DropdownButton wrapper testid; no catalogue entry |
| **F15 — Filter dialog operator MenuItems** | 25 | Per-operator distinguishable testid; uniform DOM testid in the current React template |

Both findings are addressed by **two coordinated changes**:

1. **React-template change** (`judo-ui-react-template/openspec/changes/testid-filter-dialog-chrome-and-operators/`): emit `data-testid={\`${id}-add-new-filter\`}` on the DropdownButton wrapper; replace the uniform `data-testid={valueId}` on operator MenuItems with per-operator platform-fixed literals `filter-operator-<kebab-name>`.
2. **This catalogue-side change**: expose the new DOM testids in `VisualElementIds.ts` so spec authors can address them via the catalogue (`<Filter>.addNewFilter`, `PlatformTestIds.filterDialog.operators.<opName>.id`).

This proposal is the catalogue half. It is purely additive — no existing leaf is removed or renamed.

## What Changes

Two coordinated catalogue extensions, both classified as Class I (catalogue-only) per the upstream-testid-fix workflow playbook:

### (a) Per-Filter `addNewFilter` leaf (F9 catalogue half)

- In `VisualElementHelper.java`'s existing `Filter` leaf-node emission (lines 336-349, the `else if (ve instanceof Filter)` branch inside `generateTsChildren`), add ONE new property to the leaf shape: `addNewFilter: "<filterId>-add-new-filter"`. The new property is appended AFTER the existing `close: "<filterId>-close"` line — the trailing-comma logic is updated to make `close` no-longer-the-last and `addNewFilter` the new terminal entry.
- The shape mirrors the existing four suffix-derived siblings (`dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close`) — same `"<filterId>-<suffix>"` template-literal interpolation, same per-Filter scope.
- The `addNewFilter` testid IS per-Filter (model-derived), unlike the operators (platform-fixed). The Add-new-filter button lives inside a per-Filter dialog instance — each column has its own Filter dialog with its own `<id>-add-new-filter` button — so per-Filter scoping is correct. Operators, in contrast, are universal across all dialogs (the operator strings live in a shared `_FilterOperationType` enum), so they go under the platform-constant namespace described in (b).

### (b) Platform-fixed `filterDialog.operators` namespace (F15 catalogue half)

- Extend the `PLATFORM_TEST_IDS_EXPORT` Java text-block in `VisualElementHelper.java` (currently lines ~370-422, introduced by the freshly-shipped `expose-platform-constant-testids` change) with one NEW top-level family key: `filterDialog`, containing a single nested namespace `operators`.
- The `operators` namespace exposes one leaf per entry in the React template's `_FilterOperationType` enum (`actor/src/utilities/filter-helper.ts.hbs:17-27`), plus the `'equals'` / `'notEquals'` literals used by the Boolean / Enumeration operation tables in the same file. Each leaf is `{ id: "filter-operator-<kebab-name>" }`:
  - `equal` → `"filter-operator-equal"` (numeric / string equality, `_FilterOperationType.EQUAL`)
  - `notEqual` → `"filter-operator-not-equal"` (numeric / string inequality, `_FilterOperationType.NOT_EQUAL`)
  - `lessThan` → `"filter-operator-less-than"`
  - `lessOrEqual` → `"filter-operator-less-or-equal"`
  - `greaterThan` → `"filter-operator-greater-than"`
  - `greaterOrEqual` → `"filter-operator-greater-or-equal"`
  - `like` → `"filter-operator-like"`
  - `isEmpty` → `"filter-operator-is-empty"`
  - `isNotEmpty` → `"filter-operator-is-not-empty"`
  - `equals` → `"filter-operator-equals"` (boolean / enumeration equality, `_BooleanOperation.equals` / `_EnumerationOperation.equals`)
  - `notEquals` → `"filter-operator-not-equals"` (enumeration inequality, `_EnumerationOperation.notEquals`)
- Eleven leaves total. The twin-naming (`equal` vs `equals`, `notEqual` vs `notEquals`) reflects the React template's existing two-enum split (numeric/string use the singular forms via `_FilterOperationType` / `_NumericOperation` / `_StringOperation`; boolean and enumeration use the plural forms via `_BooleanOperation` / `_EnumerationOperation`). Both forms surface in the DOM — see `filter-helper.ts.hbs:113-130` (`getEqualityOperator`) — so both need catalogue leaves. See `design.md` §D1 for the rationale.

### What this change does NOT do

- Does **not** modify `judo-ui-react-template`. The DOM-side emission (per-Filter `addNewFilter` testid + per-operator MenuItem testids) ships in the companion change `judo-ui-react-template/openspec/changes/testid-filter-dialog-chrome-and-operators/`. This catalogue change is shippable independently of the React-template change BUT only becomes useful downstream once both are released and the consumer (`BlackBeltTechnology/judo-tatami-tests`) bumps both versions.
- Does **not** touch the other four `Filter` leaf properties (`dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close`). They remain unchanged byte-for-byte.
- Does **not** introduce per-Filter operator leaves (e.g. `<Filter>.operators.{equal,notEqual,...}`). Operators are platform-universal — every Filter dialog renders the same operator set drawn from the shared `_FilterOperationType` enum, and the per-operator DOM testids are platform-fixed literals (no model interpolation). Exposing them only under `PlatformTestIds.filterDialog.operators` is correct.
- Does **not** modify the attribute-pick MenuItems inside the Add-new-filter dropdown (each MenuItem represents one Column the user can add as a filter; their testids derive from the Column's XMI ID and are already addressable via the existing per-Column catalogue entries on the parent Table).
- Does **not** add catalogue entries for `addAttributeFilter`, `operatorSelect`, or any other Filter-dialog wrapper element. Only `addNewFilter` is in scope on the per-Filter side. The wrapping `<Select>` element holding the operator MenuItems is not catalogued — spec authors interact with the MenuItems directly via `PlatformTestIds.filterDialog.operators.*` once the dialog auto-opens the Select. See `design.md` §D2 for the rationale.
- Does **not** address findings F1, F3, F5, F6, F10, F13, F14 — those have separate proposed changes documented in the downstream audit.
- Does **not** alter the shape of existing `PlatformTestIds` family keys (`confirmDialog`, `bulkOpDialog`, `operationFaultDialog`, `applicationSelectorDialog`, `applicationChrome`, `splitButtonMenu`, `inlineBinaryPreviewDialog`). A new sibling family `filterDialog` is added.

## Capabilities

### Modified Capabilities

- **`expanded-element-extraction`** — One requirement covering `Filter` leaf emission gains a new property `addNewFilter` and a clarifying Scenario locking the suffix to `-add-new-filter`.
- **`platform-constant-testids`** — One new top-level family key `filterDialog` is added to the `PlatformTestIds` export, containing a single `operators` namespace with eleven operator leaves. The existing seven-family list closes is reopened by definition; the spec is updated to declare eight families.

## Impact

- **`VisualElementHelper.java`**: ~1-line addition inside the `Filter` leaf branch (lines 336-349) plus a comma-placement tweak on the prior `close` line. ~15-line extension to the `PLATFORM_TEST_IDS_EXPORT` text block adding the `filterDialog.operators` namespace.
- **`VisualElementHelperTest.java`**: two new tests — `filterLeafExportsAddNewFilter` (asserts `addNewFilter: "<filterId>-add-new-filter"` appears under a Filter leaf) and `platformTestIdsExportsFilterDialogOperators` (asserts all eleven operator testid literals appear in the `PlatformTestIds` block).
- **Generated `VisualElementIds.ts`** in every actor: (a) one additional line per `Filter` leaf node (`addNewFilter: "..."`), (b) one new sub-block at the end of `PlatformTestIds`. For `ActionGroupTest`'s god actor with ~N Filters, this adds ~N + 15 lines.
- **Integration test** (`judo-ui-playwright-e2e-template-itest`, via `./mvnw clean install`): generated output must still parse as valid TypeScript and pass `pnpm install` on the `ActionGroupTest` fixture.
- **Downstream consumer (`BlackBeltTechnology/judo-tatami-tests`)**: no source change required. After BOTH this change AND the companion React-template change ship, the consumer bumps both versions, regenerates, and back-passes ~70 spec sites (45 F9 + 25 F15) from label-based locators to `getByTestId(<Filter>.addNewFilter)` and `getByTestId(PlatformTestIds.filterDialog.operators.<opName>.id)` respectively.
