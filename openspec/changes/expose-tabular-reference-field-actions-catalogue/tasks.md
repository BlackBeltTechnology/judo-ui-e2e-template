## Definition of Done

- `./mvnw clean install` from the repo root exits green with all six reactor modules SUCCESS.
- `VisualElementHelperTest#relationFieldTableFieldActionsBlock` and `VisualElementHelperTest#regularTableNoFieldActionsBlock` both pass; before the implementation they MUST fail (TDD red).
- One regenerated `VisualElementIds.ts` in `judo-ui-playwright-e2e-template-itest/ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts` contains a `fieldActions: { inlineCreate: {...}, openSelector: {...}, clearAll: {...} }` sub-object on at least one relation-field `Table` branch node — AND does NOT contain a `fieldActions: {` substring on any top-level table-page `Table` branch node.
- The generated TypeScript is valid — the itest's `pnpm install` step (run as part of `clean install`) does not fail with TS parse errors.
- No existing `VisualElementHelperTest` test regresses.
- Companion change `judo-ui-react-template/openspec/changes/testid-tabular-reference-field-actions/` is merged (or co-merged) so the catalogue leaves resolve to actual DOM testids at runtime.
- Commit message: `JNG-6391 expose <RelationFieldTable>.fieldActions {inlineCreate, openSelector, clearAll} catalogue leaves (F6)`.

## 1. Model inspection (BLOCKING — do before any code)

- [ ] 1.1 In `judo-meta-ui` sources, identify the concrete EMF type that marks a `Table` as a relation-field (likely `RelationFeatureTable` or similar). Open the `.ecore` / generated interface and confirm the type name and `eContainer()` placement.
- [ ] 1.2 Confirm the type is reachable from `VisualElementHelper.java`'s existing import scope; otherwise add the import.
- [ ] 1.3 If no clean discriminator type exists, fall back to the unconditional-emission policy documented in `design.md` D2 and `proposal.md` — update both files to drop the "regular table-page Table does NOT emit" scenario into an OPTIONAL clause before continuing.

## 2. TDD red — failing tests

- [ ] 2.1 In `judo-ui-playwright-e2e-template/src/test/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelperTest.java`, inside the existing `@Nested class GetTsObjectExportTest`, add `@Test void relationFieldTableFieldActionsBlock()` that:
  - Constructs a `Table` mock named `"users"` with XMI ID `"fld-1"`, empty columns/filters, no table or row action button groups.
  - Configures the Mockito `eContainer()` chain so the Table's ancestor implements the relation-field carrier type identified in step 1.1.
  - Wraps it in a `PageContainer` via the existing `mockPageContainer(...)` helper.
  - Calls `VisualElementHelper.getTsObjectExport(pc)`.
  - Asserts the result contains:
    - `fieldActions: {` (block opener)
    - `inlineCreate: { id: "fld-1-inline-create"` and `label: "Create"`
    - `openSelector: { id: "fld-1-open-selector"` and `label: "Add"`
    - `clearAll:     { id: "fld-1-clear-all"` and `label: "Clear"`
- [ ] 2.2 Add `@Test void regularTableNoFieldActionsBlock()` asserting:
  - A `Table` mock with XMI ID `"tbl-page-1"` whose `eContainer()` chain terminates at a `PageContainer` (no relation-field ancestor) produces output that does NOT contain `fieldActions: {`.
- [ ] 2.3 Run `./mvnw test -pl judo-ui-playwright-e2e-template`. Confirm both new tests FAIL (red). Capture the failure mode (missing-block / unexpected-block assertion errors).

## 3. Implementation

- [ ] 3.1 In `VisualElementHelper.java`, add the new private static helper `isRelationField(EObject element)` that walks `element.eContainer()` and returns `true` if any ancestor implements the relation-field carrier type identified in step 1.1.
- [ ] 3.2 In `generateTsChildren(VisualElementNode node, String indent)`, immediately AFTER the existing F11 `editActions` block (if present) and BEFORE the method's `return sb.toString();`, add the synthetic relation-field block:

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

- [ ] 3.3 Verify no other call sites need adjustment (the existing trailing-comma strip in `renderChildNode` handles the new last entry naturally — identical to F11).

## 4. TDD green

- [ ] 4.1 Re-run `./mvnw test -pl judo-ui-playwright-e2e-template`. Confirm both new tests PASS.
- [ ] 4.2 Run the full unit test class to confirm no regression: all previously-passing tests (including the F11 `tableEditActionsBlock` / `editActionsOnlyOnTableElements`) still pass.

## 5. Spec lockdown

- [ ] 5.1 Confirm `openspec/changes/expose-tabular-reference-field-actions-catalogue/specs/expanded-element-extraction/spec.md` lists ONE MODIFIED Requirement ("Relation-field Tables emit inline action testid anchors") with the three scenarios:
  - Relation-field Table emits `fieldActions: { inlineCreate, openSelector, clearAll }` block
  - Regular table-page Table does NOT emit `fieldActions` block
  - `fieldActions` coexists with `editActions` (F11) / `columns` / `filters` / `toolbarActions` / `rowActions` on a fully-populated relation-field Table
- [ ] 5.2 Confirm the NOTE block cross-references the React-template render site and the companion change path.

## 6. Integration build

- [ ] 6.1 Run `./mvnw clean install` from the repo root. Confirm:
  - All six reactor modules report SUCCESS.
  - `judo-ui-playwright-e2e-template-itest` does not fail during the `pnpm install` step.
- [ ] 6.2 Open `judo-ui-playwright-e2e-template-itest/ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts`. Grep for `fieldActions: {`. Confirm:
  - The block appears at least once (on a relation-field Table).
  - Spot-check one occurrence: the `inlineCreate.id` / `openSelector.id` / `clearAll.id` must end with `-inline-create` / `-open-selector` / `-clear-all` and the prefix must equal the enclosing `Table`'s `_id`.
  - Spot-check one top-level table-page Table in the same file: it MUST NOT contain a `fieldActions: {` substring.

## 7. Commit

- [ ] 7.1 `git add` only:
  - `judo-ui-playwright-e2e-template/src/main/java/.../VisualElementHelper.java`
  - `judo-ui-playwright-e2e-template/src/test/java/.../VisualElementHelperTest.java`
  - `openspec/changes/expose-tabular-reference-field-actions-catalogue/**`
- [ ] 7.2 Commit on the current `feature/JNG-6391_Test_Data-TestId` branch with the Definition-of-Done message:
  `JNG-6391 expose <RelationFieldTable>.fieldActions {inlineCreate, openSelector, clearAll} catalogue leaves (F6)`
- [ ] 7.3 Do NOT modify `pom.xml`, the workflow playbook, or downstream `judo-tatami-tests` in this commit. Those are separate follow-ups. Companion DOM-side change lives in `judo-ui-react-template/openspec/changes/testid-tabular-reference-field-actions/` and is committed/merged separately.
