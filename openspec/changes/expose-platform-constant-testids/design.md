## Context

### Two kinds of `data-testid` in the React template

Every `data-testid` attribute emitted by `judo-ui-react-template` falls into one of two categories:

**(A) Model-derived testids** — the value is interpolated from a model element's XMI ID via Handlebars `{{ getXMIID this }}` or runtime `${node.id}` where `node.id` is the XMI ID resolved at React-render time. Examples:
```hbs
<TextField data-testid="{{ getXMIID this }}" .../>        <!-- TextInput template -->
<Tab data-testid={`${c.id}-tab`} .../>                    <!-- ModeledTabs.tsx.hbs -->
<Button data-testid={`${id}-action-confirm`} ... />        <!-- ConfirmationDialog, when id = action XMI ID -->
```

For (A), `VisualElementHelper.java`'s existing tree walk produces the catalogue entries. The archived precedent change `2026-03-05-expand-e2e-visual-element-ids` already extended (A) coverage to: Flex containers, table sub-components (toolbar/row/columns/filters), tab `-tab` suffixes, BinaryTypeInput sub-actions (`-download` etc.), Filter sub-actions (`-action-cancel` etc.), and page-level action button groups.

**(B) Platform-fixed literal testids** — the value is a hardcoded string literal **independent of any model**. Examples:
```hbs
<Button data-testid="use-crud-dialog-execute" ... />       <!-- useCRUDDialog.tsx.hbs:240 -->
<DialogTitle data-testid="fault-dialog-title" ... />       <!-- OperationFaultDialog.tsx.hbs:51 -->
<Breadcrumbs data-testid="application-breadcrumb" ... />   <!-- CustomBreadcrumb.tsx.hbs:195 -->
```

For (B), there is no model element to anchor the catalogue entry on. These testids exist on **app-global singleton components** rendered once per app (via `DialogProvider`, root `<Layout>`, etc.). The existing tree walk produces nothing for them. They are the focus of this change.

There is a third "hybrid" sub-case where (A) and (B) blend: `DeleteAction.fragment.hbs:5` passes the **literal string** `'delete-action'` as the `id` argument to `openConfirmDialog`, which is then interpolated by `ConfirmationDialog.tsx.hbs:55` as `` `${id}-action-confirm` `` to produce the final DOM testid `delete-action-action-confirm`. Both the prefix and the suffix are literals; nothing comes from the model. This is treated as a pure (B) case here — the resulting DOM testid is a fixed string that does not vary across actors or models.

### Why this can be a pure-template change

The complete set of (B) testids is known by static inspection of `judo-ui-react-template`'s sources at the version pinned in the e2e-template's downstream consumer. They do not change unless the React template ships a new release. Therefore the catalogue's exposed values can be a plain literal block in the generator — they need no model parameter, no Handlebars helper traversal, no test fixture variation. One static method on a Java helper class returns the same string for every actor.

### Source survey (judo-ui-react-template, as of this change's drafting)

A grep of `data-testid="<literal>"` (no `${`, no `{{`) in `judo-ui-react/src/main/resources/actor/src/**/*.hbs` produced this exhaustive set, grouped by source file:

| # | DOM testid | Source `.hbs` | Containing element | Family |
|---|---|---|---|---|
| 1 | `delete-action-action-confirm` | `pages/actions/DeleteAction.fragment.hbs:5` (prefix) + `components/dialog/ConfirmationDialog.tsx.hbs:55` (suffix) | confirm button "Yes" | confirmDialog |
| 2 | `delete-action-action-cancel` | (same pair) | cancel button "No" | confirmDialog |
| 3 | `delete-action-dialog-title` | (same pair) — `ConfirmationDialog.tsx.hbs:45` (suffix) | dialog title | confirmDialog |
| 4 | `row-delete-action-action-confirm` | `pages/actions/RowDeleteAction.fragment.hbs:5` (prefix) + `ConfirmationDialog.tsx.hbs:55` (suffix) | confirm button | confirmDialog |
| 5 | `row-delete-action-action-cancel` | (same pair) | cancel button | confirmDialog |
| 6 | `row-delete-action-dialog-title` | (same pair) | dialog title | confirmDialog |
| 7 | `scroll-dialog-description` | `ConfirmationDialog.tsx.hbs:47` | description text container (shared, all confirm dialogs) | confirmDialog |
| 8 | `use-crud-dialog-execute` | `hooks/useCRUDDialog.tsx.hbs:240` | bulk-op confirm button | bulkOpDialog |
| 9 | `use-crud-dialog-close` | `hooks/useCRUDDialog.tsx.hbs:233` | bulk-op close button | bulkOpDialog |
| 10 | `use-crud-dialog-close-top` | `hooks/useCRUDDialog.tsx.hbs:199` | bulk-op top-right close icon | bulkOpDialog |
| 11 | `fault-dialog-title` | `components/dialog/OperationFaultDialog.tsx.hbs:51` | operation fault dialog title | operationFaultDialog |
| 12 | `fault-dialog-content` | `components/dialog/OperationFaultDialog.tsx.hbs:57` | operation fault dialog content | operationFaultDialog |
| 13 | `close-fault-dialog` | `components/dialog/OperationFaultDialog.tsx.hbs:73` | operation fault dialog close button | operationFaultDialog |
| 14 | `application-changer-close` | `components/ApplicationSelector.tsx.hbs:81` | app selector dialog close | applicationSelectorDialog |
| 15 | `application-changer-submit` | `components/ApplicationSelector.tsx.hbs:92` | app selector dialog submit | applicationSelectorDialog |
| 16 | `application-breadcrumb` | `components/CustomBreadcrumb.tsx.hbs:195` | global breadcrumb bar | applicationChrome |
| 17 | `application-page-header-title` | `components/PageHeader.tsx.hbs:98` | page header title text | applicationChrome |
| 18 | `profile` | `layout/BottomMenu/BottomProfile/index.tsx.hbs:135` AND `layout/Drawer/DrawerContent/DrawerProfile/index.tsx.hbs:220` | user profile button (responsive: one of the two renders at a time) | applicationChrome |
| 19 | `submenu` | `layout/BottomMenu/index.tsx.hbs:295` | submenu container | applicationChrome |
| 20 | `split-button-menu` | `containers/dialog.tsx.hbs:290` | split-button dropdown MenuList | splitButtonMenu |
| 21 | `close-inline-binary-dialog-top-button` | `utilities/file-handling.tsx.hbs:68` | inline binary preview dialog top close icon | inlineBinaryPreviewDialog |
| 22 | `close-inline-binary-dialog-button` | `utilities/file-handling.tsx.hbs:87` | inline binary preview dialog close button | inlineBinaryPreviewDialog |

Total: **22 testids across 7 family namespaces**.

The survey was performed against the React template version pinned in `judo-tatami-tests` at the time this change was drafted (`1.0.0.20260430_100552_ece889b7_feature_JNG_6393_Same_test_data_ids_in_multiple_div`). The implementing agent SHOULD repeat the grep against the React template version pinned in this repo's downstream-consumer pom at implementation time to catch any drift. The grep command is provided in tasks.md §1.

## Goals / Non-Goals

**Goals:**
- Every platform-fixed (model-independent) `data-testid` literal in `judo-ui-react-template`'s `actor/src/**/*.hbs` is exposed as a stable, namespaced entry under `PlatformTestIds` in every actor's `VisualElementIds.ts`.
- The block is purely additive — existing exports `ActorDashboard`, `<View>Form`, `<View>Table`, etc. are unchanged.
- The block's structure is camelCase nested namespaces matching the family taxonomy in the design survey above.
- The integration test (`./mvnw clean install` running `pnpm install` on generated fixtures) continues to pass.
- A unit test exists asserting every expected testid string appears in the generator output, so future React-template drift causes a deterministic test failure rather than silent catalogue rot.

**Non-Goals:**
- **No React-template changes.** The 22 DOM testids surveyed already exist and are stable; spec authors who use them today (label-based) work fine — this change is for ergonomics and rename-resistance, not bug-fixing.
- **No model-derived confirm-suffix emission.** Action buttons that have a `.confirmation` set generate DOM testids `${actionXMIID}-action-confirm` / `-action-cancel` / `-dialog-title`, where `${actionXMIID}` is already in the catalogue. Spec authors can string-concat today: `` `${MyView.actions.delete.id}-action-confirm` ``. A future change MAY add `.confirmId` / `.cancelId` / `.dialogTitleId` derived properties on action leaves for ergonomics; that scope is intentionally excluded here to keep this change atomic and reviewable.
- **No filter-dialog chrome (F9), DataGrid checkboxes (F3), sidebar nav (F1), actor menu (F5), TabularReferenceField sub-actions (F6), column filter operators (F15), MUI inline-edit controls (F11), JNG-6391 React stacked-dialog race (F14), `TransferObjectTableCreateButton` duplication (F10), `ViewSignTable.actions.{add,set}` gap (F13).** These have separate proposed changes documented in the downstream audit (`/home/balazs/Asztal/prompts/reports/exempt-locator-audit.md` and `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §7.2).
- **No removal of leaves where `data-testid` is interpolated from runtime React state but the runtime value is constant.** E.g. `MenuList data-testid={\`${name}-menu\`}` in `SingleRelationInput.tsx.hbs:276` — `name` here is the React `name` prop (model-derived field name), so this is a (A)-class testid and already in scope of `expanded-element-extraction`, not this change.
- **No "label" property on PlatformTestIds leaves.** Existing leaves use `{ id, label }` where label is the EMF model element's display label. Platform-fixed testids have no model element and no canonical label (the visible text is i18n-resolved and varies by locale). Spec authors interact with the testid string only; including a misleading label would be worse than omitting it.

## Decisions

### D1: Single new top-level export, `PlatformTestIds`

**Decision**: Emit one new `export const PlatformTestIds = { ... };` block at the end of every generated `VisualElementIds.ts`, after the existing `export const <PageContainer> = ...` loop.

**Rationale**: Mirrors the existing one-export-per-PageContainer pattern. A single top-level name keeps the import line trivial (`import { PlatformTestIds } from '../helpers/visualElementIds/VisualElementIds';`) and makes the platform-vs-model distinction visually obvious in spec code. Spec authors write `PlatformTestIds.confirmDialog.deleteAction.confirm.id` — long but unambiguous.

**Alternatives considered**:
- One export per family (`export const ConfirmDialog = ...; export const BulkOpDialog = ...;`). Rejected — pollutes the import namespace and risks future name collisions with model-derived exports (e.g. a model could plausibly have an Entity called `ConfirmDialog`, producing a collision).
- Putting the constants in a separate file (`PlatformTestIds.ts`). Rejected — adds a second import for every spec, increases generator complexity (a second `.hbs` to maintain). Keeping it in one file matches the user's intuition ("introduce it in the helper and it should work fine").

### D2: Leaf format is `{ id: <string> }`, no `label`

**Decision**: Each leaf object contains a single `id` property. No `label` property is emitted on `PlatformTestIds` leaves.

**Rationale**: The existing leaf format `{ id, label }` has `label` populated from the EMF model element. Platform-fixed testids have no model element and no canonical label — the visible text is `t('judo.modal.confirm.confirm-delete', { defaultValue: '...' })`, locale-dependent, and not stable across template releases. Spec authors should never locate these elements by label; the whole point of exposing them in the catalogue is to switch from label-based locators (`getByText('Yes')`) to testid-based ones. Omitting `label` makes that intent unambiguous.

**Alternatives considered**:
- Include `label` with the English `defaultValue` extracted from the i18n key. Rejected — couples the catalogue to the React template's i18n default text, which is not part of any stable API.
- Include `label: ""`. Rejected — adds noise and may mislead spec authors into thinking the empty string is meaningful.

### D3: Namespacing by family, camelCase keys

**Decision**: Six top-level family keys under `PlatformTestIds`: `confirmDialog`, `bulkOpDialog`, `operationFaultDialog`, `applicationSelectorDialog`, `applicationChrome`, `splitButtonMenu`, `inlineBinaryPreviewDialog`. Within each, leaf keys are camelCase descriptive names (e.g. `confirm`, `cancel`, `dialogTitle`, `execute`, `closeTop`). Inside `confirmDialog`, the two distinct prefixes (`delete-action` / `row-delete-action`) appear as nested sub-namespaces `deleteAction` / `rowDeleteAction`, each containing `{ confirm, cancel, dialogTitle }`.

**Rationale**: Family grouping matches the React template's source-file boundaries (one family per `.hbs` file) which is the most stable taxonomy available. CamelCase matches the existing `VisualElementIds.ts` convention. Two-level nesting (`PlatformTestIds.confirmDialog.deleteAction.confirm.id`) is verbose but self-documenting and prevents collisions if more confirm-dialog prefixes are added later (e.g. a future `'save-action'` literal would just become `PlatformTestIds.confirmDialog.saveAction.confirm.id`).

**Alternatives considered**:
- Flat top-level (`PlatformTestIds.deleteActionConfirm`, `PlatformTestIds.rowDeleteActionConfirm`, `PlatformTestIds.bulkOpExecute`). Rejected — readable but loses the "this is a confirm-dialog" grouping that helps spec authors navigate.
- Two-level (`PlatformTestIds.confirmDialog.deleteActionConfirm`). Rejected — mid-way between the chosen design and the flat alternative, with no advantage over either.

### D4: `scroll-dialog-description` lives under `confirmDialog`, not at `confirmDialog.deleteAction`

**Decision**: `scroll-dialog-description` is emitted at `PlatformTestIds.confirmDialog.scrollDialogDescription.id` (not under any prefix sub-namespace).

**Rationale**: This testid is hardcoded in `ConfirmationDialog.tsx.hbs:47` with no prefix interpolation: `<DialogContentText data-testid="scroll-dialog-description" ...>`. Every confirm dialog (delete-action AND row-delete-action AND any future literal-prefix call site) shares the same description-text testid. Modeling it as shared at the `confirmDialog` level reflects that reality. Spec authors who need to scope the description to a specific dialog can chain `page.getByTestId(<prefix-dialog-title>).locator('xpath=ancestor::*[@role="dialog"]').getByTestId(PlatformTestIds.confirmDialog.scrollDialogDescription.id)` or similar — but in practice the description text is rarely asserted on (operator preference is to assert on the confirm button click outcome, not the dialog text).

### D5: `profile` testid is emitted once even though two `.hbs` files emit it

**Decision**: `PlatformTestIds.applicationChrome.profile.id = "profile"` is emitted once.

**Rationale**: `BottomMenu/BottomProfile/index.tsx.hbs` and `Drawer/DrawerContent/DrawerProfile/index.tsx.hbs` both emit `data-testid="profile"`. They are mutually exclusive at runtime — the responsive layout picks one based on viewport width. The DOM never has two `data-testid="profile"` simultaneously. Catalogue exposes the single string; spec authors `getByTestId(PlatformTestIds.applicationChrome.profile.id)` and Playwright's strict-mode finds exactly one match per session.

### D6: Implementation lives in `VisualElementHelper.java`, not a new helper class

**Decision**: Add one new public static method `getPlatformTestIdsExport()` to the existing `VisualElementHelper.java` class. Returns the literal block as a `String`. No new Java class. Annotate with `@TemplateHelper` is **already on the class** (line 35), so the new method is automatically discoverable from Handlebars.

**Rationale**: Single-responsibility could argue for a new class (`PlatformTestIdsHelper.java`) since this method doesn't touch the model. Counter-argument: every `VisualElementIds.ts` file is generated by exactly one helper class today; co-locating keeps the "where is this generated" question one-stop. The method is ~50 lines including a Javadoc-documented constant table; a new class for this is overkill. If the platform-constant scope grows substantially in future (e.g. dozens of dialogs added), refactoring out to a dedicated class is cheap.

**Alternatives considered**:
- Put the literal string in a new `.hbs` partial included from `VisualElementIds.hbs`. Rejected — Handlebars partials in this repo are not used for inline literals; convention is "Java method returns the rendered substring, .hbs assembles the file". Following convention keeps the diff small.
- Use Java resource loading to read a `.ts.template` file shipped in `src/main/resources/`. Rejected — adds I/O at generation time for content that is trivially small and changes only when the React template changes. Static `String` is simpler.

### D7a: F4 — tab `-tab` suffix uses the wrong XMI ID (Tab element vs inner VisualElement)

**Investigation findings** (grounded against `/home/balazs/judo-ng/template/judo-ui-react-template/judo-ui-react/src/main/resources/`):

1. React-template DOM emission:
   - `actor/src/containers/widget-fragments/tabcontroller.hbs:21–46` builds a `childTabs` array. Line 25 sets `id: '{{ getXMIID tab }}'` — the **outer `Tab` model element**'s XMI ID, not the inner `tab.element`.
   - `actor/src/components/ModeledTabs.tsx.hbs:100` consumes that `id` and renders `<Tab ... data-testid={\`${c.id}-tab\`} ... />`. So the DOM testid is `<Tab.XMIID>-tab`.

2. E2e-generator catalogue emission:
   - `VisualElementHelper.collectChildNodes()` for `TabController`: iterates `tabController.getTabs()`, but builds the catalogue subtree from `tab.getElement()` (the inner `VisualElement`), tags those nodes with `setTabElement(true)`, and does NOT carry the `Tab`'s XMI ID anywhere.
   - `VisualElementHelper.renderChildNode()`: when `child.isTabElement()` is true, emits `tab: "<id>-tab"` where `id = getXMIID(ve)` and `ve = child.getElement()` — i.e. the **inner VisualElement's XMI ID**, not the `Tab`'s.

Result: the catalogue says `<inner-VisualElement.XMIID>-tab`, the DOM says `<Tab.XMIID>-tab`. They do not match for any tab. `getByTestId(<view>.tabBar.<group>.tab)` cannot resolve. This is F4 as documented in the canonization audit at `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §F4.

**Decision**: Carry the `Tab`'s XMI ID alongside the inner `VisualElement` through `VisualElementNode`. Add a `String tabXmiId` field with setter/getter (defaults to null for non-tab nodes). In `collectChildNodes()`'s `TabController` branch, after `setTabElement(true)`, also call `setTabXmiId(getXMIID(tab))`. In `renderChildNode()`'s tab-element branch, change `"  tab: \"" + id + "-tab\",\n"` to use the recorded Tab XMI ID instead of the inner element's `id`.

**Rationale**: Minimal invasive change. `VisualElementNode` already carries other tab-related state (`tabElement` boolean); a sibling field for the Tab's XMI ID is a natural extension. Alternative considered: pass `Tab` itself as a node parameter and resolve at render time — rejected because it widens the type of payload `VisualElementNode` holds and forces more `instanceof` shape changes in the renderer.

**Spec impact**: The existing requirement "Tab elements emit tab wrapper IDs" in `expanded-element-extraction` already says `{elementXmiId}-tab` is the value and mandates "matching the React template's `ModeledTabs.tsx.hbs` pattern". The wording is ambiguous about WHICH `elementXmiId` (Tab vs inner VisualElement), but the cross-reference to `ModeledTabs.tsx.hbs` makes the intent unambiguous given the React-template investigation above. This change does not REWRITE that requirement; it adds a clarifying Scenario that names the Tab outer element explicitly so future regressions are spec-failures, not silent drift.

### D7b: Bonus finding — `GodView-dialog-close` literal in `ApplicationSelector.tsx.hbs:46`

During re-survey of platform-constant testids with a case-insensitive regex (`'data-testid="[A-Za-z][A-Za-z0-9_-]+"'`), one additional literal was discovered that the initial lowercase-only survey missed: `data-testid="GodView-dialog-close"` on `actor/src/components/ApplicationSelector.tsx.hbs:46`.

Git history (`git show a55bd388 -- .../ApplicationSelector.tsx.hbs`) shows this string was originally `id="GodView-dialog-close"` and was converted to `data-testid=` by commit `a55bd388` ("change id to data-testid on mui components (#557)") without replacing the hardcoded `GodView` token. Every generated actor's ApplicationSelector therefore emits the literal `data-testid="GodView-dialog-close"` regardless of the actor name. This is a bug in `judo-ui-react-template`: the string `GodView` is a leak from a specific test actor that was never meant to be baked into the template.

**Decision**: Do NOT expose `GodView-dialog-close` under `PlatformTestIds.applicationSelectorDialog`. Two reasons:
1. The literal value is buggy. Catalogue should not cement a bug-named testid into its contract.
2. The fix path is upstream in `judo-ui-react-template` (interpolate the actor's XMI ID, or replace with a stable name like `application-selector-dialog-close`). Once that ships, this catalogue can expose the corrected testid under a clean leaf name.

**Action**: A separate one-line OpenSpec change in `judo-ui-react-template` should be filed to fix `ApplicationSelector.tsx.hbs:46`. Until that ships, spec authors locating this element can fall back to label-based locators or use the un-canonical literal directly. This change tracks the discovery but takes no action on it.

### D8: Test strategy — string-content assertions, not TypeScript parsing

**Decision**: The unit test (`VisualElementHelperTest.PlatformTestIdsExportTest`) asserts that the returned String contains every DOM testid literal as a substring AND that it follows the agreed structural shape (top-level `export const PlatformTestIds = {`, closing `};`, expected family namespace keys present). It does NOT compile the string as TypeScript or evaluate it as JavaScript.

**Rationale**: The integration test (`./mvnw clean install` → `pnpm install` on generated fixtures) is the TypeScript validity gate. For F4 specifically, the integration test additionally verifies that the generated `VisualElementIds.ts` for the `ActionGroupTest` model's god actor contains tab suffix values that match the DOM emitted by `judo-ui-react-template` for the same model — if the F4 fix is not applied, the `-tab` value is the wrong XMI ID and a downstream e2e spec using `getByTestId(<view>.tabBar.<group>.tab)` fails. The unit test (see tasks §7) asserts the same property directly without needing a running browser. The unit test's job is to fail noisily if a developer accidentally renames a testid constant or forgets a family. Substring + structure checks catch the failure modes cheaply (no Node.js runtime needed in the JUnit test).

## Source-of-truth links

- DOM testid emission source: `BlackBeltTechnology/judo-ui-react-template`, file paths listed in the survey table above. Implementing agent's grep command: see tasks.md §1.
- Downstream audit driving this change: `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §7.2 (cluster A item "expose-hardcoded-platform-confirm-testids", 100 conversion yield) and `/home/balazs/Asztal/prompts/reports/exempt-locator-audit.md` §B (F2, F8 rows; "Target Repo(s)" column = "judo-ui-e2e-template only").
- Archived precedent change (sibling capability): `openspec/changes/archive/2026-03-05-expand-e2e-visual-element-ids/` — same repo, established the pattern of suffixed sub-action IDs and listed `profile`/`submenu`/`application-breadcrumb` as Non-Goals exactly because they belong here.
- The capability spec being added: `openspec/changes/expose-platform-constant-testids/specs/platform-constant-testids/spec.md` (this change folder).
