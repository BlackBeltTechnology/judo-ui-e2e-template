## ADDED Requirements

### Requirement: Platform-constant testids are exposed via a top-level `PlatformTestIds` export

The generator SHALL emit, in every actor's `VisualElementIds.ts`, exactly one new top-level export named `PlatformTestIds`. The export SHALL appear once per file, AFTER all per-`PageContainer` exports produced by the existing `sortedPageContainers` loop, and SHALL NOT alter or remove any existing export.

#### Scenario: PlatformTestIds appears at the end of every generated file

- **WHEN** the generator runs for any actor with any non-empty `PageContainer` set
- **THEN** the generated `VisualElementIds.ts` SHALL contain a line matching `export const PlatformTestIds = {` after the last per-page-container export
- **AND** the file SHALL end with the `};` closing the `PlatformTestIds` block (allowing one optional trailing newline)

#### Scenario: Existing exports are not modified by this change

- **WHEN** the generator runs against a fixture for which a pre-change baseline `VisualElementIds.ts` was captured
- **THEN** every `export const <ContainerName> = {...}` block from the baseline SHALL appear in the post-change output byte-for-byte identical
- **AND** the only additional content in the post-change output SHALL be the new `PlatformTestIds` block plus any whitespace separating it from the prior exports

### Requirement: PlatformTestIds organises testids into seven family namespaces

The `PlatformTestIds` export SHALL be a single object containing exactly these seven top-level keys (camelCase, lexicographic order is NOT required — implementation may choose any stable order):
`confirmDialog`, `bulkOpDialog`, `operationFaultDialog`, `applicationSelectorDialog`, `applicationChrome`, `splitButtonMenu`, `inlineBinaryPreviewDialog`.

Each top-level key SHALL map to a nested object containing the leaves listed in the next requirement.

#### Scenario: All seven family keys are present

- **WHEN** the generator's `PlatformTestIds` block is examined as parsed TypeScript
- **THEN** `Object.keys(PlatformTestIds).sort()` SHALL equal `["applicationChrome", "applicationSelectorDialog", "bulkOpDialog", "confirmDialog", "inlineBinaryPreviewDialog", "operationFaultDialog", "splitButtonMenu"]`

#### Scenario: No additional top-level keys leak in

- **WHEN** new platform testids are discovered in the React template that do not fit one of the seven families
- **THEN** the implementing agent SHALL update this spec (adding a new family namespace) BEFORE adding the testid — the seven family list is closed by definition of this requirement until the spec is updated

### Requirement: PlatformTestIds export shape lists exactly the 22 platform-fixed DOM testids

The `PlatformTestIds` export SHALL contain the following leaves, each of the form `{ id: "<exact-dom-testid-string>" }`. The string values SHALL be byte-for-byte equal to the `data-testid` attribute values emitted in `judo-ui-react-template`'s `actor/src/**/*.hbs` source files at the version pinned by this repo's downstream consumer (see source mapping in design.md).

```ts
export const PlatformTestIds = {
  confirmDialog: {
    deleteAction: {
      confirm:     { id: "delete-action-action-confirm" },
      cancel:      { id: "delete-action-action-cancel" },
      dialogTitle: { id: "delete-action-dialog-title" },
    },
    rowDeleteAction: {
      confirm:     { id: "row-delete-action-action-confirm" },
      cancel:      { id: "row-delete-action-action-cancel" },
      dialogTitle: { id: "row-delete-action-dialog-title" },
    },
    scrollDialogDescription: { id: "scroll-dialog-description" },
  },
  bulkOpDialog: {
    execute:  { id: "use-crud-dialog-execute" },
    close:    { id: "use-crud-dialog-close" },
    closeTop: { id: "use-crud-dialog-close-top" },
  },
  operationFaultDialog: {
    title:   { id: "fault-dialog-title" },
    content: { id: "fault-dialog-content" },
    close:   { id: "close-fault-dialog" },
  },
  applicationSelectorDialog: {
    close:  { id: "application-changer-close" },
    submit: { id: "application-changer-submit" },
  },
  applicationChrome: {
    breadcrumb:      { id: "application-breadcrumb" },
    pageHeaderTitle: { id: "application-page-header-title" },
    profile:         { id: "profile" },
    submenu:         { id: "submenu" },
  },
  splitButtonMenu: { id: "split-button-menu" },
  inlineBinaryPreviewDialog: {
    closeTop: { id: "close-inline-binary-dialog-top-button" },
    close:    { id: "close-inline-binary-dialog-button" },
  },
};
```

The total leaf count is 22. The leaves are mapped to source `data-testid` literals as follows (this mapping is normative — it is the contract between this repo and `judo-ui-react-template`):

| Leaf path | DOM testid | Source `.hbs` in `judo-ui-react-template/judo-ui-react/src/main/resources/` |
|---|---|---|
| `confirmDialog.deleteAction.confirm.id` | `delete-action-action-confirm` | `actor/src/pages/actions/DeleteAction.fragment.hbs:5` + `actor/src/components/dialog/ConfirmationDialog.tsx.hbs:55` |
| `confirmDialog.deleteAction.cancel.id` | `delete-action-action-cancel` | same pair, ConfirmationDialog line 52 |
| `confirmDialog.deleteAction.dialogTitle.id` | `delete-action-dialog-title` | same pair, ConfirmationDialog line 45 |
| `confirmDialog.rowDeleteAction.confirm.id` | `row-delete-action-action-confirm` | `actor/src/pages/actions/RowDeleteAction.fragment.hbs:5` + `ConfirmationDialog.tsx.hbs:55` |
| `confirmDialog.rowDeleteAction.cancel.id` | `row-delete-action-action-cancel` | same pair, ConfirmationDialog line 52 |
| `confirmDialog.rowDeleteAction.dialogTitle.id` | `row-delete-action-dialog-title` | same pair, ConfirmationDialog line 45 |
| `confirmDialog.scrollDialogDescription.id` | `scroll-dialog-description` | `actor/src/components/dialog/ConfirmationDialog.tsx.hbs:47` |
| `bulkOpDialog.execute.id` | `use-crud-dialog-execute` | `actor/src/hooks/useCRUDDialog.tsx.hbs:240` |
| `bulkOpDialog.close.id` | `use-crud-dialog-close` | `actor/src/hooks/useCRUDDialog.tsx.hbs:233` |
| `bulkOpDialog.closeTop.id` | `use-crud-dialog-close-top` | `actor/src/hooks/useCRUDDialog.tsx.hbs:199` |
| `operationFaultDialog.title.id` | `fault-dialog-title` | `actor/src/components/dialog/OperationFaultDialog.tsx.hbs:51` |
| `operationFaultDialog.content.id` | `fault-dialog-content` | `actor/src/components/dialog/OperationFaultDialog.tsx.hbs:57` |
| `operationFaultDialog.close.id` | `close-fault-dialog` | `actor/src/components/dialog/OperationFaultDialog.tsx.hbs:73` |
| `applicationSelectorDialog.close.id` | `application-changer-close` | `actor/src/components/ApplicationSelector.tsx.hbs:81` |
| `applicationSelectorDialog.submit.id` | `application-changer-submit` | `actor/src/components/ApplicationSelector.tsx.hbs:92` |
| `applicationChrome.breadcrumb.id` | `application-breadcrumb` | `actor/src/components/CustomBreadcrumb.tsx.hbs:195` |
| `applicationChrome.pageHeaderTitle.id` | `application-page-header-title` | `actor/src/components/PageHeader.tsx.hbs:98` |
| `applicationChrome.profile.id` | `profile` | `actor/src/layout/BottomMenu/BottomProfile/index.tsx.hbs:135` AND `actor/src/layout/Drawer/DrawerContent/DrawerProfile/index.tsx.hbs:220` (mutually exclusive responsive renders) |
| `applicationChrome.submenu.id` | `submenu` | `actor/src/layout/BottomMenu/index.tsx.hbs:295` |
| `splitButtonMenu.id` | `split-button-menu` | `actor/src/containers/dialog.tsx.hbs:290` |
| `inlineBinaryPreviewDialog.closeTop.id` | `close-inline-binary-dialog-top-button` | `actor/src/utilities/file-handling.tsx.hbs:68` |
| `inlineBinaryPreviewDialog.close.id` | `close-inline-binary-dialog-button` | `actor/src/utilities/file-handling.tsx.hbs:87` |

#### Scenario: Every expected DOM testid string appears in the export

- **WHEN** the unit test `VisualElementHelperTest.PlatformTestIdsExportTest.exportContainsAllExpectedDomTestidStrings` runs
- **THEN** for each of the 22 DOM testid strings listed in the mapping table above, the generator's output SHALL contain that string as a substring inside double quotes (`"<value>"`)
- **AND** if any string is absent, the test SHALL fail with a message naming the missing testid

#### Scenario: Leaf node format is `{ id: <string> }` with no `label` property

- **WHEN** any leaf entry under `PlatformTestIds` is examined
- **THEN** the leaf SHALL be an object literal with exactly one property `id`, whose value is a non-empty string
- **AND** the leaf SHALL NOT contain a `label` property (distinguishing platform-constant leaves from model-derived leaves which DO carry `label`)

#### Scenario: `splitButtonMenu` is a leaf, not a namespace

- **WHEN** `PlatformTestIds.splitButtonMenu` is accessed
- **THEN** it SHALL itself be a leaf of the form `{ id: "split-button-menu" }` (not a wrapper object containing further leaves) — this is the only single-testid family in the export, modeled as a leaf for ergonomics

### Requirement: Generator implementation is centralised in `VisualElementHelper.java`

The generator SHALL expose a public static method `getPlatformTestIdsExport()` on `hu.blackbelt.judo.ui.generator.playwright.VisualElementHelper` returning the `PlatformTestIds` block as a `String`. The method SHALL be discoverable from Handlebars templates via the existing `@TemplateHelper` annotation on the class.

#### Scenario: Method is callable from Handlebars by its method name

- **WHEN** the Handlebars expression `{{{getPlatformTestIdsExport}}}` is evaluated during template rendering
- **THEN** it SHALL resolve to the value returned by `VisualElementHelper.getPlatformTestIdsExport()`
- **AND** the resolved value SHALL NOT be HTML-escaped (the triple-brace form `{{{ ... }}}` is mandatory)

#### Scenario: Method is parameterless and pure

- **WHEN** `VisualElementHelper.getPlatformTestIdsExport()` is called with no arguments
- **THEN** it SHALL return a `String` whose content matches the export shape specified in this spec
- **AND** the method SHALL have no model parameters, no I/O, and no side effects
- **AND** repeated calls SHALL return equal values (string equality)

### Requirement: Handlebars template invokes the new method after the page-container loop

The Handlebars template at `judo-ui-playwright-e2e-template/src/main/resources/actor/playwright/helpers/visualElementIds/VisualElementIds.hbs` SHALL contain exactly one new invocation `{{{getPlatformTestIdsExport}}}` placed AFTER the closing `{{/each}}` of the existing `sortedPageContainers` loop. No other template change SHALL be made by this requirement.

#### Scenario: Template structure after this change

- **WHEN** the file `VisualElementIds.hbs` is read after this change is applied
- **THEN** the file SHALL contain (in order): the existing `{{# each (sortedPageContainers application) as |pageContainer| }}` loop with its existing body, the existing `{{/each}}` closer, and one new line `{{{getPlatformTestIdsExport}}}` immediately after

### Requirement: Generated TypeScript remains syntactically valid

The generated `VisualElementIds.ts` files SHALL pass `pnpm install` (which includes TypeScript type-checking in this repo's itest setup) for every actor fixture in `judo-ui-playwright-e2e-template-itest`.

#### Scenario: Integration test passes after this change

- **WHEN** `./mvnw clean install` is run from this repo's root after applying this change
- **THEN** the build SHALL succeed, including the `judo-ui-playwright-e2e-template-itest` module which generates a Playwright fixture and runs `pnpm install` on it
- **AND** no fixture SHALL produce TypeScript errors originating from the new `PlatformTestIds` block

### Requirement: Drift between this spec and the React template is detected

A unit test SHALL exist that fails if any DOM testid string listed in the mapping table above is missing from the generator's output. This test serves as the canary for React-template drift — if a future React-template version renames or removes one of the testids and this repo bumps to that version, the test SHALL fail noisily so the spec can be updated alongside.

#### Scenario: Renaming a testid in the React template surfaces as a unit-test failure

- **GIVEN** a hypothetical future change in `judo-ui-react-template` that renames `use-crud-dialog-execute` to `bulk-op-dialog-execute`
- **AND** this repo bumps its React template dependency version to that release
- **WHEN** the unit test `exportContainsAllExpectedDomTestidStrings` runs
- **THEN** the test SHALL still assert against `use-crud-dialog-execute` (the spec-frozen string) and SHALL fail because the catalogue still emits the old string
- **NOTE** — the failure path is intentional. The remediation is: review the React template release notes, decide whether to keep emitting the old string (e.g. for backward compatibility) or to update this spec + the generator method + the test fixtures to the new string. There is no graceful auto-update.
