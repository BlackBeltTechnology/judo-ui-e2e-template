## ADDED Requirements

### Requirement: PlatformTestIds exposes a `filterDialog.operators` namespace with one leaf per Filter dialog operator

The `PlatformTestIds` export SHALL contain a new top-level family key `filterDialog` whose value is an object with exactly one sub-namespace `operators`. The `operators` namespace SHALL contain exactly eleven leaves, each of the form `{ id: "filter-operator-<kebab-name>" }`. The eleven leaves correspond to the operator values surfaced by the React template's filter operator enums in `judo-ui-react-template/judo-ui-react/src/main/resources/actor/src/utilities/filter-helper.ts.hbs`:

```ts
filterDialog: {
  operators: {
    equal:          { id: "filter-operator-equal" },
    notEqual:       { id: "filter-operator-not-equal" },
    lessThan:       { id: "filter-operator-less-than" },
    lessOrEqual:    { id: "filter-operator-less-or-equal" },
    greaterThan:    { id: "filter-operator-greater-than" },
    greaterOrEqual: { id: "filter-operator-greater-or-equal" },
    like:           { id: "filter-operator-like" },
    isEmpty:        { id: "filter-operator-is-empty" },
    isNotEmpty:     { id: "filter-operator-is-not-empty" },
    equals:         { id: "filter-operator-equals" },
    notEquals:      { id: "filter-operator-not-equals" },
  },
},
```

The eleven leaves SHALL match the `data-testid` literals emitted on operator `<MenuItem>` elements by the companion React-template change `judo-ui-react-template/openspec/changes/testid-filter-dialog-chrome-and-operators/`. The mapping is normative — it is the contract between this repo and `judo-ui-react-template`:

| Leaf path | DOM testid | React-template enum source (`filter-helper.ts.hbs`) | Used by data type |
|---|---|---|---|
| `filterDialog.operators.equal.id` | `filter-operator-equal` | `_FilterOperationType.EQUAL = 'equal'` (line 18) | numeric, string |
| `filterDialog.operators.notEqual.id` | `filter-operator-not-equal` | `_FilterOperationType.NOT_EQUAL = 'notEqual'` (line 19) | numeric, string |
| `filterDialog.operators.lessThan.id` | `filter-operator-less-than` | `_FilterOperationType.LESS = 'lessThan'` (line 22) | numeric |
| `filterDialog.operators.lessOrEqual.id` | `filter-operator-less-or-equal` | `_FilterOperationType.LESS_OR_EQUAL = 'lessOrEqual'` (line 23) | numeric |
| `filterDialog.operators.greaterThan.id` | `filter-operator-greater-than` | `_FilterOperationType.GREATER = 'greaterThan'` (line 24) | numeric |
| `filterDialog.operators.greaterOrEqual.id` | `filter-operator-greater-or-equal` | `_FilterOperationType.GREATER_OR_EQUAL = 'greaterOrEqual'` (line 25) | numeric |
| `filterDialog.operators.like.id` | `filter-operator-like` | `_FilterOperationType.LIKE = 'like'` (line 26) | string |
| `filterDialog.operators.isEmpty.id` | `filter-operator-is-empty` | `_FilterOperationType.IS_EMPTY = 'isEmpty'` (line 20) | all |
| `filterDialog.operators.isNotEmpty.id` | `filter-operator-is-not-empty` | `_FilterOperationType.IS_NOT_EMPTY = 'isNotEmpty'` (line 21) | all |
| `filterDialog.operators.equals.id` | `filter-operator-equals` | `_BooleanOperation.equals` / `_EnumerationOperation.equals` | boolean, enumeration |
| `filterDialog.operators.notEquals.id` | `filter-operator-not-equals` | `_EnumerationOperation.notEquals` | enumeration |

Adding `filterDialog` raises the closed-list family count from seven to eight; the existing requirement "PlatformTestIds organises testids into seven family namespaces" is implicitly amended to "eight family namespaces" (the spec scenario `Object.keys(PlatformTestIds).sort()` SHALL include `"filterDialog"` alongside the seven pre-existing keys). No other top-level family is added by this change.

#### Scenario: PlatformTestIds.filterDialog.operators exposes the eleven operator leaves

- **WHEN** the unit test `VisualElementHelperTest.PlatformTestIdsExportTest.platformTestIdsExportsFilterDialogOperators` runs against `VisualElementHelper.getPlatformTestIdsExport()`
- **THEN** the returned string SHALL contain the substring `filterDialog: {`
- **AND** SHALL contain the substring `operators: {` nested inside the `filterDialog` block
- **AND** for each of the eleven DOM testid strings listed in the mapping table above, the returned string SHALL contain that string as a substring inside double quotes (`"<value>"`)
- **AND** if any string is absent, the test SHALL fail with a message naming the missing operator

#### Scenario: Both equal/equals and notEqual/notEquals twin pairs are present

- **WHEN** the generator's `PlatformTestIds.filterDialog.operators` block is examined
- **THEN** it SHALL contain BOTH `equal: { id: "filter-operator-equal" }` (singular form, used by numeric and string operator enums) AND `equals: { id: "filter-operator-equals" }` (plural form, used by `_BooleanOperation.equals` and `_EnumerationOperation.equals`)
- **AND** it SHALL contain BOTH `notEqual: { id: "filter-operator-not-equal" }` (singular, numeric/string) AND `notEquals: { id: "filter-operator-not-equals" }` (plural, `_EnumerationOperation.notEquals`)
- **AND** the two equality forms SHALL be distinct leaves with distinct testid values — neither is an alias for the other

**NOTE** — the twin-naming reflects the React template's two-enum split:
- Numeric and String column types use `_FilterOperationType.EQUAL = 'equal'` / `_FilterOperationType.NOT_EQUAL = 'notEqual'` (singular forms) — see `filter-helper.ts.hbs:18-19` and the `_NumericOperation.equal` / `_StringOperation.equal` switch arms.
- Boolean and Enumeration column types use `_BooleanOperation.equals` / `_EnumerationOperation.equals` / `_EnumerationOperation.notEquals` (plural forms) — see `filter-helper.ts.hbs:95,103,305,324,326`.
- The helper function `getEqualityOperator(filter: Filter): 'equal' | 'equals'` (`filter-helper.ts.hbs:113-130`) selects the form at runtime based on column data type.

Both forms surface in the DOM (Boolean columns render MenuItems carrying `filter-operator-equals`; Numeric columns render MenuItems carrying `filter-operator-equal`). Spec authors must pick the form matching the column's data type — see the companion change `expose-filter-dialog-chrome-and-operators-catalogue/design.md` §D1 for the rationale. Audit finding F15 (`/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md`) tracks the 25 conversion sites unblocked by this requirement.
