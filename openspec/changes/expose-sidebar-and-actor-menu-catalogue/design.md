## Context

### The DOM-side render path

Every actor's drawer renders one `<ListItemButton>` per leaf navigation item via `actor/src/layout/Drawer/DrawerContent/Navigation/NavItem.tsx.hbs`:

- **Line 100** — the `<Tooltip>`-wrapped variant (used when the drawer is in `miniDrawer` mode, level ≤ 1).
- **Line 131** — the bare variant (used when the drawer is expanded).

Both branches will, after the paired DOM-side change ships, carry `data-testid={item.id}` where `item.id` is the navigation item's XMI ID with `@` characters stripped — set by the React template's nav-tree builder as `getXMIID(navigationItem).replaceAll("@", "")`. The `@`-strip exists because XMI IDs sometimes contain `@` (depending on the EMF resource's URI scheme), and `@` is not a safe character inside an HTML attribute selector (`getByTestId` then `[data-testid="..."]` works, but downstream CSS-selector composition does not).

Group containers (navigation items whose `items[]` is non-empty) render as `<Collapse>` wrappers, NOT as `<ListItemButton>`. They have no `data-testid` and are not catalogue-exposable. Only their **leaf** descendants emit testids.

### Two predicates partition the leaf set

Every leaf navigation item satisfies exactly one of:

| Predicate | Audience | Click effect |
|---|---|---|
| `item.target instanceof PageDefinition` (i.e. `.target` set, non-null) | F1: sidebar specs | Routes the user to a `<View>` page |
| `item.actionDefinition != null` | F5: actor-menu specs | Invokes a backend operation, no route change |

The predicates are mutually exclusive (model invariant in `judo-meta-ui`): a leaf either navigates OR operates, never both. Group containers have neither set.

### Why expose as two separate top-level exports

Spec authors writing F1 specs (page navigation) and F5 specs (operation invocation) have **structurally different test patterns**:

- F1: click → wait for route → assert page header. Locator anchor: a fixed entity name (`Order`, `Customer`, `Dashboard`).
- F5: click → wait for backend response → assert side effect (toast, refreshed table). Locator anchor: a fixed operation name (`refreshAll`, `syncStock`).

A merged `Sidebar.{navItems, operations}` would force spec authors to mentally categorise each entry — and worse, would put two semantically-distinct domains under one import name. Splitting into `Sidebar` and `ActorMenu` mirrors the existing per-PageContainer / `PlatformTestIds` precedent (one top-level export per audience) and makes the click-effect distinction visible at the import site:

```ts
import { Sidebar, ActorMenu } from '../helpers/visualElementIds/VisualElementIds';
// ...
await page.getByTestId(Sidebar.navItems.dashboard.id).click();       // navigates
await page.getByTestId(ActorMenu.operations.refreshAll.id).click();  // invokes
```

## Goals / Non-Goals

**Goals:**
- Every leaf navigation item in `Application.navigationController.items` (recursively flattened) appears as either a `Sidebar.navItems.<key>` leaf or an `ActorMenu.operations.<key>` leaf in every actor's `VisualElementIds.ts`.
- The split between `Sidebar` and `ActorMenu` reflects the model-level distinction between `.target`-bearing (page-nav) and `.actionDefinition`-bearing (operation-invoke) items — no overlap, no merged third namespace.
- Spec authors can import `Sidebar` and `ActorMenu` unconditionally — even on actors with empty navigation, the exports exist with empty inner namespaces.
- The integration test (`./mvnw clean install` → `pnpm install`) continues to pass.

**Non-Goals:**
- **No React-template changes.** Those live in the paired Class II change `judo-ui-react-template/openspec/changes/testid-sidebar-and-actor-menu/`. This change assumes that change has shipped (or is shipping in lock-step).
- **No exposure of group containers.** Group nodes have no DOM testid; exposing them as catalogue entries would lie about the rendered DOM.
- **No `tooltip` / `icon` / `route` properties on leaves.** Existing leaf convention is `{ id, label }`; spec authors interact with testid only.
- **No collision-resolution policy if two leaves derive the same camelCase key.** Two items whose target pages share a name (e.g. two different relation targets both displayed as `Order`) would produce a key collision. This is a model-author problem caught by the existing `visualElementName(...)` duplicate-resolution logic (which already handles duplicates inside per-PageContainer trees); the same helper SHALL be reused here. See D2 below.
- **No F3 / F6 / F9 / F10 / F13 / F14 / F15 work.** Those have separate changes.

## Decisions

### D1: Two top-level exports `Sidebar` and `ActorMenu`, not one merged

**Decision**: Emit `export const Sidebar = { navItems: { ... } };` and `export const ActorMenu = { operations: { ... } };` as two distinct top-level identifiers.

**Rationale**: See Context §"Why expose as two separate top-level exports". The split mirrors the audit's F1-vs-F5 partition, which itself reflects the model's `.target`-vs-`.actionDefinition` partition. Spec authors who only need sidebar locators import `Sidebar`; those who only need actor-menu locators import `ActorMenu`. The verbose-but-unambiguous pattern matches `PlatformTestIds` (one top-level export covering a coherent platform-internal audience).

**Alternatives considered**:
- Merged `Sidebar.{navItems, operations}`. Rejected — overloads the `Sidebar` name with two semantically-distinct domains. Naming `Sidebar` for both is misleading because the operation-invoke entries are not page-nav entries; the user-visible affordance happens to be in the same drawer, but the test pattern is different.
- Three exports `Sidebar`, `ActorMenu`, `Navigation` (last one being a merged view). Rejected — three exports for the same source data is over-engineering; spec authors who want a merged view can `import { Sidebar, ActorMenu } from ...` and `Object.assign({}, Sidebar.navItems, ActorMenu.operations)` themselves.
- Per-leaf-type top-level exports (`SidebarNavItems`, `ActorMenuOperations` — no nested `navItems` / `operations` key). Rejected — the nested key matches the existing per-PageContainer pattern (`<View>.fields.foo`, `<View>.actions.bar`) and leaves room to add future sub-namespaces (e.g. `Sidebar.groupHeaders` if group titles ever gain testids).

### D2: Keys use `visualElementName(...)` from existing helpers

**Decision**: Leaf keys under `Sidebar.navItems` and `ActorMenu.operations` SHALL be produced by the existing `visualElementName(...)` helper (same one used to derive per-PageContainer top-level export keys today).

**Rationale**: Consistency with the rest of the catalogue. Spec authors already know that `<Entity>` page exports are keyed by the camelCase entity name; using the same helper for navigation leaves means the navigation leaf key for "the Order page" matches the per-PageContainer export key for that page. Duplicate-name resolution (the helper's existing `_2` / `_3` suffix logic) carries over automatically.

**Alternatives considered**:
- Raw XMI ID as key. Rejected — XMI IDs are opaque (`Actor/(esm/_xxx)/NavItem`) and spec authors cannot guess them.
- `i18n` translation key as key. Rejected — translation keys are dotted paths (`menuTree.dashboard`) which are not valid JavaScript identifiers; quoting them every time at the spec call site is noisy.
- Pure-`.target`-PageDefinition-name (for `Sidebar`) and pure-`.actionDefinition`-name (for `ActorMenu`). Rejected — using two different keying conventions for the two exports doubles the surprise surface; one helper (`visualElementName`) used in both keeps the rule predictable.

### D3: Empty `navigationController` still emits `{ navItems: {} }` / `{ operations: {} }`

**Decision**: If `app.navigationController` is null OR `app.navigationController.items` is empty OR no leaf matches the predicate, the helper SHALL still emit the export with an empty inner table: `export const Sidebar = { navItems: {} };`.

**Rationale**: Spec authors writing F1/F5 helpers want to `import { Sidebar } from '...'` once at the top of a shared utility file and use it across many actors. If the import is sometimes absent (because some actors have empty navigation), the import line silently becomes `undefined` and downstream `.navItems.foo.id` accesses crash at runtime with a confusing TypeError. Emitting the empty namespace makes the import safe regardless.

The cost is two lines of empty-namespace output per actor in pathological cases — negligible.

**Alternatives considered**:
- Skip the export entirely if empty. Rejected — see rationale above; the silent-`undefined` failure mode is worse than two harmless lines.
- Emit a sentinel `null` / placeholder leaf. Rejected — TypeScript object-literal members are not optional in this catalogue convention; introducing a sentinel breaks the `{ id, label }` leaf shape.

### D4: F1 vs F5 split — naming `Sidebar` and `ActorMenu`

**Decision**: The two top-level exports are named `Sidebar` (for F1, page-nav) and `ActorMenu` (for F5, operation-invoke).

**Rationale**: `Sidebar` matches the physical drawer surface that users see — the React template's `Drawer/DrawerContent/Navigation/NavItem.tsx.hbs` renders these in the left sidebar. `ActorMenu` is the historical operator-facing name for the actor-level operation list (the "actor menu" terminology predates the React template's drawer redesign; the operations originally lived in a separate menu component before being merged into the drawer overflow). Using `ActorMenu` for the operations export preserves the operator-internal vocabulary that downstream audit reports and JIRA tickets already use ("actor menu operations").

**Naming-collision risk** (called out by the change brief): `Sidebar` and `ActorMenu` are new top-level TypeScript identifiers. A `PageContainer` model element named `Sidebar` or `ActorMenu` would collide with these new exports. **Verification step**: grep generated `VisualElementIds.ts` files in `judo-ui-playwright-e2e-template-itest/`'s post-generation outputs for existing `export const Sidebar =` or `export const ActorMenu =` lines.

```bash
cd /home/balazs/judo-ng/template/judo-ui-e2e-template/judo-ui-playwright-e2e-template-itest && \
  find . -name "VisualElementIds.ts" -exec grep -l "^export const \(Sidebar\|ActorMenu\) " {} \;
```

Expected output: empty. If non-empty, the colliding actor needs renaming OR the new export names need bikeshedding (`AppSidebar` / `AppActorMenu`?) before this change ships. The implementing agent SHALL re-run this grep at task §1 of `tasks.md`.

**Alternatives considered**:
- `Navigation` + `Operations`. Rejected — `Operations` is too generic (it could plausibly mean per-View action operations, page-level operations, etc.); `ActorMenu` is specific to the actor-level menu surface.
- `DrawerNav` + `DrawerOps`. Rejected — leaks the React-template's component name (`Drawer`) into the catalogue; the catalogue is supposed to be a stable contract that survives DOM-component renames.

### D5: `id` value carries the `@`-strip

**Decision**: The `id` leaf value SHALL be `getXMIID(navigationItem).replaceAll("@", "")` — matching the DOM-side derivation in the React template's nav-tree builder.

**Rationale**: The catalogue value MUST be byte-identical to the DOM `data-testid` value, otherwise `getByTestId(catalogue.id)` fails. The `@`-strip exists DOM-side because `@` is not safe inside an HTML attribute selector; the catalogue mirrors that transformation.

**Anti-drift**: a unit test SHALL feed a mock navigation item whose XMI ID contains `@` and assert the emitted `id` value has the `@` stripped. If the React template ever changes its derivation rule (e.g. to also strip `/`), this test fails and the catalogue must be updated in lock-step.

### D6: Implementation in `VisualElementHelper.java`

**Decision**: Two new public static methods on the existing `VisualElementHelper` class:

```java
public static String getSidebarNavItemsExport(Application app);
public static String getActorMenuOperationsExport(Application app);
```

Both take the `Application` model element (matching the existing `sortedPageContainers(Application)` signature) and return the rendered TypeScript block as a `String`. A shared private recursion helper `collectNavLeaves(List<NavigationItem>, Predicate<NavigationItem>, List<NavigationItem> out)` walks the tree once per export (two walks total per actor — cheap, and keeps the two exports independently testable).

**Rationale**: Same single-class single-responsibility argument as `getPlatformTestIdsExport()` — co-locating with the existing model-traversal helpers keeps the "where is `VisualElementIds.ts` generated" question one-stop. The class already has `@TemplateHelper`, so the new methods are auto-discoverable.

**Alternatives considered**:
- New helper class `NavigationCatalogueHelper`. Rejected — adds a new file for ~80 lines of logic that share idioms (`getXMIID`, `visualElementName`) with the existing helper. Refactoring out is cheap if the scope ever grows.
- Single combined method `getNavigationCataloguesExport(Application)` returning both blocks. Rejected — couples the two exports; if a future change only touches `Sidebar`, the test surface for `ActorMenu` is dragged in unnecessarily.

## Risks

| Risk | Mitigation |
|---|---|
| `Sidebar` / `ActorMenu` collides with an existing PageContainer name in some actor model. | Pre-flight grep in tasks §1 against all itest fixtures. If any collision found, halt and operator-decides rename path before proceeding. |
| `visualElementName(...)` produces duplicate keys across navigation leaves (e.g. two leaves both keyed `order`). | Reuse the existing duplicate-suffix logic from per-PageContainer key handling; same `_2`/`_3` resolution. Unit test SHALL cover the two-leaves-same-name case. |
| The paired DOM-side change in `judo-ui-react-template` ships LATER than this catalogue-side change (or never ships). | The catalogue's leaf `id` values would not match any DOM `data-testid`. Mitigation: this change MUST NOT be shipped to downstream consumers before the DOM-side change. Operator-managed ship order, enforced by the cross-reference in proposal.md. |
| The paired DOM-side change uses a DIFFERENT derivation than `getXMIID(navItem).replaceAll("@", "")` (e.g. omits the `@`-strip, or adds a different transformation). | The unit test in this repo asserts the `@`-strip explicitly; the DOM-side change has its own equivalent assertion. If they diverge, BOTH tests pass individually but downstream `getByTestId` fails. Mitigation: the cross-reference in proposal.md names the exact derivation rule; both repos' implementing agents follow that rule verbatim. |
| Empty-navigation actors: emitting `{ navItems: {} }` is a one-time call, but if `navigationController` itself is `null`, the helper must not NPE. | `getSidebarNavItemsExport` and `getActorMenuOperationsExport` SHALL null-check `app.getNavigationController()` and treat null as empty. Unit test covers this. |
| Future navigation features (e.g. a third predicate, like external-URL items) are added to the model. | The two-export split tolerates this: a third predicate becomes a third export (e.g. `ExternalLinks.urls`). The existing exports remain stable. |
