## Definition of Done

- `./mvnw clean install` from the repo root exits green with all six reactor modules SUCCESS.
- The new unit tests `VisualElementHelperTest#sidebarNavItemsExport` and `VisualElementHelperTest#actorMenuOperationsExport` pass; before the implementation lands they MUST fail (TDD red).
- The generated `VisualElementIds.ts` in `judo-ui-playwright-e2e-template-itest/ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts` contains two new top-level exports: `export const Sidebar = { navItems: { ... } };` and `export const ActorMenu = { operations: { ... } };`, both placed AFTER the existing `PlatformTestIds` block.
- Both new exports are emitted even on actors whose `navigationController` is null OR has no matching leaves — in that case the inner namespace is an empty `{}`.
- The generated TypeScript is valid — the itest's `pnpm install` step (run as part of `clean install`) does not fail with TS parse errors.
- No existing `VisualElementHelperTest` test regresses; no existing per-PageContainer export changes byte-for-byte.
- The paired DOM-side change `judo-ui-react-template/openspec/changes/testid-sidebar-and-actor-menu/` exists OR is being authored concurrently — this change MUST NOT be merged into the downstream consumer before the DOM-side change ships.
- Commit message: `JNG-6391 expose Sidebar.navItems and ActorMenu.operations catalogue exports (F1 + F5)`.

## 1. Pre-flight: collision check

- [ ] 1.1 Verify no existing `PageContainer` model element in any itest fixture is named `Sidebar` or `ActorMenu` (which would collide with the new top-level exports). Run:
  ```bash
  cd /home/balazs/judo-ng/template/judo-ui-e2e-template/judo-ui-playwright-e2e-template-itest && \
    find . -name "VisualElementIds.ts" -exec grep -Hn "^export const \(Sidebar\|ActorMenu\) " {} \;
  ```
  Expected output: empty. If any match is found, halt — operator must rename the colliding model element OR rebrand the new exports (e.g. `AppSidebar` / `AppActorMenu`) before proceeding.
- [ ] 1.2 Verify the paired DOM-side change `judo-ui-react-template/openspec/changes/testid-sidebar-and-actor-menu/` exists (or has a confirmed parallel author). This change's spec assumes the DOM-side derivation rule is `data-testid={getXMIID(navItem).replaceAll("@", "")}` on the two `<ListItemButton>` render sites in `actor/src/layout/Drawer/DrawerContent/Navigation/NavItem.tsx.hbs:100,131`. Confirm the DOM-side change agrees on this rule before implementing the unit tests in §4.
- [ ] 1.3 Read `design.md` §D2 + §D5 to internalise the keying convention (`visualElementName(...)`) and the `@`-strip rule.

## 2. TDD red — failing tests

- [ ] 2.1 In `judo-ui-playwright-e2e-template/src/test/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelperTest.java`, add a new `@Nested class NavigationCatalogueTest` (mirror the existing nested-class pattern).
- [ ] 2.2 Add `@Test void sidebarNavItemsExport()` that:
  - Constructs a mock `Application` with a `NavigationController` whose `items` contains two leaves: one with `.target` set to a mock `PageDefinition` named `Dashboard` (XMI ID `"App/@nav/_dashItem"`, label `"Dashboard"`), one with `.actionDefinition` set (no `.target`).
  - Calls `VisualElementHelper.getSidebarNavItemsExport(app)`.
  - Asserts the result:
    - starts with `export const Sidebar = {` and ends with `};`
    - contains `navItems: {`
    - contains `dashboard: { id: "App/nav/_dashItem", label: "Dashboard" }` (the `@`-strip is applied to the XMI ID)
    - does NOT contain any reference to the `.actionDefinition` leaf (it belongs to `ActorMenu`, not `Sidebar`)
- [ ] 2.3 Add `@Test void actorMenuOperationsExport()` that:
  - Reuses the same mock `Application` from §2.2 (or constructs a parallel one).
  - Calls `VisualElementHelper.getActorMenuOperationsExport(app)`.
  - Asserts the result:
    - starts with `export const ActorMenu = {` and ends with `};`
    - contains `operations: {`
    - contains a leaf for the `.actionDefinition`-bearing item with `@`-stripped XMI ID
    - does NOT contain any reference to the `.target`-bearing leaf
- [ ] 2.4 Add `@Test void recursiveDescentIntoGroupContainers()`:
  - Constructs a mock `Application` whose `navigationController.items[0]` is a group container (`.target == null`, `.actionDefinition == null`, `items[]` non-empty) holding two leaves: one `.target`-bearing (`adminUsers`), one `.actionDefinition`-bearing (`refreshAll`).
  - Calls both new export methods.
  - Asserts the leaves appear flattened at the top of `Sidebar.navItems` / `ActorMenu.operations` respectively — NOT nested under any group-named sub-object.
  - Asserts the group-container item itself does NOT appear as a leaf in either export.
- [ ] 2.5 Add `@Test void emptyNavigationProducesEmptyNamespaces()`:
  - Case A: `Application` with `navigationController == null`. Both methods SHALL return `export const Sidebar = { navItems: {} };` and `export const ActorMenu = { operations: {} };` respectively (not absent, not `null`).
  - Case B: `Application` with `navigationController.items` empty. Same outputs.
  - Case C: `Application` with items present but NONE matching the `.target` predicate. `getSidebarNavItemsExport` SHALL emit empty `navItems`; `getActorMenuOperationsExport` SHALL emit the action items.
- [ ] 2.6 Run `./mvnw test -pl judo-ui-playwright-e2e-template`. Confirm all four new tests FAIL (red). Capture the failure mode.

## 3. Implementation

- [ ] 3.1 In `judo-ui-playwright-e2e-template/src/main/java/hu/blackbelt/judo/ui/generator/playwright/VisualElementHelper.java`, add two new public static methods:
  ```java
  public static String getSidebarNavItemsExport(Application app);
  public static String getActorMenuOperationsExport(Application app);
  ```
  Both take the `Application` model element and return the rendered TypeScript block as a `String`.
- [ ] 3.2 Add a shared private helper:
  ```java
  private static void collectNavLeaves(
      List<NavigationItem> items,
      java.util.function.Predicate<NavigationItem> match,
      List<NavigationItem> out);
  ```
  Recursively descends into `item.getItems()` whenever non-empty. Adds `item` to `out` only when `match.test(item)` is true. Group containers are descended-into but not added.
- [ ] 3.3 For `getSidebarNavItemsExport`, use the predicate `item -> item.getTarget() != null`. For `getActorMenuOperationsExport`, use `item -> item.getActionDefinition() != null`. The predicates are mutually exclusive by model invariant.
- [ ] 3.4 Each method SHALL:
  - Null-check `app.getNavigationController()` — if null, emit the empty-namespace export.
  - Build the leaf list via `collectNavLeaves(...)`.
  - Emit `export const Sidebar = { navItems: {` / `export const ActorMenu = { operations: {`, then one indented `<key>: { id: "<xmiId-@-stripped>", label: "<i18n-default>" },` line per leaf, then closing `} };`.
  - Use `visualElementName(...)` (existing helper in this class) for the leaf key. Duplicate keys SHALL be resolved by the same `_2`/`_3` suffix logic used elsewhere in the class for per-PageContainer key disambiguation.
  - Apply `getXMIID(item).replaceAll("@", "")` for the `id` value — matching the DOM-side derivation in `NavItem.tsx.hbs`.
- [ ] 3.5 The methods SHALL be discoverable from Handlebars via the existing `@TemplateHelper` annotation on the class (no new annotation needed). Confirm by reading the class declaration at the top of `VisualElementHelper.java`.

## 4. Wire into the Handlebars template

- [ ] 4.1 Open `judo-ui-playwright-e2e-template/src/main/resources/actor/playwright/helpers/visualElementIds/VisualElementIds.hbs`.
- [ ] 4.2 Append TWO new lines AFTER the existing `{{{getPlatformTestIdsExport}}}` line (which itself sits after the per-`PageContainer` loop's `{{/each}}`):
  ```hbs
  {{{getSidebarNavItemsExport application}}}
  {{{getActorMenuOperationsExport application}}}
  ```
  Triple braces are required to suppress Handlebars HTML-escaping (matching the existing `getTsObjectExport` and `getPlatformTestIdsExport` calls). The `application` argument is the standard top-level Application binding available to every template in this generator.
- [ ] 4.3 The final file SHALL contain (in order): the existing `{{# each (sortedPageContainers application) as |pageContainer| }}` loop, its body, its closing `{{/each}}`, the existing `{{{getPlatformTestIdsExport}}}` line, the new `{{{getSidebarNavItemsExport application}}}` line, the new `{{{getActorMenuOperationsExport application}}}` line.

## 5. TDD green

- [ ] 5.1 Re-run `./mvnw test -pl judo-ui-playwright-e2e-template`. Confirm all four new tests PASS.
- [ ] 5.2 Run the full unit test class to confirm no regression: all previously-passing tests still pass.

## 6. Spec lockdown

- [ ] 6.1 Confirm `openspec/changes/expose-sidebar-and-actor-menu-catalogue/specs/sidebar-and-actor-menu-catalogue/spec.md` exists with three ADDED Requirements (per the change brief): (1) `Sidebar.navItems` exposes `.target` items; (2) `ActorMenu.operations` exposes `.actionDefinition` items; (3) Group containers are traversed recursively.
- [ ] 6.2 Each Requirement carries 1-2 Scenarios in `GIVEN ... WHEN ... THEN ...` form. Total 4-6 scenarios across the three requirements.

## 7. Integration build

- [ ] 7.1 Run `./mvnw clean install` from the repo root. Confirm all six reactor modules report SUCCESS and `judo-ui-playwright-e2e-template-itest` does not fail during `pnpm install`.
- [ ] 7.2 Open `judo-ui-playwright-e2e-template-itest/ActionGroupTest/action_group_test__god/target/playwright/helpers/visualElementIds/VisualElementIds.ts`. Confirm:
  - Two new top-level exports appear at the end of the file (after `PlatformTestIds`): `export const Sidebar = { navItems: { ... } };` and `export const ActorMenu = { operations: { ... } };`.
  - Each leaf has the shape `<key>: { id: "<xmi-id-with-at-stripped>", label: "<text>" }`.
  - No leaf's `id` value contains an `@` character (the strip rule must have applied).
  - Items with `.target` appear ONLY in `Sidebar.navItems`; items with `.actionDefinition` appear ONLY in `ActorMenu.operations`. There is no leaf appearing in both.
  - The existing per-PageContainer exports above are unchanged from the pre-change baseline. `git diff` against pre-change HEAD to confirm (or generate before applying §3 / §4 and stash a copy).

## 8. Commit

- [ ] 8.1 `git add` only:
  - `judo-ui-playwright-e2e-template/src/main/java/.../VisualElementHelper.java`
  - `judo-ui-playwright-e2e-template/src/main/resources/actor/playwright/helpers/visualElementIds/VisualElementIds.hbs`
  - `judo-ui-playwright-e2e-template/src/test/java/.../VisualElementHelperTest.java`
  - `openspec/changes/expose-sidebar-and-actor-menu-catalogue/**`
- [ ] 8.2 Commit on the current `feature/JNG-6391_Test_Data-TestId` branch with this exact message: `JNG-6391 expose Sidebar.navItems and ActorMenu.operations catalogue exports (F1 + F5)`.
- [ ] 8.3 Do NOT modify `pom.xml`, the workflow playbook, the React-template repo, or downstream `judo-tatami-tests` in this commit.

## 9. Cross-repo handshake

- [ ] 9.1 Confirm the paired DOM-side change `judo-ui-react-template/openspec/changes/testid-sidebar-and-actor-menu/` has shipped to the same downstream consumer that will pick up this catalogue-side change. If not yet shipped, hold the version-bump in `judo-tatami-tests` until both changes are released.
- [ ] 9.2 After both changes ship, post a short note to the operator listing (a) the new import line for spec authors (`import { Sidebar, ActorMenu } from '../helpers/visualElementIds/VisualElementIds';`), (b) the F1 conversion target (~155 sites) and F5 conversion target (~95 sites), (c) the artifact versions that ship the paired changes. Operator handles the back-pass dispatch.

## 10. Out-of-scope reminders

- [ ] 10.1 Do NOT modify `judo-ui-react-template`. The DOM-side `data-testid={item.id}` emission lives in the paired Class II change; this change is purely catalogue-side.
- [ ] 10.2 Do NOT expose group-container navigation items as catalogue entries. Only `.target`-bearing and `.actionDefinition`-bearing leaves are emitted.
- [ ] 10.3 Do NOT merge `Sidebar` and `ActorMenu` into a single `Sidebar.{navItems, operations}` export. See `design.md` §D1 for rationale.
- [ ] 10.4 Do NOT omit the export when navigation is empty. The empty-namespace `{ navItems: {} }` / `{ operations: {} }` is the contract. See `design.md` §D3.
- [ ] 10.5 Do NOT include a `tooltip`, `icon`, or `route` property on leaves. Convention is `{ id, label }` only.
