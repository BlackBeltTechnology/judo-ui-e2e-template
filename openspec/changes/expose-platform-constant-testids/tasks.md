<!--
Definition of Done for this change:
1. `./mvnw clean install` from this repo root passes (compilation + unit tests + itest module).
2. The generated `VisualElementIds.ts` in every itest actor fixture contains the new `export const PlatformTestIds = { ... };` block.
3. `pnpm install` (run automatically by the itest) succeeds on every actor fixture.
4. The existing per-PageContainer exports in every `VisualElementIds.ts` are altered ONLY by the F4 fix — specifically, `tab` property values on TabController-derived branch nodes change from `<inner-VisualElement.XMIID>-tab` to `<Tab.XMIID>-tab`. No other byte changes outside that line family AND outside the new `PlatformTestIds` block.
5. New unit test `VisualElementHelperTest.PlatformTestIdsExportTest` passes and asserts every DOM testid string listed in `design.md` §Source-survey table appears in the helper's output.
6. New unit test `VisualElementHelperTest.TabSuffixUsesTabXmiIdTest` (or scenario added under `GetTsObjectExportTest`) passes and asserts the `-tab` suffix on a tab-branch node equals the `Tab` model element's XMI ID, not the inner `VisualElement`'s.
7. Capability spec `platform-constant-testids` exists in `openspec/specs/` after the change is archived; capability spec `expanded-element-extraction` gains one clarifying Scenario under the "Tab elements emit tab wrapper IDs" requirement.
-->

## 1. Pre-flight: verify the React template survey is current

- [x] 1.1 Read `design.md` §Source survey (the table of 22 DOM testids).
- [x] 1.2 Determine which version of `judo-ui-react-template` is pinned by the downstream consumer of this repo. Two ways to find it: (a) check the version property `<judo-ui-react-template-version>` in `BlackBeltTechnology/judo-tatami-tests`'s root `pom.xml` if that repo is accessible, OR (b) inspect the sibling React template checkout at `/home/balazs/judo-ng/template/judo-ui-react-template/judo-ui-react/src/main/resources/actor/src/` — this is the source-of-truth for what testids exist at integration test time. (Note: this repo's itest module `judo-ui-playwright-e2e-template-itest` does NOT regenerate a React frontend; it only exercises the e2e/playwright generator. Use the sibling React template checkout for the React-side survey.)
- [x] 1.3 Run the survey grep against the pinned React template:
  ```bash
  cd /home/balazs/judo-ng/template/judo-ui-react-template/judo-ui-react/src/main/resources && \
    grep -rEn "data-testid=[\"\\\`][a-z][a-z0-9-]+[\"\\\`]" --include="*.hbs" 2>/dev/null | grep -v '{{' | sort -u
  ```
  This finds every `data-testid="<lowercase-literal>"` line where the value is a pure literal (no `${...}` interpolation, no Handlebars `{{...}}` expression). Compare the result to `design.md` §Source-survey table.
- [x] 1.4 If the grep finds testids NOT in the table, decide per-testid: (a) add to the table + tasks below (preferred if the testid lives on a singleton infrastructure component matching the existing families); or (b) update this proposal's "What this change does NOT do" section explaining why it's excluded. Do not silently drop discovered testids.
- [x] 1.5 If the grep MISSES testids that ARE in the table, this means the React template version has removed them. Flag in chat — likely indicates the React template has changed and the change scope needs revisiting before implementation.
- [x] 1.6 Also run the prefix-literal survey to find `openConfirmDialog('<literal>', ...)` and similar call-site literal id args. NOTE: a plain `grep -E` cannot span newlines, and the call sites span lines (newline between `(` and `'`), so use a multi-line capable matcher:
  ```bash
  cd /home/balazs/judo-ng/template/judo-ui-react-template/judo-ui-react/src/main/resources && \
    find actor -name "*.hbs" -print0 | xargs -0 perl -0777 -ne \
      'while(/openConfirmDialog\(\s*'\''([^'\'']+)'\''/g){print "$ARGV: $1\n"}'
  ```
  Confirm the only outputs are `'delete-action'` (from `pages/actions/DeleteAction.fragment.hbs`), `'row-delete-action'` (from `pages/actions/RowDeleteAction.fragment.hbs`), and `'{{ getXMIID button }}'` (from `fragments/container/action-call-confirm-check.fragment.hbs` — this is a model-derived XMI ID, NOT a platform literal, and is correctly out of scope per non-goal item in proposal.md). Any other literal-id call site is an additional confirmDialog sub-namespace to add.

## 2. Add the generator method

- [x] 2.1 Open `judo-ui-playwright-e2e-template/src/main/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelper.java`.
- [x] 2.2 Add a new public static method `getPlatformTestIdsExport()` to the class. The method takes NO parameters and returns a `String`. It SHALL be annotated as a `@TemplateHelper`-discoverable method — note the class already has `@TemplateHelper` on the class declaration (line 35), so any new `public static` method on it is automatically callable from Handlebars by its method name. No new import needed.
- [x] 2.3 The method body SHALL return a single multi-line string. The string SHALL be a valid TypeScript fragment of the exact shape specified in spec.md §"PlatformTestIds export shape" — a top-level `export const PlatformTestIds = { ... };` with the seven family namespaces and all 22 testid leaves from the source survey.
- [x] 2.4 Use Java text blocks (`""" ... """`) for the literal block — the parent pom pins `<maven.compiler.source>21</maven.compiler.source>` so they are fully supported. Use plain double-quoted TypeScript strings around testid values (no backticks needed; values contain no special characters).
- [x] 2.5 Format the returned string with two-space indentation matching the existing `toTsObjectExport()` output convention (`VisualElementHelper.java:201` onward). Trailing newline at end of file is acceptable.
- [x] 2.6 The method SHALL be idempotent and pure — no model access, no I/O, no side effects. Multiple calls return the same `String` reference (cached as a `private static final String PLATFORM_TEST_IDS_EXPORT = ...` field is acceptable; constructed-per-call is also acceptable since the cost is negligible).

## 3. Wire the method into the Handlebars template

- [x] 3.1 Open `judo-ui-playwright-e2e-template/src/main/resources/actor/playwright/helpers/visualElementIds/VisualElementIds.hbs`.
- [x] 3.2 The existing file content (verbatim) is:
  ```hbs
  {{# each (sortedPageContainers application) as |pageContainer| }}
  {{{getTsObjectExport pageContainer}}}

  {{/each}}
  ```
- [x] 3.3 Append one new line **after** the closing `{{/each}}` directive (preserving the existing trailing newline):
  ```hbs
  {{{getPlatformTestIdsExport}}}
  ```
  Triple braces `{{{ ... }}}` are required to suppress Handlebars HTML-escaping (matching how `getTsObjectExport` is called above). No arguments — the method takes none.
- [x] 3.4 The final file content SHALL be:
  ```hbs
  {{# each (sortedPageContainers application) as |pageContainer| }}
  {{{getTsObjectExport pageContainer}}}

  {{/each}}
  {{{getPlatformTestIdsExport}}}
  ```

## 4. Unit-test the generator method

- [x] 4.1 Open `judo-ui-playwright-e2e-template/src/test/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelperTest.java`.
- [x] 4.2 Add a new `@Nested` inner class `PlatformTestIdsExportTest` (mirroring the existing nested-class pattern in the file, e.g. `GetXMIIDTest`, `SortedPageContainersTest`, `GetTsObjectExportTest`).
- [x] 4.3 Inside the nested class, add these test methods (one per concern):
  - `exportStartsWithExpectedDeclaration` — asserts the returned string starts with `export const PlatformTestIds = {`.
  - `exportEndsWithExpectedClosingPunctuation` — asserts the returned string ends with `};` followed by an optional trailing newline.
  - `exportContainsAllSevenFamilyNamespaceKeys` — asserts substrings `confirmDialog:`, `bulkOpDialog:`, `operationFaultDialog:`, `applicationSelectorDialog:`, `applicationChrome:`, `splitButtonMenu:`, `inlineBinaryPreviewDialog:` all appear.
  - `exportContainsAllExpectedDomTestidStrings` — asserts each of the 22 DOM testid string literals appears as a substring (e.g. `"delete-action-action-confirm"`, `"use-crud-dialog-execute"`, `"profile"`, `"submenu"`, etc.). Use a `String[]` constant listing all 22 expected values, iterate with `for (String testid : EXPECTED) assertTrue(export.contains("\"" + testid + "\""), "missing: " + testid);` so test failures name the missing testid.
  - `exportIsIdempotent` — call the method twice, assert both return values are equal (`assertEquals`) and structurally identical.
- [x] 4.4 Run `./mvnw -pl judo-ui-playwright-e2e-template test`  — **26/26 tests pass** and confirm the new nested class's tests all pass. Confirm the previously-passing `VisualElementHelperTest` cases all still pass.

## 5. Integration verification (downstream itest)

- [x] 5.1 From this repo root, run `./mvnw clean install`.  — **BUILD SUCCESS across all 6 reactor modules** This builds the generator, runs the unit tests, then triggers the `judo-ui-playwright-e2e-template-itest` module which generates a fixture Playwright project for the `ActionGroupTest` model and runs `pnpm install` on it.
- [x] 5.2 Inspect the generated itest output at `judo-ui-playwright-e2e-template-itest/ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts` (path is `<model>/<actor>/target/playwright/helpers/visualElementIds/VisualElementIds.ts`).
- [x] 5.3 Confirm: (a) the file ends with the `export const PlatformTestIds = { ... };` block, (b) the block has all seven family namespaces, (c) the block has all 22 testid leaves, (d) the existing per-PageContainer exports above are unchanged from the pre-change baseline. To check (d), `git diff` the file against a pre-change checkout, OR generate once before applying changes 2 and 3 and stash a copy.
- [x] 5.4 Confirm `pnpm install` ran successfully on that fixture (the Maven build aggregates `pnpm install` exit codes; a non-zero exit will fail the build).
- [x] 5.5 If `pnpm install` fails with a TypeScript syntax error  — N/A, pnpm install succeeded originating from the new block, the implementing agent has produced malformed TypeScript. Repeat task 2 with closer attention to comma placement, quotes, and brace balance.

## 6. F4 bugfix: tab `-tab` suffix uses Tab XMI ID, not inner VisualElement XMI ID

- [x] 6.1 Pre-flight: re-read `design.md` §D7a (investigation findings). Confirm against the current React-template checkout that `containers/widget-fragments/tabcontroller.hbs` line 25 still emits `id: '{{ getXMIID tab }}'` and that `components/ModeledTabs.tsx.hbs` line 100 still interpolates `${c.id}-tab` into the DOM `data-testid`. If either has changed, halt and re-investigate — the F4 fix's premise has drifted.
- [x] 6.2 Open `judo-ui-playwright-e2e-template/src/main/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelper.java`. Locate the `VisualElementNode` inner class (lines ~40–91 in current HEAD).
- [x] 6.3 Add a new private field `private String tabXmiId;` alongside `private boolean tabElement;`. Add a public getter `getTabXmiId()` and setter `setTabXmiId(String)`. Default value is `null`; only tab nodes set it. Document the field with a one-line Javadoc: `/** The XMI ID of the outer Tab model element (set on TabController-derived branch nodes); used for the -tab DOM testid suffix. Null for non-tab nodes. */`.
- [x] 6.4 Locate `collectChildNodes(VisualElement element)` (currently lines ~111–158). In the `TabController` branch, after the existing `node.setTabElement(true);` loop, add `node.setTabXmiId(getXMIID(tab));` so each newly-built node carries the `Tab`'s XMI ID, not just the inner element's.
- [x] 6.5 Locate `renderChildNode(...)` (currently lines ~265–320). Find the line `sb.append(indent).append("  tab: \"").append(id).append("-tab\",\n");`. Change it to use `child.getTabXmiId()` instead of `id`:
  ```java
  sb.append(indent).append("  tab: \"").append(child.getTabXmiId()).append("-tab\",\n");
  ```
  Add a defensive comment above: `// F4 fix: the -tab suffix is interpolated from the outer Tab element's XMI ID (matching ModeledTabs.tsx.hbs's c.id), not from the inner VisualElement's XMI ID which the rest of the node-render path uses for the leaf's `_id`/`id` field.`
- [x] 6.6 Verify the change compiles: `./mvnw -pl judo-ui-playwright-e2e-template -DskipTests compile`.

## 7. Unit-test the F4 fix

- [x] 7.1 In `VisualElementHelperTest.java`, locate the existing `GetTsObjectExportTest` nested class (which already exercises `getTsObjectExport()` against mocked model trees).
- [x] 7.2 Add a new test method `tabBranchSuffixUsesTabXmiIdNotInnerElementXmiId` inside `GetTsObjectExportTest` (do not create a new nested class — the existing one is the natural home since this exercises the same `getTsObjectExport()` entry point).
- [x] 7.3 The test SHALL:
   - Build a mocked `PageContainer` with one `TabController` child.
   - The `TabController` SHALL have one `Tab` with `Tab.getElement()` returning a mocked inner `VisualElement` (`Group` is the typical real subtype but a plain `VisualElement` mock is sufficient for the test).
   - Mock the `Tab`'s XMI ID as e.g. `"God/(esm/_TabXmi)/MyTab"`.
   - Mock the inner `VisualElement`'s XMI ID as e.g. `"God/(esm/_InnerXmi)/MyInnerGroup"`.
   - Assert: the generated string contains `tab: "God/(esm/_TabXmi)/MyTab-tab"` and does NOT contain `"God/(esm/_InnerXmi)/MyInnerGroup-tab"`.
- [x] 7.4 The test mocking will require extending the existing helper `mockElement()`  — added `mockTab(VisualElement, String)` helper inside `GetTsObjectExportTest` to support `Tab` (with `getElement()` stub) and `TabController` (with `getTabs()` returning a `BasicEList<Tab>`). If a similar mock setup already exists in `GetTsObjectExportTest`, reuse it. Otherwise add a `mockTab(VisualElement element, String tabXmiId)` helper.
- [x] 7.5 Run `./mvnw -pl judo-ui-playwright-e2e-template test`.  — existing `tabElement` test updated (its expected suffix `tab-content-1-tab` was based on the buggy behavior; updated to use outer Tab XMI ID `outer-tab-1-tab`). All 26 tests pass. Confirm the new test passes AND existing tests still pass. In particular, watch for any pre-existing `getTsObjectExport`-based test whose expected output assumed the old (buggy) `-tab` suffix — if such a test exists, update its expected XMI ID to the Tab's, NOT the inner element's, and add a comment `// F4 fix: see expose-platform-constant-testids change`.

## 8. Add MODIFIED Requirements scenario to `expanded-element-extraction` spec

- [x] 8.1 Create the directory `openspec/changes/expose-platform-constant-testids/specs/expanded-element-extraction/` if it does not yet exist.
- [x] 8.2 Create `openspec/changes/expose-platform-constant-testids/specs/expanded-element-extraction/spec.md` with one `## MODIFIED Requirements` block reproducing the existing requirement "Tab elements emit tab wrapper IDs" verbatim from `openspec/specs/expanded-element-extraction/spec.md` (lines 44–49), then adding a NEW clarifying Scenario:
  ```md
  #### Scenario: `-tab` suffix is interpolated from the outer Tab element's XMI ID, NOT from the inner VisualElement's XMI ID

  - **GIVEN** a TabController whose first Tab has XMI ID `"X/.../OuterTab1"` and whose `Tab.getElement()` returns a Group with XMI ID `"X/.../InnerGroup1"`
  - **WHEN** the generator runs
  - **THEN** the generated branch node for this tab SHALL contain `tab: "X/.../OuterTab1-tab"`
  - **AND** SHALL NOT contain `"X/.../InnerGroup1-tab"`
  - **NOTE** — this matches the React template's `ModeledTabs.tsx.hbs` pattern where `data-testid={\`${c.id}-tab\`}` is interpolated from `c.id`, and `c.id` comes from `getXMIID tab` (the outer Tab) per `containers/widget-fragments/tabcontroller.hbs:25`.
  ```
- [x] 8.3 Do NOT touch `openspec/specs/expanded-element-extraction/spec.md` directly.  — honored; live spec untouched The MODIFIED block in the change folder is applied to the live spec only when the operator archives this change.

## 9. Capability spec finalization

- [x] 9.1 Confirm `openspec/changes/expose-platform-constant-testids/specs/platform-constant-testids/spec.md` exists and matches the implemented output exactly (in particular, every testid string in the spec's "PlatformTestIds export shape" code block matches a `data-testid="..."` in the React template AND matches a leaf in the generated `PlatformTestIds` block).
- [x] 9.2 Confirm `openspec/changes/expose-platform-constant-testids/specs/expanded-element-extraction/spec.md` exists with the MODIFIED block from §8.
- [x] 9.3 Do not archive the change here — archival is the operator's call after this change ships to the downstream consumer (`BlackBeltTechnology/judo-tatami-tests`) successfully. The implementing agent leaves the change folder in `openspec/changes/` (not under `archive/`) once tasks 1–8 are done.
- [x] 9.4 Update `openspec/changes/expose-platform-constant-testids/proposal.md` "Impact" section with the actual line counts that landed in the diff (replace the estimates "+60 lines" / "~30 lines per generated file" / "+10 lines for the F4 fix" with measured numbers).

## 10. Communication

- [ ] 10.1 In the implementation commit message, reference the downstream audit reports by absolute path: `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §7.2 and `/home/balazs/Asztal/prompts/reports/exempt-locator-audit.md` §B rows F2 + F4 + F8. These are the audit artifacts that justify the change and they live outside any repo, in operator-managed prompt staging.
- [ ] 10.2 After the change merges, post a short note to the operator listing (a) the new namespace path that spec authors should use in `judo-tatami-tests` (`PlatformTestIds.confirmDialog.deleteAction.confirm.id` etc.) and (b) the F4 fix so any `// F4`-annotated label fallbacks in tatami specs can be back-passed to `getByTestId(<view>.tabBar.<group>.tab)`. Include the artifact version that ships this change (the implementing agent likely will not know it yet — the operator handles release versioning).
- [ ] 10.3 File a separate one-line OpenSpec change in `judo-ui-react-template` to fix the discovered `GodView-dialog-close` literal in `actor/src/components/ApplicationSelector.tsx.hbs:46`. The implementing agent SHALL NOT file this themselves — just include a one-line operator-facing note ("discovered during F2/F8/F4 work; not addressed in this change; recommend separate fix") in the merge-time hand-off so the operator can dispatch.

## 11. Out-of-scope reminders (do NOT do in this change)

- [x] 11.1 Do NOT modify `judo-ui-react-template`. All 22 DOM testids surveyed already exist and are stable; this change is purely catalogue-side. The discovered `GodView-dialog-close` bug in `ApplicationSelector.tsx.hbs:46` is filed as a follow-up note in §10.3, not addressed here.
- [x] 11.2 Do NOT extend any OTHER capability spec in `openspec/specs/` beyond the MODIFIED block on `expanded-element-extraction` covered by §8. The new capability `platform-constant-testids` and the one MODIFIED requirement on `expanded-element-extraction` are the entire spec surface of this change.
- [x] 11.3 Do NOT emit `-action-confirm` / `-action-cancel` / `-dialog-title` derived suffixes on model-derived action button leaves (i.e. don't extend `generateTsChildren()` to do anything new on `Button` leaves that have a `.confirmation` set). That's a future change. See proposal.md "What this change does NOT do" item 5.
- [x] 11.4 Do NOT include a `label` property on `PlatformTestIds` leaves. See design.md §D2 for rationale.
- [x] 11.5 Do NOT split the export into a separate `PlatformTestIds.ts` file. See design.md §D1 for rationale.
- [x] 11.6 Do NOT address findings F1, F3, F5, F6, F9, F10, F11, F13, F14, F15 — those have separate proposed changes documented in `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md` §7.2 clusters. In particular, F13's `partial-rescind` status means it needs investigation before fix; this change deliberately does NOT speculate on F13's root cause.
- [x] 11.7 Do NOT expose `GodView-dialog-close` as a `PlatformTestIds` leaf. See design.md §D7b for rationale (the literal is itself a bug in the React template that must be fixed upstream first).
