## MODIFIED Requirements

### Requirement: Generated Helpers

The generated helpers SHALL provide the following capabilities:

- `ApiHelper.triggerAndWait()` — clicks a locator and waits for an API response matching the actor's URL pattern
- `ApiHelper.gotoWithWait()` — navigates to a URL and waits for network idle
- `TableHelper.getRow()`, `getRows()`, `getCell()`, `getCellInput()`, `getSortButton()` — table element accessors
- `utils.ts` — filter management (`openFilter`, `addFilter`, `applyFilters`), primitive field operations (`fillPrimitiveField`, `fillEnumCombobox`), relation element operations (`fillSingleRelationElement`, `createCollectionRelationElement`), row assertions (`assertRows`, `assertCellContent`), and navigation utilities (`navigateToAccess`, `backNavigation`)
- `testIdHelpers.ts` — typed helper functions that accept `VisualElementIds` entries and use `page.getByTestId()` for element location: field fill/clear/assert (`fillFieldByTestId`, `clearFieldByTestId`, `assertFieldValueByTestId`), checkbox operations (`setCheckboxByTestId`, `assertCheckboxByTestId`), enum combobox (`selectEnumByTestId`, `assertEnumByTestId`), button clicks (`clickByTestId`, `clickByTestIdWithWait`), tab switching (`switchTabByTestId`), container scoping (`getContainerByTestId`), visibility/state assertions (`assertVisibleByTestId`, `assertHiddenByTestId`, `assertEnabledByTestId`, `assertDisabledByTestId`), and filter dialog actions (`applyFilterByTestId`, `clearFilterByTestId`, `closeFilterByTestId`)

#### Scenario: API helper waits for response
- **GIVEN** a generated `ApiHelper` with the application's actor URL regex
- **WHEN** `triggerAndWait(page, locator)` is called
- **THEN** it clicks the locator and waits for a response matching the actor's API endpoint pattern

#### Scenario: TestId helpers are generated
- **WHEN** the generator processes a UI model
- **THEN** `helpers/testIdHelpers.ts` SHALL be generated alongside `helpers/utils.ts`, `helpers/ApiHelper.ts`, and `helpers/TableHelper.ts`
