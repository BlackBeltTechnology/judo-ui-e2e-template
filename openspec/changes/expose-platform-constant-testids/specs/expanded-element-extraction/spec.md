## MODIFIED Requirements

### Requirement: Tab elements emit tab wrapper IDs

The generator SHALL emit each Tab's container element as a branch node. Each tab node SHALL include a `tab` property with the value `{tabXmiId}-tab`, where `{tabXmiId}` is the XMI ID of the outer `Tab` model element (`Tab` instance from `TabController.getTabs()`), NOT the XMI ID of the inner `VisualElement` returned by `Tab.getElement()`. This matches the React template's `ModeledTabs.tsx.hbs` pattern, where `data-testid={\`${c.id}-tab\`}` is interpolated from `c.id`, and `c.id` is sourced from `containers/widget-fragments/tabcontroller.hbs:25` (`id: '{{ getXMIID tab }}'`) — i.e. the outer Tab.

#### Scenario: TabController with two tabs

- **WHEN** a TabController has tabs whose outer `Tab` elements have XMI IDs `"God/.../Tab1"` and `"God/.../Tab2"`, and the inner elements (`Tab.getElement()`) are Groups whose own XMI IDs are different (e.g. `"God/.../Group1"` / `"God/.../Group2"`)
- **THEN** the generated object SHALL include branch nodes whose names come from the inner Groups (per existing `visualElementName` logic, e.g. `details`, `relations`), each with a `tab` property: `"God/.../Tab1-tab"` and `"God/.../Tab2-tab"` respectively, plus their nested content children
- **AND** the `_id` of each branch node SHALL be the inner Group's XMI ID (`"God/.../Group1"` / `"God/.../Group2"`) — i.e. only the `-tab` suffix uses the outer Tab's XMI ID; the rest of the branch (`_id`, `_label`, nested children) continues to be sourced from the inner VisualElement

#### Scenario: `-tab` suffix is interpolated from the outer Tab element's XMI ID, NOT from the inner VisualElement's XMI ID

- **GIVEN** a TabController whose first Tab has XMI ID `"X/.../OuterTab1"` and whose `Tab.getElement()` returns a Group with XMI ID `"X/.../InnerGroup1"`
- **WHEN** the generator runs
- **THEN** the generated branch node for this tab SHALL contain `tab: "X/.../OuterTab1-tab"`
- **AND** SHALL NOT contain `"X/.../InnerGroup1-tab"`
- **NOTE** — this matches the React template's `ModeledTabs.tsx.hbs` pattern where `data-testid={\`${c.id}-tab\`}` is interpolated from `c.id`, and `c.id` comes from `getXMIID tab` (the outer Tab) per `containers/widget-fragments/tabcontroller.hbs:25`. Before this clarification, the generator was buggy and used the inner VisualElement's XMI ID for the `-tab` suffix, causing every `getByTestId(<view>.tabBar.<group>.tab)` in downstream specs to fail with "no element found" (audit finding F4 in `/home/balazs/Asztal/prompts/reports/canonize-e2e-locators-to-testid.md`).
