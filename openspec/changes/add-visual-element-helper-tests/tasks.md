## 1. Dependencies

- [x] 1.1 Add JUnit 5 (`junit-jupiter`) test-scoped dependency to `judo-ui-playwright-e2e-template/pom.xml`
- [x] 1.2 Add Mockito (`mockito-core`) test-scoped dependency to `judo-ui-playwright-e2e-template/pom.xml`

## 2. Test Infrastructure

- [x] 2.1 Create test class `VisualElementHelperTest.java` with package, imports, and mock helper method `mockElement(Class, name, label, xmiId)` that stubs `getName()`, `getLabel()`, `eResource()`, and `XMIResource.getID()`

## 3. Naming Tests

- [x] 3.1 Add `@Nested` class `VisualElementNameTest` with tests for short name: simple name, namespace separator, multiple separators
- [x] 3.2 Add tests for expanded name: two segments, single segment
- [x] 3.3 Add `@Nested` class `ContainerNameTest` with tests for PascalCase conversion: two-segment and single-segment names

## 4. XMI ID Tests

- [x] 4.1 Add `@Nested` class `GetXMIIDTest` with tests for null element, null resource, and valid XMI resource

## 5. TypeScript Output Tests

- [x] 5.1 Add `@Nested` class `GetTsObjectExportTest` with test for root export format (`export const PascalName = { _id, _label, ... };`)
- [x] 5.2 Add test for simple leaf node output (`id` and `label` properties)
- [x] 5.3 Add test for branch node output (`_id`, `_label`, and nested children)
- [x] 5.4 Add test for `BinaryTypeInput` suffix generation (`download`, `upload`, `view`, `remove`)
- [x] 5.5 Add test for `Filter` suffix generation (`dialogTitle`, `actionCancel`, `actionClearAll`, `actionApply`, `close`)
- [x] 5.6 Add test for `Tab` element (`tab` property with `-tab` suffix)
- [x] 5.7 Add test for duplicate name resolution (expanded names when siblings collide)
- [x] 5.8 Add test for category partitioning: `Table` with `columns` and `filters` sub-objects
- [x] 5.9 Add test for category partitioning: `Container` with `actions` sub-object

## 6. Sorted Page Containers Test

- [x] 6.1 Add `@Nested` class `SortedPageContainersTest` with test for ordering by FQ name

## 7. Build Verification

- [x] 7.1 Run `mvn test -pl judo-ui-playwright-e2e-template` and verify all tests pass
