## Why

The generated `VisualElementIds.ts` maps every UI model element to its stable XMI ID — the same value emitted as `data-testid` in generated React apps. However, no generated helper function uses `page.getByTestId()`. Test authors must manually write `page.getByTestId(SomePage.someField.id)` for each interaction, which is verbose and lacks the convenience of the existing `utils.ts` helpers. With the recent addition of `data-testid` attributes to all interactive widgets in `judo-ui-react-template`, there is now complete coverage — making testId-based helpers practical and valuable.

## What Changes

- Add a new generated helper file `helpers/testIdHelpers.ts` with TypeScript interfaces matching the `VisualElementIds` object shapes (leaf, branch, binary, filter, tab nodes)
- Add utility functions that accept `VisualElementIds` entries and use `page.getByTestId()` to locate and interact with elements: field fill/clear/assert, checkbox, enum combobox, button click (with optional API wait), tab switching, container scoping, visibility/state assertions, and filter dialog actions
- Register the new template in `playwright-e2e.yaml` so it is generated alongside existing helpers
- No changes to existing files (`utils.ts.hbs`, `TableHelper.ts.hbs`, `ApiHelper.ts.hbs`, `VisualElementHelper.java`)

## Capabilities

### New Capabilities

- `testid-helper-functions`: Typed Playwright helper functions that consume `VisualElementIds` entries via `page.getByTestId()`, complementing the existing role/label-based helpers in `utils.ts`

### Modified Capabilities

- `playwright-template-generator`: The template registry (`playwright-e2e.yaml`) gains one new entry for the `testIdHelpers.ts` template

## Impact

- **New file**: `judo-ui-playwright-e2e-template/src/main/resources/actor/playwright/helpers/testIdHelpers.ts.hbs` (static Handlebars template, no model expressions)
- **Modified file**: `playwright-e2e.yaml` — one new template entry
- **Integration test**: Existing `ActionGroupTest` itest validates the generated project via `pnpm install`; no new itest modules needed
- **Downstream**: Consumer Playwright projects gain new importable helpers; existing tests are unaffected
