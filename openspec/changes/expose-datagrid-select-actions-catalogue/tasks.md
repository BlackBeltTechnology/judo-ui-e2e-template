## Definition of Done

- `./mvnw clean install` from the repo root exits green with all six reactor modules SUCCESS.
- `VisualElementHelperTest#tableSelectActionsBlock` passes; before the implementation it MUST fail (TDD red).
- One regenerated `VisualElementIds.ts` in `judo-ui-playwright-e2e-template-itest/ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts` contains a `selectActions: { selectRow: { idPrefix: ... }, selectAll: { id: ... } }` sub-object on at least one `Table` branch node.
- The generated TypeScript is valid — the itest's `pnpm install` step (run as part of `clean install`) does not fail with TS parse errors.
- No existing `VisualElementHelperTest` test regresses (in particular, `tableEditActionsBlock` and `editActionsOnlyOnTableElements` from the F11 precedent continue to pass).
- Commit message: `JNG-6391 expose <Table>.selectActions {selectRow, selectAll} catalogue leaves (F3)`.

## 1. TDD red — failing test

- [ ] 1.1 In `judo-ui-playwright-e2e-template/src/test/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelperTest.java`, inside the existing `@Nested class GetTsObjectExportTest`, add a new `@Test void tableSelectActionsBlock()` that:
  - constructs a `Table` mock named `"users"` with XMI ID `"tbl-1"`, empty columns/filters, no table or row action button groups
  - wraps it in a `PageContainer` via `mockPageContainer(...)`
  - calls `VisualElementHelper.getTsObjectExport(pc)`
  - asserts the result contains:
    - `selectActions: {` (block opener)
    - `selectRow: { idPrefix: "tbl-1-select-row-"` and `label: "Select row"`
    - `selectAll: { id:` ... `"tbl-1-select-all"` and `label: "Select all rows"`
- [ ] 1.2 Add a second `@Test void selectActionsOnlyOnTableElements()` asserting:
  - a `PageContainer` whose only child is a non-Table branch node (`Container` with one child Button) produces output that does NOT contain `selectActions: {`
- [ ] 1.3 Run `./mvnw test -pl judo-ui-playwright-e2e-template`. Confirm both new tests FAIL (red). Capture the failure mode (missing-block assertion errors).

## 2. Implementation

- [ ] 2.1 In `VisualElementHelper.java`, locate `generateTsChildren(VisualElementNode node, String indent)` and the existing F11 `editActions` synthetic block at lines ~244-272 (the `if (node.getElement() instanceof Table)` region that emits `editActions: { ... }`).
- [ ] 2.2 Immediately AFTER the `editActions` block (still inside `generateTsChildren`, before `return sb.toString();`), add the analogous Table-specific synthetic block for `selectActions`:

  ```java
  // F3: emit synthetic DataGrid row-select / header-select testid anchors on every Table.
  // Source-of-truth mapping documented in
  // `openspec/changes/expose-datagrid-select-actions-catalogue/design.md` and locked by
  // `VisualElementHelperTest#tableSelectActionsBlock`.
  // React-template render sites: components/table/LazyTable.tsx.hbs:~675-680
  // and EagerTable.tsx.hbs:~520-525, added by the companion change
  // `judo-ui-react-template/openspec/changes/testid-datagrid-row-select-checkboxes/`.
  if (node.getElement() instanceof Table) {
      String tableId = getXMIID(node.getElement());
      sb.append(indent).append("selectActions: {\n");
      sb.append(indent).append("  selectRow: { idPrefix: \"").append(tableId).append("-select-row-\", label: \"Select row\" },\n");
      sb.append(indent).append("  selectAll: { id:       \"").append(tableId).append("-select-all\",     label: \"Select all rows\" }\n");
      sb.append(indent).append("},\n");
  }
  ```

  Note: the `selectRow` field is named `idPrefix` (not `id`) — see design.md Decision D1.

- [ ] 2.3 Verify no other call sites need adjustment (the existing trailing-comma strip in `renderChildNode` continues to handle the now-final `selectActions` entry naturally).

## 3. TDD green

- [ ] 3.1 Re-run `./mvnw test -pl judo-ui-playwright-e2e-template`. Confirm both new tests PASS.
- [ ] 3.2 Run the full unit test class to confirm no regression — in particular the F11 precedent tests `tableEditActionsBlock` and `editActionsOnlyOnTableElements` still pass.

## 4. Spec lockdown

- [ ] 4.1 Author `openspec/changes/expose-datagrid-select-actions-catalogue/specs/expanded-element-extraction/spec.md` with one MODIFIED requirement ("Tables emit DataGrid row-select / header-select testid anchors") containing three scenarios:
  - `Table branch node with no other children emits selectActions block`
  - `selectActions appears alongside columns / filters / toolbarActions / rowActions / editActions on a fully-populated Table`
  - `selectActions NOT emitted on non-Table branch nodes`
- [ ] 4.2 Spec scenarios use the catalogue's standard `WHEN ... THEN ...` form. Reference React-template source line numbers in a `NOTE` block (mirrors `expose-table-row-edit-actions/specs/expanded-element-extraction/spec.md` style).

## 5. Integration build

- [ ] 5.1 Run `./mvnw clean install` from the repo root. Confirm:
  - All six reactor modules report SUCCESS.
  - `judo-ui-playwright-e2e-template-itest` does not fail during the `pnpm install` step.
- [ ] 5.2 Open `judo-ui-playwright-e2e-template-itest/ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts`. Grep for `selectActions: {`. Confirm the block appears at least once. Spot-check one occurrence: the `selectRow.idPrefix` must end with `-select-row-` (trailing dash) and `selectAll.id` must end with `-select-all`; the prefix in both must equal the enclosing `Table`'s `_id`.

## 6. Commit

- [ ] 6.1 `git add` only:
  - `judo-ui-playwright-e2e-template/src/main/java/.../VisualElementHelper.java`
  - `judo-ui-playwright-e2e-template/src/test/java/.../VisualElementHelperTest.java`
  - `openspec/changes/expose-datagrid-select-actions-catalogue/**`
- [ ] 6.2 Commit on the current `feature/JNG-6391_Test_Data-TestId` branch with the Definition-of-Done message: `JNG-6391 expose <Table>.selectActions {selectRow, selectAll} catalogue leaves (F3)`.
- [ ] 6.3 Do NOT modify `pom.xml`, the workflow playbook, the React template, or downstream `judo-tatami-tests` in this commit. Those are separate follow-ups; the React-template-side patch lives in `judo-ui-react-template/openspec/changes/testid-datagrid-row-select-checkboxes/`.
