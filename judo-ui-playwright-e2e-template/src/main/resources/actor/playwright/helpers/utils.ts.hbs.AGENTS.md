# `utils.ts.hbs`

Emits `playwright/helpers/utils.ts`. Contains no Handlebars expressions — it is copied through
unchanged, so it is identical for every generated actor. It is the action/assertion DSL the
generated and hand-written tests under `playwright/tests/` import.

Instantiates one module-level `const apiHelper = new ApiHelper()` and uses it internally; most
exported functions ALSO take an `apiHelper` parameter, and the two are independent instances.

## Exported constants and types

- `TEST_DATA_PREFIX = 'X_TEST_'` — convention marker for rows a test created.
- `interface AddFilterSpec` — `attributeName`, `startOption`, `option`, `value`, optional
  `type`, `operationNth`, `valueNth`.
- `interface RelationCreateElement` — `type` (`'string' | 'numeric' | 'date' | 'boolean' | 'single'`),
  `name`, `value`.
- `interface CellAssertData` — `cellName`, `textOperation` (`'Contain' | 'Have' | 'BooleanValue'`),
  `value`.
- Internal aliases: `FilterType` = `'text' | 'numeric' | 'boolean' | 'enum'`, `ElementNameType` =
  `string | RegExp`, `BackNavigationOptions` = `{ checkNetwork?, regexExp? }`, plus `EnumOption`,
  `RowType`, `ComboboxOptions`.

## Exported functions by area

**Formatting** — `formatNumber(input)` via `Intl.NumberFormat('en-US')`, so assertions on numbers
are locale-pinned to US grouping.

**Filters** — `openFilter`, `clearFilters`, `addFilter`, `applyFilters`, `openClearAndApplyFilters`,
`openAddAndApplyFilters`. `applyFilters` targets the button labelled `Apply (${count})`, so the
count passed must equal the number of filters actually staged. `addFilter` branches on
`FilterType` and throws `Error("Unsupported filter type: ...")` for anything else; `'boolean'` is
accepted but performs no value entry.

**Assertions** — `assertRows`, `assertRowContent`, `assertCellContent`. `assertRows` is 1-based
against `TableHelper.getRow` (index 0 is the header). `BooleanValue` compares the icon span's
class against `mdi mdi-check-circle JUDO-mdi-icon true` / `mdi-close-circle ... false` /
`mdi-minus ... undefined`; any other value throws, as does an unknown `textOperation`.

**Primitive fields** — `fillPrimitiveField`, `clearPrimitiveField`, `fillPrimitiveCheckBox`,
`checkPrimitiveFieldHasValue`, `fillEnumCombobox`, `checkEnumCombobox`, `checkEnumComboboxOptions`,
`checkCheckboxPrimitiveCheckBoxHasValue`. `hasModeledFilter: true` switches to `.nth(1)` because a
modelled filter renders a second control with the same label.
`getInputByLabel` keeps only `input, textarea` of a label match (column menu buttons and picker groups share the label).
Date picker value typed into its sections. Fill waits 300 ms: `DebouncedTextField` drops pending text on re-render. See change: JNG-6368.

**Single relations** — `fillSingleRelationElement`, `unsetSingleRelationElement`,
`createSingleRelationElement`, `openSingleRelationElementCreate`,
`submitSingleRelationElementCreate`, `attachOnSingelRelationElement` *(sic)*,
`openSingleRelationSelector`, `deleteSingleRelationElement`, `navigateToSingleRelation`,
`checkSingleRelationElementHasValue`, `checkEmptySingleRelationElement`.

**Collections** — `navigateToCollectionRelationButton`, `selectRowsOnTable`, `selecAllRowsOnTable`
*(sic)*, `createCollectionRelationElement`, `openCollectionRelationElementCreate`,
`submitCollectioRelationElementCreate` *(sic)*, `acceptChangesOnDialogElement`, `bulkRemoveOnTable`,
`bulkDeleteOnTable`.

**Access pages / navigation / operations** — `navigateToAccess`, `createOnAccesList` *(sic)*,
`submitOnAccesListCreate`, `navigateToAnAccessListElement`, `updateAccessViewPage`,
`backNavigation`, `proccessRelationElement` *(sic)*, `callOperationWithInput`,
`submitOperationCall`.

## Contracts a caller can violate

- Button and menu-item names are matched on literal strings that embed Material Design Icon glyphs
  (`󰆓 Update`, `󱪝 Create`, `󰄬 Ok`, `󰅂 Submit`, `󰁍 Back`, `󰗨 Delete element`,
  `󰌸 Unset element`, `󰈲 Filter`, `Clear all`, `Add new filter`, `Select all rows`, …). Changing
  the React template's label or icon breaks these locators, and the failure surfaces as a timeout,
  not a diff.
- Backend waits are keyed on URL-suffix regexes (`/.*list$/`, `/.*range$/`, `/.*~template$/`,
  `/.*~validate$/`, `/.*get$/`). A caller passing the wrong `regexExp` override waits on a request
  that never arrives.
- `createSingleRelationElement` and `createCollectionRelationElement` call their `submit*` helper
  WITHOUT `await` — the returned promise is unhandled and the following `waitForTimeout(200)` is the
  only synchronisation.
- Timing throughout is fixed `page.waitForTimeout(200)`, not condition-based; slow environments
  make these functions flaky by construction.
- `proccessRelationElement` silently `break`s on any `type` outside its five cases, so an
  unsupported relation type is a no-op rather than an error.
- The misspelled exports listed above are the real symbol names — correcting a spelling breaks
  every generated test that imports it.
