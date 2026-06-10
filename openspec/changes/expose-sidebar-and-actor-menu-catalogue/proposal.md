## Why

The generated `VisualElementIds.ts` catalogue exposes testids for elements inside per-page UI trees (Form fields, Tables, Buttons, Tabs, etc.). It does **not** expose testids for the two app-level navigation surfaces that every actor renders:

1. **The sidebar drawer** — `actor/src/layout/Drawer/DrawerContent/Navigation/NavItem.tsx.hbs:100,131` renders a `<ListItemButton>` for every navigation item produced from `Application.navigationController.items`. Items whose `.target` is a `PageDefinition` are **page-navigation entries** (clicking them routes the user to a `<View>` page).
2. **The actor menu (top-bar / drawer overflow)** — the same `NavItem.tsx.hbs` traversal also emits `<ListItemButton>` entries for navigation items whose `.actionDefinition` is set; clicking these **invokes a backend operation** rather than navigating.

A downstream Playwright canonization audit (`BlackBeltTechnology/judo-tatami-tests`, change `canonize-e2e-locators-to-testid`) identified **two confirmed-bug findings** caused entirely by this catalogue gap:

| Finding | Sites blocked | Description |
|---|---:|---|
| **F1 — Sidebar nav items** | 155 | Page-navigation `<ListItemButton>` entries inside the drawer (`item.target` is a `PageDefinition`) — specs currently use `getByLabel(<i18n-text>)` which breaks under translation drift |
| **F5 — Actor menu operations** | 95 | Operation-invocation `<ListItemButton>` entries (`item.actionDefinition` is set) — same label-based fragility, plus risk of ambiguous matches against page-nav labels |

These DOM `data-testid` attributes **do not exist today** in the React template — they are added by a paired Class II DOM-side change in the sibling repo:

> `BlackBeltTechnology/judo-ui-react-template`, change `testid-sidebar-and-actor-menu` (paired companion to this change; **DOM-side ships first, this catalogue-side change ships immediately after**).

The DOM-side change emits `data-testid={item.id}` on both `<ListItemButton>` render sites in `NavItem.tsx.hbs:100,131`. The `item.id` value is set in the React template's navigation-tree builder as `getXMIID(navigationItem).replaceAll("@", "")` — the navigation item's own XMI ID, with `@` characters stripped to keep the DOM attribute syntactically clean.

This change is the catalogue-side companion: it exposes those XMI IDs as two new top-level exports in every generated `VisualElementIds.ts`, so spec authors can write `getByTestId(Sidebar.navItems.dashboard.id)` and `getByTestId(ActorMenu.operations.refreshAll.id)` instead of label-based locators.

## What Changes

This change is classified as Class II catalogue-side per the upstream-testid-fix workflow playbook — the DOM-side counterpart (`judo-ui-react-template/openspec/changes/testid-sidebar-and-actor-menu/`) ships first; this change ships immediately after and bumps the e2e-template version downstream consumers pin.

### (a) New top-level export `Sidebar.navItems` (F1)

- **Emit `export const Sidebar = { navItems: { ... } };`** in every generated `VisualElementIds.ts`, containing one `{ id, label }` leaf per navigation item with `.target` set to a `PageDefinition`.
- Keys are `visualElementName(...)`-derived camelCase identifiers (the same convention used for per-PageContainer top-level export keys), so a navigation item routing to the `Dashboard` page becomes `Sidebar.navItems.dashboard`.
- The `id` value is the navigation item's XMI ID with `@` characters stripped (mirroring `NavItem.tsx.hbs`'s `getXMIID(navigationItem).replaceAll("@", "")`).
- The `label` value is the i18n `defaultValue` (the English fallback string) — matches the existing leaf convention for model-derived leaves.

### (b) New top-level export `ActorMenu.operations` (F5)

- **Emit `export const ActorMenu = { operations: { ... } };`** containing one `{ id, label }` leaf per navigation item with `.actionDefinition` set.
- Keys are operation-name-derived camelCase identifiers (so a navigation item invoking the `refreshAll` operation becomes `ActorMenu.operations.refreshAll`).
- `id` and `label` use the same derivation rules as `Sidebar.navItems`.

### (c) Recursive traversal of group containers

- Group navigation items (those whose `items[]` is non-empty) appear in the React template's tree as collapsible drawer sections; they themselves have no `.target` and no `.actionDefinition` (they are pure containers).
- The generator SHALL recurse into `item.items` at every nesting level and flatten the leaves into the appropriate top-level export — group nodes are NOT emitted as catalogue entries; only their leaf descendants are.

### What this change does NOT do

- Does **not** modify `judo-ui-react-template`. The DOM-side `data-testid={item.id}` emission lives in the paired Class II change `judo-ui-react-template/openspec/changes/testid-sidebar-and-actor-menu/`. This change is purely catalogue-side.
- Does **not** alter any existing exported object in `VisualElementIds.ts`. `Sidebar` and `ActorMenu` are purely additive top-level identifiers; no existing per-`PageContainer` export changes.
- Does **not** expose group-container (folder) navigation items themselves as catalogue entries — only their page-nav and operation-invoke leaves. Group containers have no `data-testid` in the DOM either (the React template emits `data-testid` only on `<ListItemButton>` leaves, not on `<Collapse>` group wrappers).
- Does **not** introduce a single merged `Sidebar.{navItems, operations}` namespace. The split into `Sidebar` (page-nav, F1) and `ActorMenu` (operation-invoke, F5) is deliberate — see `design.md` §D1 for the spec-author-rationale.
- Does **not** emit empty leaves: if an actor's `navigationController` has zero `.target`-bearing items, the helper still emits `export const Sidebar = { navItems: {} };` (empty namespace), so spec authors can `import { Sidebar } from ...` unconditionally without first checking whether the import exists. Same for `ActorMenu.operations`.
- Does **not** address other audit findings (F2, F3, F4, F6, F8, F9, F10, F11, F13, F14, F15). Those have separate changes — F2/F4/F8 already shipped in `expose-platform-constant-testids`; F11 shipped in `expose-table-row-edit-actions`.

## Capabilities

### New Capabilities

- **`sidebar-and-actor-menu-catalogue`** — Expose React-template-emitted navigation `data-testid` values for sidebar page-navigation entries (F1) and actor-menu operation-invocation entries (F5) as two structured TypeScript `export const Sidebar` and `export const ActorMenu` objects in every generated `VisualElementIds.ts`.

## Impact

- **`VisualElementHelper.java`** (`judo-ui-playwright-e2e-template/src/main/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelper.java`): two new public static methods, `getSidebarNavItemsExport(Application app)` and `getActorMenuOperationsExport(Application app)`. Each recursively walks `app.navigationController.items`, filters to the appropriate predicate (`.target` set vs `.actionDefinition` set), and emits a flat camelCase-keyed `{ id, label }` table. ~80 lines combined including a shared private recursion helper. The class already carries `@TemplateHelper` (so the new methods are auto-discoverable from Handlebars).
- **`VisualElementIds.hbs`** (`judo-ui-playwright-e2e-template/src/main/resources/actor/playwright/helpers/visualElementIds/VisualElementIds.hbs`): two new lines appended after the existing `{{{getPlatformTestIdsExport}}}` line, invoking the two new methods with `application` as argument.
- **Generated `VisualElementIds.ts`** in every actor: two new top-level `export const Sidebar = { navItems: { ... } };` and `export const ActorMenu = { operations: { ... } };` blocks at the end of the file (after `PlatformTestIds`). Existing per-PageContainer exports unchanged.
- **`VisualElementHelperTest.java`**: a new nested test class `NavigationCatalogueTest` (or two `@Test` methods directly — see tasks.md) covering: (a) `.target` items appear in `Sidebar.navItems` only, (b) `.actionDefinition` items appear in `ActorMenu.operations` only, (c) recursive descent into nested `items[]` flattens correctly, (d) empty `navigationController` produces empty namespaces (`{ navItems: {} }` / `{ operations: {} }`), not absent exports.
- **Integration test** (`judo-ui-playwright-e2e-template-itest`, via `./mvnw clean install`): the generated `ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts` must still pass `pnpm install` (TypeScript validity). The new blocks are plain TypeScript with no imports.
- **Downstream consumer (`BlackBeltTechnology/judo-tatami-tests`)**: no source change required for this artifact. After both the paired DOM-side change AND this catalogue-side change ship, that repo bumps its `<judo-ui-e2e-template-version>` AND `<judo-ui-react-template-version>` together, runs `./regenerate-project.sh`, then back-passes label-based F1/F5 spec sites to `getByTestId(Sidebar.navItems.<entity>.id)` and `getByTestId(ActorMenu.operations.<opName>.id)`. **~250 conversion sites** become available with this paired pair of changes.

## Cross-reference

This change is the **catalogue-side half of a Class II paired change**. The DOM-side counterpart lives in the sibling repo at:

> `judo-ui-react-template/openspec/changes/testid-sidebar-and-actor-menu/`

Ship order: DOM-side first (so the DOM testids exist when the catalogue advertises them); this catalogue-side change immediately after. Both must reach the same downstream consumer (`judo-tatami-tests`) before any F1/F5 spec back-pass begins.
