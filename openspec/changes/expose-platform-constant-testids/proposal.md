## Why

The generated `VisualElementIds.ts` catalogue only contains testids derived from model element XMI IDs (e.g. `Actor/(esm/_xxx)/StringTypeTextInput`). It does **not** expose the **platform-fixed, model-independent testids** that the React template (`judo-ui-react-template`) emits as literal string constants on app-wide singletons and infrastructure dialogs.

A downstream Playwright canonization audit (`BlackBeltTechnology/judo-tatami-tests`, change `canonize-e2e-locators-to-testid`, completed 2026-06-10 with 31/31 specs converted) identified **two confirmed-bug findings** caused entirely by this catalogue gap:

| Finding | Sites blocked | Description |
|---|---:|---|
| **F2 — Delete-confirm dialog buttons** | 65 | `delete-action-action-confirm`, `delete-action-action-cancel`, `row-delete-action-action-confirm`, `row-delete-action-action-cancel` (+ shared `scroll-dialog-description`) |
| **F8 — Bulk-op confirm dialogs** | 35 | `use-crud-dialog-execute`, `use-crud-dialog-close`, `use-crud-dialog-close-top` |

These DOM testids **already exist and are stable** — they are hardcoded string literals in the React template's runtime infrastructure components (`ConfirmationDialog.tsx.hbs`, `useCRUDDialog.tsx.hbs`, etc.). They are not interpolated from model XMI IDs because the components they live in are **app-global singletons** (rendered once per app via `DialogProvider`), not per-element generated UI. They have no model node for the existing `VisualElementHelper.java` traversal to anchor onto.

The downstream audit's expected-target reports (`/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §7.2 and `/home/balazs/Asztal/prompts/reports/exempt-locator-audit.md` §B) name **`judo-ui-e2e-template` as the sole repo responsible for the F2/F8 fix** — no DOM-side change is needed.

This change closes the F2 + F8 catalogue gap and, while doing so, also exposes adjacent **platform-fixed singleton testids** that fall in the same category (operation fault dialog, application selector dialog, application chrome, inline binary preview dialog, generic split-button menu). The archived precedent change `2026-03-05-expand-e2e-visual-element-ids` explicitly listed these as a Non-Goal ("Hardcoded singleton test IDs (`profile`, `submenu`, `application-breadcrumb`) — these are application-level, not per-page") — this change is the natural follow-up filling exactly that gap.

## What Changes

This change does TWO related things, both classified as Class I (catalogue-only) per the upstream-testid-fix workflow playbook — they share the theme "catalogue testid does not match DOM testid":

### (a) Expose platform-constant testids (F2 + F8 + adjacent)

- **Emit a new top-level `export const PlatformTestIds` object** in every generated `VisualElementIds.ts`, containing nested namespaces for each family of platform-fixed testids. The normative shape is in `specs/platform-constant-testids/spec.md`; summary by family (leaf-key → DOM testid):
  - `confirmDialog` — sub-namespaces `deleteAction` and `rowDeleteAction` each containing `{ confirm, cancel, dialogTitle }` (DOM `delete-action-action-confirm` etc.), plus shared `scrollDialogDescription` (DOM `scroll-dialog-description`)
  - `bulkOpDialog` — `execute` / `close` / `closeTop` (DOM `use-crud-dialog-execute` / `-close` / `-close-top`)
  - `operationFaultDialog` — `title` / `content` / `close` (DOM `fault-dialog-title` / `fault-dialog-content` / `close-fault-dialog`)
  - `applicationSelectorDialog` — `close` / `submit` (DOM `application-changer-close` / `-submit`)
  - `applicationChrome` — `breadcrumb` / `pageHeaderTitle` / `profile` / `submenu` (DOM `application-breadcrumb` / `application-page-header-title` / `profile` / `submenu`)
  - `splitButtonMenu` — single leaf (DOM `split-button-menu`); modeled as a leaf rather than a namespace because it is the only single-testid family
  - `inlineBinaryPreviewDialog` — `closeTop` / `close` (DOM `close-inline-binary-dialog-top-button` / `close-inline-binary-dialog-button`)

### (b) Fix tab `-tab` suffix to use the Tab XMI ID, not the inner VisualElement's XMI ID (F4)

- **Bugfix in `VisualElementHelper.java`**: the catalogue's `<view>.tabBar.<group>.tab` value currently equals `<inner-VisualElement-XMI-ID>-tab` because `collectChildNodes()` builds the tree from `tab.getElement()` (the inner `Group`/`VisualElement` shown when the tab is active) and then `renderChildNode()` interpolates `id = getXMIID(ve)` with `ve` being that inner element. The React template (`containers/widget-fragments/tabcontroller.hbs:25` → `ModeledTabs.tsx.hbs:100`) instead uses `${(getXMIID tab)}-tab` — the outer **`Tab`** model element's XMI ID. The catalogue and DOM therefore disagree, so `getByTestId(<view>.tabBar.<group>.tab)` always fails. The fix carries the `Tab`'s XMI ID alongside the inner element through `VisualElementNode` and uses it for the `-tab` suffix.
- **Clarifying spec scenario** added to the existing `expanded-element-extraction` capability under MODIFIED Requirements, locking the wording so future regressions are spec-failures.
- **Each leaf** in the namespace SHALL be an object of the form `{ id: <literal-testid-string> }`. This mirrors the existing leaf format (which uses `{ id, label }`) but omits `label` because these constants are platform-internationalised — the same testid appears next to differently-translated text in different locales and there is no single canonical label to record. Spec authors interact with testids only, never with labels, when locating these elements.
- **One implementation file is touched**: `VisualElementHelper.java` gains a new public static method that returns the `PlatformTestIds` block as a `String`. The Handlebars template `VisualElementIds.hbs` is extended by ONE line that calls this method after the existing per-`pageContainer` loop. No other generator change.
- **A new capability spec** `platform-constant-testids` is added documenting the contract (the complete list of testids + their namespacing). This capability spec is the source of truth for which testids are exposed; the React template's `data-testid` literals are the source of truth for what they map to — the spec documents the link.

### What this change does NOT do

- Does **not** modify `judo-ui-react-template`. All target DOM testids already exist there. This is purely a catalogue-side change.
- Does **not** include F13 (`ViewSignTable.actions.{add,set}` missing in some actors). The audit's status for F13 is `partial-rescind` ("confirmed PRESENT in ActionGroupTest god actor. MAY still be a gap in other actors. Spot-check before assuming missing"). There is no confirmed-bug location yet — the recommended action in the audit is "audit catalogue generator's `actions.{add,set}` emission for completeness", which is an investigation task, not a known-fix task. Folded into a separate future change once a failing model can be reproduced in this repo's itest.
- Does **not** fix the discovered `GodView-dialog-close` literal in `judo-ui-react-template/.../components/ApplicationSelector.tsx.hbs:46`. That literal is a hardcoded class-name leak in the React template (every actor emits `data-testid="GodView-dialog-close"` regardless of the actor name; introduced as `id=` long ago, converted to `data-testid=` in commit `a55bd388`). It is a bug in the React template, not in the catalogue. Exposing it as-is would cement the bug name in the catalogue contract; the right path is a separate small change in `judo-ui-react-template` to either interpolate the actor's XMI ID or replace the literal with a stable name like `application-selector-dialog-close`. See `design.md` "Bonus findings" for details.
- Does **not** introduce new heuristics for spec authors. Existing `getByTestId(<entry>.id)` continues to be the only API.
- Does **not** alter any existing exported object in `VisualElementIds.ts`. `PlatformTestIds` is purely additive; no existing tests break.
- Does **not** address F1 (sidebar nav), F3 (DataGrid checkboxes), F5 (actor menu ops), F6 (TabularReferenceField sub-actions), F9 (filter dialog chrome), F10 (duplicate TableCreateButton), F11 (MUI inline-edit), F13 (`ViewSignTable.actions.{add,set}`), F14 (JNG-6391 React race), or F15 (column filter operators). Those have separate proposed changes documented in the downstream audit reports.
- Does **not** emit `-action-confirm` / `-action-cancel` derived suffixes on **model-derived** action buttons that have a `.confirmation` property set (i.e. `action-call-confirm-check.fragment.hbs`, `LazyTable.tsx.hbs:746`, `EagerTable.tsx.hbs:584`). Those call sites use `${actionXMIID}-action-confirm` patterns where the XMI ID is already in the existing catalogue; spec authors can construct them today via string concatenation (`` `${MyView.actions.delete.id}-action-confirm` ``). A separate follow-up change could derive these as `.confirmId` / `.cancelId` properties for ergonomics, but that work is out of scope here.

## Capabilities

### New Capabilities

- **`platform-constant-testids`** — Expose React-template-emitted platform-fixed `data-testid` string literals (those whose values are not derived from any model element XMI ID) as a structured TypeScript `export const PlatformTestIds` object inside every generated `VisualElementIds.ts`.

### Modified Capabilities

- **`expanded-element-extraction`** — One requirement ("Tab elements emit tab wrapper IDs") gains a clarifying scenario locking the `-tab` suffix XMI ID source as the outer `Tab` model element (not the inner `VisualElement` returned by `Tab.getElement()`). The implementation is brought into conformance with the spec's pre-existing wording "matching the React template's `ModeledTabs.tsx.hbs` pattern".

## Impact

- **`VisualElementHelper.java`** (`judo-ui-playwright-e2e-template/src/main/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelper.java`): one new public static method (`getPlatformTestIdsExport()`) returning the literal `PlatformTestIds` TypeScript block as a Java text-block `String`. Method has no model parameters — it returns the same constant block for every actor. PLUS: small change to `VisualElementNode` (new `tabXmiId` field + getter + setter) and to the `TabController` branch of `collectChildNodes()` (record `getXMIID(tab)` alongside `setTabElement(true)`), and a one-line tweak to `renderChildNode()` to read the recorded Tab XMI ID instead of the inner element's ID for the `-tab` suffix. **Measured: +76 / -1 lines** (combined PlatformTestIds method + F4 fix + `tabXmiId` field/getter/setter).
- **`VisualElementIds.hbs`** (`judo-ui-playwright-e2e-template/src/main/resources/actor/playwright/helpers/visualElementIds/VisualElementIds.hbs`): one new line appended after the existing `{{# each ... }} {{/each}}` loop, calling `{{{getPlatformTestIdsExport}}}`.
- **Generated `VisualElementIds.ts`** in every actor: one new top-level `export const PlatformTestIds = { ... };` block at the end of the file. **Measured: +40 lines per generated file** (`ActionGroupTest/action_group_test__god`'s file grew from ~6282 to 6322 lines, with the new block being lines 6283–6322). Existing per-PageContainer exports unchanged. F4 fix has zero visible impact on the `ActionGroupTest` fixture because that model has no `TabController`; impact would surface on any actor with tabs.
- **`VisualElementHelperTest.java`**: new nested test class (`PlatformTestIdsExportTest`, 5 tests) verifying the returned string contains all expected leaf testids and parses as valid TypeScript (smoke-check via plain-text assertions, no JS runtime needed). PLUS: one new F4 regression test (`GetTsObjectExportTest.tabBranchSuffixUsesTabXmiIdNotInnerElementXmiId`) and one updated existing test (`GetTsObjectExportTest.tabElement`). **Measured: 419 total lines in the file** (untracked on JNG-6391 at apply time; pom.xml on this branch already pinned `junit-jupiter 5.11.4` + `mockito-core 5.14.2`, so no pom change was needed). All 26 tests pass.
- **Integration test** (`judo-ui-playwright-e2e-template-itest`, via `./mvnw clean install`): generated output must still pass `pnpm install` on the `ActionGroupTest` fixture. The added block is plain TypeScript with no imports. **Confirmed PASS** — `./mvnw clean install` exited green with all six reactor modules SUCCESS.
- **Downstream consumer (`BlackBeltTechnology/judo-tatami-tests`)**: no source change required. After this change ships, that repo will bump its `<judo-ui-react-template-version>` (or whichever pom property pins the e2e-template artifact — likely `<judo-ui-e2e-template-version>`), run `./regenerate-project.sh`, then a small back-pass over affected specs to convert label-based F2/F8 sites to `getByTestId(PlatformTestIds.confirmDialog.deleteAction.confirm.id)` etc. ~100 conversion sites become available with this single change.
