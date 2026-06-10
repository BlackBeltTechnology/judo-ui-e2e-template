## 1. Create template file with type definitions

- [x] 1.1 Create `judo-ui-playwright-e2e-template/src/main/resources/actor/playwright/helpers/testIdHelpers.ts.hbs` with Playwright imports and the `VeidLeaf`, `VeidBranch`, `VeidBinaryLeaf`, `VeidFilterLeaf`, and `VeidNode` type exports
- [x] 1.2 Implement the core `locateByTestId(s, node)` function that discriminates leaf (`id`) vs branch (`_id`) nodes

## 2. Primitive field helpers

- [x] 2.1 Add `fillFieldByTestId(s, node, value)` — locate by testId, click, fill, assert value
- [x] 2.2 Add `clearFieldByTestId(s, node)` — locate by testId, select text, clear
- [x] 2.3 Add `assertFieldValueByTestId(s, node, value)` — assert `.toHaveValue()`

## 3. Checkbox helpers

- [x] 3.1 Add `setCheckboxByTestId(s, node, checked)` — check/uncheck and assert state
- [x] 3.2 Add `assertCheckboxByTestId(s, node, checked)` — assert checked/unchecked

## 4. Enum combobox helpers

- [x] 4.1 Add `selectEnumByTestId(page, s, node, option)` — open dropdown via testId, select option
- [x] 4.2 Add `assertEnumByTestId(s, node, option)` — assert current value

## 5. Button/action and tab helpers

- [x] 5.1 Add `clickByTestId(page, node)` — simple click by testId
- [x] 5.2 Add `clickByTestIdWithWait(page, apiHelper, node, regex)` — click with API response wait
- [x] 5.3 Add `switchTabByTestId(page, node)` — click tab using `node.tab` testId

## 6. Container scoping and assertion helpers

- [x] 6.1 Add `getContainerByTestId(s, node)` — return scoped Locator for a branch node
- [x] 6.2 Add `assertVisibleByTestId(s, node)` and `assertHiddenByTestId(s, node)`
- [x] 6.3 Add `assertEnabledByTestId(s, node)` and `assertDisabledByTestId(s, node)`

## 7. Filter dialog helpers

- [x] 7.1 Add `applyFilterByTestId(page, apiHelper, node)` — click apply via `node.actionApply` with API wait
- [x] 7.2 Add `clearFilterByTestId(page, node)` — click clear-all via `node.actionClearAll`
- [x] 7.3 Add `closeFilterByTestId(page, node)` — click close via `node.close`

## 8. Template registration and build verification

- [x] 8.1 Add template entry in `judo-ui-playwright-e2e-template/src/main/resources/playwright-e2e.yaml` for `testIdHelpers.ts`
- [x] 8.2 Run `mvn clean install` on the itest module and verify `target/playwright/helpers/testIdHelpers.ts` is generated
- [x] 8.3 Verify `pnpm install` passes (valid TypeScript) and no existing files are changed
