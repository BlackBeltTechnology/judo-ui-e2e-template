## Context

`VisualElementHelper.java` is a static utility class annotated with `@TemplateHelper`. It is the most complex Java class in the `judo-ui-playwright-e2e-template` module — it traverses `PageContainer` → `VisualElement` EMF model trees and produces TypeScript `export const` statements for `VisualElementIds.ts`. The module currently has zero test dependencies and zero unit tests. All validation happens indirectly via integration tests that run the full Maven generation pipeline.

The UI model types (`PageContainer`, `Container`, `Table`, `TabController`, `ButtonGroup`, `Button`, `Filter`, `BinaryTypeInput`, `Tab`, `Application`) are EMF-generated interfaces from `hu.blackbelt.judo.meta.ui.model`. They cannot be instantiated directly — they require either an EMF resource set or mocking.

## Goals / Non-Goals

**Goals:**
- Add JUnit 5 and Mockito test-scoped dependencies to the module POM
- Test all public methods: `visualElementName()`, `containerName()`, `getTsObjectExport()`, `sortedPageContainers()`, `getXMIID()`
- Test key private logic indirectly through `getTsObjectExport()`: duplicate name resolution, category partitioning, suffix generation for `BinaryTypeInput`/`Filter`/`Tab`, leaf vs branch formatting
- Achieve confidence that the TypeScript output format is stable and correct

**Non-Goals:**
- No changes to `VisualElementHelper.java` itself (tests only)
- No integration tests or template rendering tests
- No testing of `PlaywrightGeneralHelper` (separate concern)
- No 100% branch coverage goal — focus on the logic that matters

## Decisions

### D1: Use Mockito to mock EMF interfaces

**Decision:** Mock `PageContainer`, `Container`, `Table`, `TabController`, `ButtonGroup`, `Button`, `Filter`, `BinaryTypeInput`, `Tab`, `Application`, and `XMIResource` using Mockito.

**Alternatives considered:**
- *Load real `.model` files via EMF ResourceSet*: Would require test model files and EMF runtime setup, making tests slow and brittle. The helper logic is purely transformational — it reads names, labels, and structure, then produces strings. Mocking is simpler and faster.
- *Use EMF DynamicEObject*: Possible but more complex than Mockito, and the EMF interfaces have many methods we don't need.

**Rationale:** Every method in `VisualElementHelper` reads a small number of properties from EMF interfaces (`getName()`, `getLabel()`, `getChildren()`, `eResource()`, etc.). Mockito stubs these cleanly. The `getXMIID()` method needs a mocked `XMIResource` returned from `eResource()`.

### D2: Single test class, grouped by method

**Decision:** One test class `VisualElementHelperTest.java` with `@Nested` inner classes grouping tests by method under test.

**Alternatives considered:**
- *One test class per method*: Overkill for a single utility class with 5 public methods.
- *Flat test class without nesting*: Works but harder to navigate.

**Rationale:** `@Nested` groups keep the test file organized while keeping everything in one place. Groups: `VisualElementNameTest`, `ContainerNameTest`, `GetTsObjectExportTest`, `SortedPageContainersTest`, `GetXMIIDTest`.

### D3: Helper method to create mock VisualElements with XMI IDs

**Decision:** Create a private helper method in the test class that creates a mock `VisualElement` (or subtype) with `getName()`, `getLabel()`, `eResource()`, and `XMIResource.getID()` stubbed in one call.

**Rationale:** Every test case needs mock elements with names, labels, and XMI IDs. A builder-style helper avoids repetitive Mockito setup across dozens of test methods. Example: `mockElement(Container.class, "entity::fieldName", "Field Name", "xmi-123")`.

### D4: Assert TypeScript output via string comparison

**Decision:** Assert `getTsObjectExport()` output by comparing against expected multi-line strings, using `String.strip()` or `String.trim()` to normalize whitespace.

**Alternatives considered:**
- *Parse the TypeScript output*: Overcomplicated for a code generator test.
- *Line-by-line assertions*: Fragile and verbose.

**Rationale:** The output is deterministic text. Exact string comparison catches formatting regressions (indentation, trailing commas, property order). Multi-line text blocks (Java `"""` syntax) make expected values readable.

## Risks / Trade-offs

- **[Mockito version compatibility]** → The module uses OSGi bundle packaging; test-scoped dependencies don't affect the bundle. JUnit 5.11.x and Mockito 5.x are well-tested together. Use `mockito-core` not `mockito-inline` since we only mock interfaces.
- **[EMF interface evolution]** → If UI model interfaces add new abstract methods, Mockito mocks may need updating. This is low-risk since EMF interfaces are stable and Mockito handles unknown methods gracefully (returns defaults).
- **[Tight coupling to output format]** → String-based assertions break if whitespace or formatting changes. This is acceptable — the tests exist precisely to detect such changes, since downstream TypeScript consumers depend on the exact format.
