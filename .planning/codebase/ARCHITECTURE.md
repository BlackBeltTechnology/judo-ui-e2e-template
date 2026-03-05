# Architecture

## Pattern: Code Generator (Template-based)
This project is a **Handlebars-based code generator** that produces Playwright E2E test scaffolding from a JUDO UI metamodel. It follows the JUDO generator architecture where:

1. A UI model (`.model` file) describes the application's pages, elements, and actions
2. Java `@TemplateHelper` classes provide helper functions accessible from Handlebars templates
3. A YAML descriptor (`playwright-e2e.yaml`) maps templates to output file paths
4. The `judo-ui-generator-maven-plugin` orchestrates execution

## Layers

### Layer 1: Java Template Helpers
Location: `judo-ui-playwright-e2e-template/src/main/java/hu/blackbelt/judo/ui/generator/playwright/`

| File | Purpose |
|---|---|
| `PlaywrightGeneralHelper.java` | Application-level helpers: env names, path names, test names, actor URLs |
| `VisualElementHelper.java` | Visual element tree traversal, filtered tree building, TypeScript object export generation |

**Key pattern**: `VisualElementHelper.getTsObjectExport(PageContainer)` builds a filtered tree (excluding `Flex` elements) and generates TypeScript const exports with `_id`, `_label` properties containing XMI IDs.

### Layer 2: Handlebars Templates
Location: `judo-ui-playwright-e2e-template/src/main/resources/actor/playwright/`

Templates generate a complete Playwright project per actor:
- `playwright.config.ts.hbs` — Playwright configuration with dynamic `baseURL`
- `helpers/ApiHelper.ts.hbs` — API interaction helper with dynamic actor API regex
- `helpers/TableHelper.ts.hbs` — Table row/cell/sort helpers (static, no Handlebars expressions)
- `helpers/utils.ts.hbs` — Comprehensive test utility library (filters, assertions, form filling, navigation)
- `helpers/visualElementIds/VisualElementIds.hbs` — Generated per-page element ID constants
- `package.json.hbs` — Package manifest with fragment includes
- `env.hbs` — Environment configuration
- Fragment templates (`.fragment.hbs`) — Composable pieces included via `{{> partial}}` syntax

### Layer 3: Template Registry
Location: `judo-ui-playwright-e2e-template/src/main/resources/playwright-e2e.yaml`

Maps each template to its output path using `pathExpression` (SpEL). All paths are prefixed with `playwright/`.

### Layer 4: Integration Tests
Location: `judo-ui-playwright-e2e-template-itest/`

Validates generation against a real model (`ActionGroupTest-ui.model`). Runs the generator plugin, installs pnpm dependencies on the generated output.

## Data Flow
```
UI Model (.model)
    ↓
judo-ui-generator-maven-plugin (reads model, scans @TemplateHelper classes)
    ↓
Template Helpers (Java) — traverse model, compute names/IDs/paths
    ↓
Handlebars Engine — renders .hbs templates using helper outputs
    ↓
Generated Playwright project (TypeScript)
    ├── playwright.config.ts
    ├── package.json
    ├── .env
    ├── helpers/
    │   ├── ApiHelper.ts
    │   ├── TableHelper.ts
    │   ├── utils.ts
    │   └── visualElementIds/VisualElementIds.ts
    └── tests/ (empty scaffold with .gitkeep)
```

## Entry Points
- **Maven build**: `mvnw install` — compiles helpers, packages OSGi bundle, runs itest generation
- **Template entry**: `playwright-e2e.yaml` — declares all templates and their output paths
- **itest entry**: `ActionGroupTest/action_group_test__god/pom.xml` — configures generator plugin with model + actor
