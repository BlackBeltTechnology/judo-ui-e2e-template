## Definition of Done

- `./mvnw clean install` from the repo root exits green with all six reactor modules SUCCESS.
- `VisualElementHelperTest#tableEditActionsBlock` passes; before the implementation it MUST fail (TDD red).
- One regenerated `VisualElementIds.ts` in `judo-ui-playwright-e2e-template-itest/ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts` contains an `editActions: { edit: {...}, save: {...}, cancel: {...} }` sub-object on at least one `Table` branch node.
- The generated TypeScript is valid — the itest's `pnpm install` step (run as part of `clean install`) does not fail with TS parse errors.
- No existing `VisualElementHelperTest` test regresses.
- Commit message: `JNG-6391 expose <Table>.editActions {edit,save,cancel} catalogue leaves (F11 reclassified Class I)`.

## 1. TDD red — failing test

- [x] 1.1 In `judo-ui-playwright-e2e-template/src/test/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelperTest.java`, inside the existing `@Nested class GetTsObjectExportTest`, add a new `@Test void tableEditActionsBlock()` that:
  - constructs a `Table` mock named `"users"` with XMI ID `"tbl-1"`, empty columns/filters, no table or row action button groups
  - wraps it in a `PageContainer` via `mockPageContainer(...)`
  - calls `VisualElementHelper.getTsObjectExport(pc)`
  - asserts the result contains:
    - `editActions: {` (block opener)
    - `edit: { id: "tbl-1-row-edit"` and `label: "Edit"`
    - `save: { id: "tbl-1-row-save"` and `label: "Save"`
    - `cancel: { id: "tbl-1-row-cancel"` and `label: "Undo / Cancel"`
- [x] 1.2 Add a second `@Test void editActionsOnlyOnTableElements()` asserting:
  - a `PageContainer` whose only child is a non-Table branch node (`Container` with one child Button) produces output that does NOT contain `editActions: {`
- [x] 1.3 Run `./mvnw test -pl judo-ui-playwright-e2e-template`. Confirm both new tests FAIL (red). Capture the failure mode (missing-block assertion errors).

## 2. Implementation

- [x] 2.1 In `VisualElementHelper.java`, locate `generateTsChildren(VisualElementNode node, String indent)`.
- [x] 2.2 After the categorised loop (the `for (Map.Entry<String, List<VisualElementNode>> entry : categorized.entrySet())` block), but BEFORE the method's `return sb.toString();`, add a Table-specific synthetic block:

  ```java
  // F11: emit synthetic inline-edit row-action testids on every Table branch node.
  // Source-of-truth mapping documented in
  // `openspec/changes/expose-table-row-edit-actions/design.md` and locked by
  // `VisualElementHelperTest#tableEditActionsBlock`.
  // React-template render sites: components/table/LazyTable.tsx.hbs:263,276,288
  // and EagerTable.tsx.hbs:220,233,245, surfaced as `<Button data-testid={a.id}>`
  // in components/table/table-row-actions.tsx.hbs:79.
  if (node.getElement() instanceof Table) {
      String tableId = getXMIID(node.getElement());
      sb.append(indent).append("editActions: {\n");
      sb.append(indent).append("  edit:   { id: \"").append(tableId).append("-row-edit\",   label: \"Edit\" },\n");
      sb.append(indent).append("  save:   { id: \"").append(tableId).append("-row-save\",   label: \"Save\" },\n");
      sb.append(indent).append("  cancel: { id: \"").append(tableId).append("-row-cancel\", label: \"Undo / Cancel\" }\n");
      sb.append(indent).append("},\n");
  }
  ```

- [x] 2.3 Verify no other call sites need adjustment (the existing trailing-comma strip in `renderChildNode` handles the new last entry naturally).

## 3. TDD green

- [x] 3.1 Re-run `./mvnw test -pl judo-ui-playwright-e2e-template`. Confirm both new tests PASS.
- [x] 3.2 Run the full unit test class to confirm no regression: all previously-passing tests still pass.

## 4. Spec lockdown

- [x] 4.1 Author `openspec/changes/expose-table-row-edit-actions/specs/expanded-element-extraction/spec.md` with one MODIFIED requirement ("Tables emit inline-edit row-action testids") containing two scenarios:
  - `Table branch node with no other children emits editActions block`
  - `editActions appears alongside columns / filters / toolbarActions / rowActions on a fully-populated Table`
- [x] 4.2 Spec scenarios use the catalogue's standard `WHEN ... THEN ...` form. Reference React-template source line numbers in a `NOTE` block (mirrors `expose-platform-constant-testids/specs/expanded-element-extraction/spec.md` style).

## 5. Integration build

- [x] 5.1 Run `./mvnw clean install` from the repo root. Confirm:
  - All six reactor modules report SUCCESS.
  - `judo-ui-playwright-e2e-template-itest` does not fail during the `pnpm install` step.
- [x] 5.2 Open `judo-ui-playwright-e2e-template-itest/ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts`. Grep for `editActions: {`. Confirm the block appears at least once. Spot-check one occurrence: the `edit.id` / `save.id` / `cancel.id` must end with `-row-edit` / `-row-save` / `-row-cancel` and the prefix must equal the enclosing `Table`'s `_id`.

## 6. Commit

- [x] 6.1 `git add` only:
  - `judo-ui-playwright-e2e-template/src/main/java/.../VisualElementHelper.java`
  - `judo-ui-playwright-e2e-template/src/test/java/.../VisualElementHelperTest.java`
  - `openspec/changes/expose-table-row-edit-actions/**`
- [x] 6.2 Commit on the current `feature/JNG-6391_Test_Data-TestId` branch with the Definition-of-Done message above.
- [x] 6.3 Do NOT modify `pom.xml`, the workflow playbook, or downstream `judo-tatami-tests` in this commit. Those are separate follow-ups.
