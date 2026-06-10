## Why

`VisualElementHelper.java` is the most complex Java class in the generator module — it traverses UI model trees, generates TypeScript object exports, handles duplicate name resolution, categorizes children, and emits suffixed IDs for special element types. It currently has zero unit tests. Any future change (new element types, naming changes, output format adjustments) risks introducing regressions that would only be caught by the full Maven integration build. Adding focused unit tests makes the class safe to refactor and extend.

## What Changes

- Add JUnit 5 and Mockito test dependencies to `judo-ui-playwright-e2e-template/pom.xml`
- Create unit tests for the public and key private-via-public methods of `VisualElementHelper`:
  - `visualElementName()` — camelCase naming with short vs expanded name modes
  - `containerName()` — PascalCase conversion from `::` separated names
  - `getTsObjectExport()` — full TypeScript output generation covering leaf/branch nodes, category partitioning (actions, columns, filters, toolbarActions, rowActions), duplicate name resolution, and suffix generation for BinaryTypeInput, Filter, and Tab elements
  - `sortedPageContainers()` — ordering by FQ name
  - `getXMIID()` — null safety

## Capabilities

### New Capabilities

- `visual-element-helper-tests`: Unit test suite for `VisualElementHelper.java` covering naming, tree traversal, TypeScript output generation, and edge cases

### Modified Capabilities

_(none — tests are additive, no behavioral changes to existing code)_

## Impact

- **Modified file**: `judo-ui-playwright-e2e-template/pom.xml` — add JUnit 5 + Mockito test-scoped dependencies
- **New file**: `judo-ui-playwright-e2e-template/src/test/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelperTest.java`
- **Zero changes** to `VisualElementHelper.java` itself or any templates
- **Build**: `mvn test` in the generator module will run the new tests
