# JUDO UI Playwright E2E Template Generator

The goal of this project is to generate Playwright E2E tests for JUDO React frontends, increasing developer productivity and reducing errors by auto-scaffolding a complete test project from a UI model.

## Generate E2E Testing Project

This generator provides templates to the `judo-ui-generator-maven-plugin`. To use it, add the following plugin configuration to your consuming project's `pom.xml`:

```xml
<plugin>
    <groupId>hu.blackbelt.judo.meta</groupId>
    <artifactId>judo-ui-generator-maven-plugin</artifactId>
    <version>${judo-meta-ui-version}</version> <!-- Provide valid value -->
    <executions>
        <execution>
            <id>execute-ui-2e2-template-generation</id>
            <phase>generate-sources</phase>
            <goals>
                <goal>generate</goal>
            </goals>
            <configuration>
                <uris>
                    <uri>mvn:hu.blackbelt.judo.generator:judo-ui-e2e-playwright:${revision}</uri>
                </uris>
                <type>playwright-e2e</type>
                <scanPackages>
                    hu.blackbelt.judo.generator.commons,
                    hu.blackbelt.judo.ui.generator.react,
                    hu.blackbelt.judo.ui.generator.typescript.rest.commons,
                    hu.blackbelt.judo.ui.generator.playwright
                </scanPackages>
                <applications>
                    ${actor-fq-name} <!-- Provide valid value -->
                </applications>
                <ui>${ui-model}</ui> <!-- Provide valid value -->
                <destination>${generation-target}</destination> <!-- Provide valid value -->
            </configuration>
        </execution>
    </executions>
    <dependencies>
        <dependency>
            <groupId>hu.blackbelt.judo.meta</groupId>
            <artifactId>hu.blackbelt.judo.meta.ui.model</artifactId>
            <version>${judo-meta-ui-version}</version>
        </dependency>
        <dependency>
            <groupId>hu.blackbelt.judo.generator</groupId>
            <artifactId>judo-ui-typescript-rest-commons</artifactId>
            <version>${judo-ui-typescript-rest-template-version}</version>
        </dependency>
        <dependency>
            <groupId>hu.blackbelt.judo.generator</groupId>
            <artifactId>judo-ui-react</artifactId>
            <version>${judo-ui-react-template-version}</version>
        </dependency>
        <dependency>
            <groupId>hu.blackbelt.judo.generator</groupId>
            <artifactId>judo-ui-playwright-e2e-template</artifactId>
            <version>${revision}</version>
        </dependency>
    </dependencies>
</plugin>
```

The generation bootstraps a complete Playwright project under the `destination` directory.

## Generated Project Structure

```mermaid
graph TD
    subgraph "Generated playwright/ directory"
        Config["playwright.config.ts<br/><i>Chromium, 4min timeout, HTML reporter</i>"]
        Env[".env<br/><i>APP_URL=http://localhost:8181</i>"]
        Pkg["package.json<br/><i>Playwright + dotenv dependencies</i>"]
        Lock["pnpm-lock.yaml"]
        Tests["tests/<br/><i>Empty — user writes tests here</i>"]

        subgraph "helpers/"
            API["ApiHelper.ts<br/><i>API response waiting & validation</i>"]
            Table["TableHelper.ts<br/><i>Table interaction utilities</i>"]
            Utils["utils.ts<br/><i>General test utilities</i>"]
            VE["visualElementIds/VisualElementIds.ts<br/><i>Auto-generated element ID map</i>"]
        end
    end
```

### Key Generated Files

| File | Description |
|------|-------------|
| `playwright.config.ts` | Configures Chromium browser, 4-minute test timeout, 10-second action timeout, 2 workers on CI (unlimited locally), HTML reporter, trace collection on first retry |
| `.env` | Sets `APP_URL` — the base URL of the application under test (default: `http://localhost:8181`) |
| `helpers/ApiHelper.ts` | Provides `triggerAndWait()` to click a locator and wait for the matching API response, plus `gotoWithWait()` for navigation with network idle |
| `helpers/TableHelper.ts` | Utilities for interacting with data tables in tests |
| `helpers/utils.ts` | General-purpose test utility functions |
| `helpers/visualElementIds/VisualElementIds.ts` | Auto-generated from the UI model — exports TypeScript objects where each `PageContainer` becomes a const with nested properties mapping element names to XMI IDs |

### VisualElementIds Generation

The `VisualElementHelper.getTsObjectExport()` method traverses each `PageContainer`'s visual element tree, filtering out layout-only `Flex` nodes, and produces a TypeScript export like:

```typescript
export const MyPageContainer = {
  _id: "xmi-id-of-container",
  _label: "My Page",
  someButton: {
    id: "xmi-id-of-button",
    label: "Click Me"
  },
  dataTable: {
    _id: "xmi-id-of-table",
    _label: "Results",
    nameColumn: {
      id: "xmi-id-of-column",
      label: "Name"
    }
  }
};
```

The same generated file exposes `NavigationItems`, built from the application's
`NavigationController`. Each item keeps its UI-model XMI ID as an opaque `id`,
so tests can pass it to the canonical navigation test-ID helper without using a
translated menu label. Nested navigation items are preserved under `items`.

Leaf elements get `id`/`label` properties; container elements get `_id`/`_label` (prefixed with underscore) plus nested children. When two sibling elements share the same short name, the generator expands to the fully qualified name to avoid collisions.

Button leaves also expose their model `actionType`. Locator adapters can pass
that value to the shared test-ID contract instead of duplicating action-type
knowledge in each Playwright spec.

## Writing E2E Tests

E2E tests go under the `playwright/tests/` directory. Use the generated helpers:

```typescript
import { test, expect } from '@playwright/test';
import { ApiHelper } from '../helpers/ApiHelper';
import { MyPageContainer } from '../helpers/visualElementIds/VisualElementIds';

const api = new ApiHelper();

test('example test', async ({ page }) => {
  await api.gotoWithWait(page, process.env.APP_URL);
  // Use generated element IDs to locate UI components
  const button = page.locator(`[data-id="${MyPageContainer.someButton.id}"]`);
  await api.triggerAndWait(page, button);
});
```

## Running Tests

From the root of the generated JUDO fullstack project (`pnpmw` runs the project's pinned Node and pnpm):

```bash
./pnpmw -C <path to the playwright module> install                 # Install dependencies
./pnpmw -C <path to the playwright module> exec playwright test       # Run all tests
./pnpmw -C <path to the playwright module> exec playwright test --ui  # Interactive UI mode
```
