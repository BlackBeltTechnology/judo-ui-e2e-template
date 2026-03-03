# Concerns

## Technical Debt

### No Unit Tests for Java Helpers
- `PlaywrightGeneralHelper` and `VisualElementHelper` have zero unit tests
- `VisualElementHelper` contains complex recursive tree traversal logic that would benefit from unit test coverage
- `getTsObjectExport()` generates TypeScript code strings — no verification of output correctness
- Risk: regressions in name resolution, tree filtering, or ID extraction go undetected until itest or runtime

### Typos in Function Names
- `attachOnSingelRelationElement` — "Singel" should be "Single" (`utils.ts.hbs:251`)
- `submitCollectioRelationElementCreate` — "Collectio" should be "Collection" (`utils.ts.hbs:325`)
- `selecAllRowsOnTable` — "selec" should be "select" (`utils.ts.hbs:335`)
- `checkCheckboxPrimitiveCheckBoxHasValue` — redundant "Checkbox" prefix (`utils.ts.hbs:204`)
- These are part of the public API of generated code and would be breaking changes to fix

### Hardcoded UI Strings
- Generated utilities contain hardcoded Material Design Icon strings: `'󰈲 Filter'`, `'󰆓 Update'`, `'󱪝 Create'`, `'󰅀'`, `'󰌷'`, `'󰌸 Unset element'`, `'󰗨 Delete element'`, etc.
- These are tightly coupled to the JUDO React UI's button labels and icon implementation
- Any UI label change in the React template requires matching changes here

### Excessive `waitForTimeout(200)` Usage
- Many utility functions use `page.waitForTimeout(200)` for UI stabilization
- This is a Playwright anti-pattern — should use proper waitFor conditions or auto-waiting
- Contributes to slow, flaky tests

### Missing License Header
- `PlaywrightGeneralHelper.java` is missing the EPL-2.0 license header that `VisualElementHelper.java` has

## Fragile Areas

### VisualElement Tree Traversal
- `VisualElementHelper.buildFilteredVisualElementTree()` handles `Container`, `TabController`, `ButtonGroup`, `Table` with specific child access patterns
- If the UI metamodel adds new composite element types, this code silently skips their children
- The `Flex` exclusion filter (`!(v instanceof Flex)`) is hardcoded in `getTsObjectExport()`

### Name Collision Resolution
- `duplicatedNames()` detects duplicate short names and falls back to expanded names
- Only handles one level of deduplication — if expanded names also collide, duplicates remain
- Uses `Set.add()` trick which is correct but non-obvious

### Generated API URL Patterns
- `ApiHelper.ts.hbs` builds regex from `APP_URL + "/api/" + actorFqName`
- The regex `".*"+ url + ".*"` could match unintended URLs if the actor name is a substring of another
- No URL encoding or escaping of special regex characters in actor names

## Performance Considerations
- Template generation is I/O-bound (reading model, writing files) — not a concern
- itest adds Node.js/pnpm download + install time to builds
- The `pnpm-lock.yaml` is committed as a static file in templates — won't reflect actual dependency resolution

## Security
- No secrets or credentials in the codebase
- Generated `.env` only contains `APP_URL` (localhost default)
- CI secrets are properly externalized to GitHub Actions secrets

## Missing Features / Gaps
- No `date` or `time` filter type support in `addFilter()` (`utils.ts.hbs`)
- Boolean filter type has empty implementation bodies (`utils.ts.hbs:56-57`, `utils.ts.hbs:77-78`)
- `proccessRelationElement` doesn't handle `'enum'` type (only `string`, `numeric`, `date`, `boolean`, `single`)
- `tests/` directory generates empty with only `.gitkeep` — no example tests
- No multi-browser testing (Firefox/WebKit templates commented out)
