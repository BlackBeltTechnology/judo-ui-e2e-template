# Stack

## Languages
- **Java 21** — Template helpers and generator plugin code
- **Handlebars (.hbs)** — Code generation templates that produce TypeScript output
- **TypeScript** — Generated output (Playwright E2E test scaffolding)

## Runtime & Build
- **Maven** (3.8.3+) — Build system, multi-module reactor
- **Maven Wrapper** (`mvnw`) — Ensures consistent Maven version
- **OSGi** — Template module packaged as an OSGi bundle via `maven-bundle-plugin`
- **Node.js 18.14.2** / **pnpm 8.3.1** — Used in itest module for generated code dependency installation

## Frameworks & Libraries

### Java Dependencies
| Dependency | Version | Purpose |
|---|---|---|
| `judo-meta-ui` (hu.blackbelt.judo.meta) | 1.1.0.* (develop) | UI metamodel — defines `Application`, `PageContainer`, `VisualElement`, etc. |
| `judo-generator-commons` | 1.0.0.* (develop) | Generator infrastructure, `@TemplateHelper` annotation, `StringHelper` |
| `judo-ui-typescript-rest-commons` | 1.0.0.* (develop) | Shared TypeScript/REST utilities (e.g., `UiCommonsHelper.restParamName`) |
| `judo-ui-react` | 1.0.0.* (develop) | React template utilities (e.g., `UiTableHelper`) |
| Lombok | 1.18.34 | `@Log` annotation for logging |
| Spring Expression | 5.0.0.RELEASE | SpEL for template path expressions |
| Eclipse EMF (ecore-xmi) | 2.2.3 | XMI resource handling, `getXMIID()` for element IDs |
| Logback | 1.5.12 | Logging (provided scope) |

### Generated Output Dependencies
| Dependency | Version | Purpose |
|---|---|---|
| `@playwright/test` | ^1.48.2 | Playwright test framework |
| `@types/node` | ^20.11.5 | Node.js type definitions |
| `dotenv` | ^16.3.1 | Environment variable loading |
| `@faker-js/faker` | ^8.4.0 | Test data generation |

## Configuration
- **`playwright-e2e.yaml`** — Template registry defining which `.hbs` files produce which output files
- **`.env`** — Runtime config for generated tests (`APP_URL`)
- **`pom.xml` properties** — Version management via `${revision}` CI-friendly versioning, flatten-maven-plugin
- **Profiles**: `sign-artifacts`, `release-dummy`, `release-judong`, `generate-github-asciidoc-diagrams`, `update-source-code-license`

## Code Quality
- JaCoCo for coverage
- SonarQube integration (`sonar-maven-plugin`)
- License headers via `license-maven-plugin` (EPL-2.0)
