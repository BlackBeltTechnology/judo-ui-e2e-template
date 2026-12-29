## Definition of Done

- `./mvnw clean install` from this repo root exits green with all six reactor modules SUCCESS.
- New unit test `VisualElementHelperTest#filterLeafExportsAddNewFilter` passes; before the implementation it MUST fail (TDD red).
- New unit test `VisualElementHelperTest#platformTestIdsExportsFilterDialogOperators` passes; before the implementation it MUST fail (TDD red).
- No existing `VisualElementHelperTest` test regresses.
- One regenerated `VisualElementIds.ts` in `judo-ui-playwright-e2e-template-itest/ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts` contains:
  - At least one `Filter` leaf with an `addNewFilter: "<filterId>-add-new-filter"` line.
  - A `filterDialog: { operators: { ... } }` namespace inside the `PlatformTestIds` block containing all eleven operator leaves listed in `design.md` §"Per-operator testid mapping".
- The generated TypeScript is valid — the itest's `pnpm install` step (run as part of `clean install`) does not fail with TS parse errors.
- Commit message: `JNG-6391 expose Filter.addNewFilter + PlatformTestIds.filterDialog.operators catalogue leaves (F9 + F15)`.

## 1. TDD red — failing tests

- [ ] 1.1 In `judo-ui-playwright-e2e-template/src/test/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelperTest.java`, inside the existing `@Nested class GetTsObjectExportTest` (or wherever Filter-leaf tests live; check existing test layout), add a new `@Test void filterLeafExportsAddNewFilter()` that:
  - Constructs a `Filter` mock with XMI ID `"filter-1"` and some label.
  - Wraps it in a `PageContainer` via the existing test helpers.
  - Calls `VisualElementHelper.getTsObjectExport(pc)`.
  - Asserts the result contains: `addNewFilter: "filter-1-add-new-filter"`.
  - Asserts the result still contains the pre-existing four sibling lines (`dialogTitle:`, `actionCancel:`, `actionClearAll:`, `actionApply:`, `close:`) — anti-regression.
- [ ] 1.2 In the same test file, inside the existing `@Nested class PlatformTestIdsExportTest`, add a new `@Test void platformTestIdsExportsFilterDialogOperators()` that:
  - Calls `VisualElementHelper.getPlatformTestIdsExport()`.
  - Asserts the result contains the substring `filterDialog: {` (block opener).
  - Asserts the result contains the substring `operators: {` nested inside `filterDialog`.
  - For each of the eleven operator leaves, asserts the result contains the DOM testid string inside double-quotes. Use a `String[]` constant listing all eleven so failure messages name the missing operator. The eleven literals (from `design.md` §"Per-operator testid mapping"):
    - `"filter-operator-equal"`
    - `"filter-operator-not-equal"`
    - `"filter-operator-less-than"`
    - `"filter-operator-less-or-equal"`
    - `"filter-operator-greater-than"`
    - `"filter-operator-greater-or-equal"`
    - `"filter-operator-like"`
    - `"filter-operator-is-empty"`
    - `"filter-operator-is-not-empty"`
    - `"filter-operator-equals"`
    - `"filter-operator-not-equals"`
- [ ] 1.3 Confirm the existing test `exportContainsAllSevenFamilyNamespaceKeys` in `PlatformTestIdsExportTest` is updated to assert eight family keys (adding `filterDialog:` to the asserted-present list). This is part of the closed-list extension documented in `design.md` §D4.
- [ ] 1.4 Run `./mvnw test -pl judo-ui-playwright-e2e-template`. Confirm the new tests FAIL (red) AND the updated existing test fails on the eighth-family assertion. Capture the failure modes (missing-substring assertion errors).

## 2. Implementation — Filter leaf `addNewFilter` (F9 catalogue half)

- [ ] 2.1 Open `judo-ui-playwright-e2e-template/src/main/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelper.java`.
- [ ] 2.2 Locate the `else if (ve instanceof Filter)` branch inside `generateTsChildren` (currently lines 336-349).
- [ ] 2.3 The current emission ends with:
  ```java
  sb.append(indent).append("  close: \"").append(id).append("-close\"\n");
  ```
  Modify the `close` line to add a trailing comma and append the new `addNewFilter` line AFTER it:
  ```java
  sb.append(indent).append("  close: \"").append(id).append("-close\",\n");
  sb.append(indent).append("  addNewFilter: \"").append(id).append("-add-new-filter\"\n");
  ```
  Note: `addNewFilter` is now the terminal entry and has NO trailing comma; `close` previously had no trailing comma and now does. This preserves the convention "last sibling has no comma".
- [ ] 2.4 Verify no other call sites are affected. The trailing-comma is already handled by the caller's standard logic (`}\n` appended outside this block).

## 3. Implementation — `PlatformTestIds.filterDialog.operators` (F15 catalogue half)

- [ ] 3.1 In the same file, locate the `PLATFORM_TEST_IDS_EXPORT` Java text block (currently lines ~370-422).
- [ ] 3.2 Insert a new top-level entry after `inlineBinaryPreviewDialog: { ... },` (or any other stable position; ordering inside the object literal is not normatively required). Use the exact content:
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
- [ ] 3.3 Preserve two-space indentation inside the text block to match the surrounding entries. Watch for the Java text-block's leading-whitespace stripping behaviour (`"""`-strings auto-strip the common leading whitespace from each line — verify the diff looks correct by recompiling and inspecting the generated output, NOT just by reading the source).

## 4. TDD green

- [ ] 4.1 Re-run `./mvnw test -pl judo-ui-playwright-e2e-template`. Confirm:
  - The new test `filterLeafExportsAddNewFilter` PASSES.
  - The new test `platformTestIdsExportsFilterDialogOperators` PASSES.
  - The updated `exportContainsAllSevenFamilyNamespaceKeys` (now asserting eight families) PASSES.
  - ALL previously-passing tests still pass.
- [ ] 4.2 If any test fails on a string-content assertion, inspect the actual helper output (`System.out.println(VisualElementHelper.getPlatformTestIdsExport())` in a scratch test) to identify the mismatch — common causes: text-block leading-whitespace stripping, missed comma, mis-spelled kebab-case suffix.

## 5. Spec lockdown

- [ ] 5.1 Author `openspec/changes/expose-filter-dialog-chrome-and-operators-catalogue/specs/expanded-element-extraction/spec.md` with one MODIFIED requirement covering Filter-leaf emission, two scenarios:
  - `Filter leaf exposes addNewFilter alongside the existing five sibling testids`
  - `addNewFilter is derived from the Filter's XMI ID with the suffix '-add-new-filter'`
- [ ] 5.2 Author `openspec/changes/expose-filter-dialog-chrome-and-operators-catalogue/specs/platform-constant-testids/spec.md` with one ADDED requirement covering the new `filterDialog.operators` namespace, two scenarios:
  - `PlatformTestIds.filterDialog.operators exposes the eleven operator leaves`
  - `Both equal/equals and notEqual/notEquals twin pairs are present (D1)`
- [ ] 5.3 Spec scenarios use the catalogue's standard `GIVEN ... WHEN ... THEN ...` form. Reference React-template source line numbers (`filter-helper.ts.hbs:17-27` for the enum) in a `NOTE` block.
- [ ] 5.4 Do NOT touch `openspec/specs/expanded-element-extraction/spec.md` or `openspec/specs/platform-constant-testids/spec.md` directly — the MODIFIED / ADDED blocks in the change folder are applied to the live specs only when the operator archives this change.

## 6. Integration build

- [ ] 6.1 Run `./mvnw clean install` from the repo root. Confirm:
  - All six reactor modules report SUCCESS.
  - `judo-ui-playwright-e2e-template-itest` does not fail during the `pnpm install` step.
- [ ] 6.2 Open `judo-ui-playwright-e2e-template-itest/ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts`. Verify:
  - At least one Filter leaf shows the new `addNewFilter: "<filterId>-add-new-filter"` line alongside the existing sibling lines.
  - The trailing `PlatformTestIds` block contains a `filterDialog: { operators: { ... } }` sub-block with all eleven operator entries.
- [ ] 6.3 Spot-check one Filter leaf: the `addNewFilter` value's prefix MUST equal that leaf's `id` value (same `<filterId>`), and the suffix MUST be exactly `-add-new-filter`.

## 7. Communication

- [ ] 7.1 In the implementation commit message, reference the downstream audit report by absolute path: `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §F9 + §F15. Reference the companion React-template change folder: `judo-ui-react-template/openspec/changes/testid-filter-dialog-chrome-and-operators/`.
- [ ] 7.2 After the change merges, post a short note to the operator listing:
  - (a) The new catalogue paths spec authors should use in `judo-tatami-tests`:
    - `<Filter>.addNewFilter` for the per-Filter Add-new-filter button (F9).
    - `PlatformTestIds.filterDialog.operators.<opName>.id` for operator MenuItems (F15).
  - (b) The release-ordering constraint: this catalogue change is shippable independently, but the new entries only become useful downstream after BOTH this change AND the companion React-template change `testid-filter-dialog-chrome-and-operators` are released and the consumer bumps both versions.
  - (c) The twin-naming note (D1): Boolean and Enumeration columns use `equals` / `notEquals`; Numeric and String columns use `equal` / `notEqual`. Spec authors must pick the form matching the column's data type. See `design.md` §D1 for the rationale.

## 8. Commit

- [ ] 8.1 `git add` only:
  - `judo-ui-playwright-e2e-template/src/main/java/.../VisualElementHelper.java`
  - `judo-ui-playwright-e2e-template/src/test/java/.../VisualElementHelperTest.java`
  - `openspec/changes/expose-filter-dialog-chrome-and-operators-catalogue/**`
- [ ] 8.2 Commit on the current `feature/JNG-6391_Test_Data-TestId` branch with message:
  `JNG-6391 expose Filter.addNewFilter + PlatformTestIds.filterDialog.operators catalogue leaves (F9 + F15)`
- [ ] 8.3 Do NOT modify `pom.xml`, the workflow playbook, or downstream `judo-tatami-tests` in this commit. Those are separate follow-ups.

## 9. Out-of-scope reminders (do NOT do in this change)

- [ ] 9.1 Do NOT modify `judo-ui-react-template`. The DOM-side emission ships in the companion change.
- [ ] 9.2 Do NOT touch the other four `Filter` leaf properties (`dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close`).
- [ ] 9.3 Do NOT introduce per-Filter operator leaves (`<Filter>.operators.{...}`). Operators are platform-universal — see `design.md` §D3.
- [ ] 9.4 Do NOT add catalogue entries for `addAttributeFilter`, `operatorSelect`, or any other Filter-dialog wrapper element. See `design.md` §D2.
- [ ] 9.5 Do NOT add a `label` property to operator leaves under `PlatformTestIds.filterDialog.operators`. See `design.md` §D5.
- [ ] 9.6 Do NOT address findings F1, F3, F5, F6, F10, F13, F14 — those have separate proposed changes documented in the downstream audit.
