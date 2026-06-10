## ADDED Requirements

### Requirement: Sidebar.navItems exposes every page-navigation entry

The generator SHALL emit, in every actor's `VisualElementIds.ts`, exactly one new top-level export named `Sidebar`, shaped as `export const Sidebar = { navItems: { ... } };`. The `navItems` sub-object SHALL contain one `{ id, label }` leaf for every navigation item in `Application.navigationController.items` (recursively flattened across group containers) whose `.target` attribute is a non-null `PageDefinition`.

Each leaf's `id` value SHALL be `getXMIID(navigationItem).replaceAll("@", "")` — the navigation item's own XMI ID with `@` characters stripped, byte-identical to the `data-testid` value emitted by the React template at `actor/src/layout/Drawer/DrawerContent/Navigation/NavItem.tsx.hbs:100` and `:131`.

Each leaf's `label` value SHALL be the React-template-resolved i18n default text for that navigation entry (the `defaultValue` argument to the `t(...)` translation call).

Leaf keys SHALL be produced by the existing `visualElementName(...)` helper used elsewhere in this generator, with duplicate-key resolution applied via the existing `_2`/`_3` suffix convention.

#### Scenario: Page-navigation leaf appears in Sidebar.navItems and NOT in ActorMenu.operations

- **GIVEN** an `Application` whose `navigationController.items` contains one leaf with `.target` set to a `PageDefinition` named `Dashboard` (navigation item XMI ID `"App/@nav/_dashItem"`, i18n default text `"Dashboard"`)
- **WHEN** the generator runs
- **THEN** the generated `VisualElementIds.ts` SHALL contain `export const Sidebar = {` followed by a `navItems: {` block containing the leaf `dashboard: { id: "App/nav/_dashItem", label: "Dashboard" }` (the `@` has been stripped from the XMI ID)
- **AND** the generated `ActorMenu.operations` block SHALL NOT contain any leaf referencing this navigation item

#### Scenario: Empty navigation still emits an empty Sidebar.navItems namespace

- **GIVEN** an `Application` whose `navigationController` is null, OR whose `navigationController.items` is empty, OR whose items contain no `.target`-bearing leaves
- **WHEN** the generator runs
- **THEN** the generated `VisualElementIds.ts` SHALL contain `export const Sidebar = { navItems: {} };` (empty inner object, present export)
- **AND** the export SHALL NOT be omitted or replaced with `null` / `undefined`

### Requirement: ActorMenu.operations exposes every operation-invocation entry

The generator SHALL emit, in every actor's `VisualElementIds.ts`, exactly one new top-level export named `ActorMenu`, shaped as `export const ActorMenu = { operations: { ... } };`. The `operations` sub-object SHALL contain one `{ id, label }` leaf for every navigation item in `Application.navigationController.items` (recursively flattened) whose `.actionDefinition` attribute is non-null.

Each leaf's `id` value SHALL be `getXMIID(navigationItem).replaceAll("@", "")`, matching the same `data-testid` derivation as `Sidebar.navItems` (the React template renders both kinds of leaf through the same `<ListItemButton>` template in `NavItem.tsx.hbs`).

Each leaf's `label` value SHALL be the i18n default text for the operation navigation entry.

Leaf keys SHALL be derived via `visualElementName(...)` from the navigation item's operation name (or equivalent stable identifier), with duplicate-key resolution applied identically to `Sidebar.navItems`.

The `Sidebar.navItems` and `ActorMenu.operations` predicates SHALL be mutually exclusive: by model invariant, a leaf has either `.target` OR `.actionDefinition` set, never both. Therefore no leaf SHALL appear in both exports.

#### Scenario: Operation-invocation leaf appears in ActorMenu.operations and NOT in Sidebar.navItems

- **GIVEN** an `Application` whose `navigationController.items` contains one leaf with `.actionDefinition` set to an operation named `refreshAll` (navigation item XMI ID `"App/@nav/_refreshItem"`, i18n default text `"Refresh All"`)
- **WHEN** the generator runs
- **THEN** the generated `VisualElementIds.ts` SHALL contain `export const ActorMenu = {` followed by an `operations: {` block containing the leaf `refreshAll: { id: "App/nav/_refreshItem", label: "Refresh All" }`
- **AND** the generated `Sidebar.navItems` block SHALL NOT contain any leaf referencing this navigation item

#### Scenario: Empty operations set still emits an empty ActorMenu.operations namespace

- **GIVEN** an `Application` whose navigation contains zero `.actionDefinition`-bearing leaves (the items list may still contain `.target`-bearing leaves and group containers)
- **WHEN** the generator runs
- **THEN** the generated `VisualElementIds.ts` SHALL contain `export const ActorMenu = { operations: {} };` (empty inner object, present export)
- **AND** the export SHALL NOT be omitted

### Requirement: Group containers are traversed recursively, not exposed as leaves

A navigation item whose `items[]` is non-empty (a group container — typically rendered by the React template as a `<Collapse>` drawer section, never as a `<ListItemButton>`) SHALL NOT appear as a leaf in either `Sidebar.navItems` or `ActorMenu.operations`. The generator SHALL recurse into `item.getItems()` at every nesting level and flatten matching descendant leaves into the appropriate top-level export.

Group containers have neither `.target` nor `.actionDefinition` set (model invariant); they therefore fail both predicates AND would have no DOM `data-testid` to anchor a catalogue entry on. Recursive descent ensures that deeply-nested page-nav and operation-invoke leaves still appear in the catalogue regardless of how many group-container levels they sit under.

#### Scenario: Leaves nested under a group container appear flattened at the top of their export

- **GIVEN** an `Application` whose `navigationController.items[0]` is a group container (no `.target`, no `.actionDefinition`) whose `items[]` contains two leaves: one `.target`-bearing (page-nav, label `"Admin Users"`, XMI ID `"App/@nav/_adminUsersItem"`) and one `.actionDefinition`-bearing (operation, label `"Refresh All"`, XMI ID `"App/@nav/_refreshItem"`)
- **WHEN** the generator runs
- **THEN** `Sidebar.navItems` SHALL contain a leaf `adminUsers: { id: "App/nav/_adminUsersItem", label: "Admin Users" }` at the top level of `navItems` (NOT nested under any group-named sub-object)
- **AND** `ActorMenu.operations` SHALL contain a leaf `refreshAll: { id: "App/nav/_refreshItem", label: "Refresh All" }` at the top level of `operations`
- **AND** neither export SHALL contain any leaf whose `id` corresponds to the enclosing group container itself

**NOTE** — `id` values are byte-identical to the DOM `data-testid` attributes emitted by `judo-ui-react-template`'s `actor/src/layout/Drawer/DrawerContent/Navigation/NavItem.tsx.hbs:100,131` after the paired Class II change `judo-ui-react-template/openspec/changes/testid-sidebar-and-actor-menu/` ships. The catalogue-side `@`-strip in `getXMIID(navigationItem).replaceAll("@", "")` mirrors the React template's nav-tree builder. If either side's derivation changes, both repos' unit tests (`VisualElementHelperTest#sidebarNavItemsExport` here, the React template's equivalent there) must be updated in lock-step; otherwise downstream `getByTestId(Sidebar.navItems.<entity>.id)` / `getByTestId(ActorMenu.operations.<opName>.id)` calls fail with "no element found" (audit findings F1 + F5 in `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md`).
