# JUDO UI E2E Template - Project Documentation

## Project Overview


**Repository:** BlackBeltTechnology/judo-ui-e2e-template
**License:** Eclipse Public License 2.0 (EPL-2.0)
**Java Version:** 21
**Build System:** Maven 3.8.6 (via wrapper) with OSGi bundle packaging

1. Generates complete Playwright E2E test projects from JUDO UI models (EMF/XMI format)
2. Provides Handlebars templates that produce TypeScript test scaffolding — configuration, helpers, and auto-generated visual element identifiers
3. Contains two Java `@TemplateHelper` classes that supply naming, path-building, and UI model traversal functions to the templates
4. Integrates into the JUDO NG generator ecosystem via `judo-ui-generator-maven-plugin`
5. Packages as an OSGi bundle for plugin architecture compatibility

## Code Instructions

1. First think through the problem, read the codebase for relevant files.
2. Before you make any major changes, check in with me and I will verify the plan.
3. Please every step of the way just give me a high level explanation of what changes you made.
4. Make every task and code change you do as simple as possible. We want to avoid making any massive or complex changes. Every change should impact as little code as possible. Everything is about simplicity.
5. Maintain a documentation file that describes how the architecture of the app works inside and out.
6. Never speculate about code you have not opened. If the user references a specific file, you MUST read the file before answering. Make sure to investigate and read relevant files BEFORE answering questions about the codebase. Never make any claims about code before investigating unless you are certain of the correct answer - give grounded and hallucination-free answers.
7. For implementation use TDD (Test-Driven Development): write or update tests first to define the expected behaviour, verify they fail, then write the minimal implementation to make them pass.
8. Use DRY (Don't Repeat Yourself): extract reusable logic into separate classes, utilities, or components. If the same pattern appears in multiple places, refactor it into a shared helper.

## Directory Structure

```
judo-ui-e2e-template/
├── judo-ui-playwright-e2e-template/       # Main generator module (OSGi bundle)
│   ├── src/main/java/.../playwright/      # Two @TemplateHelper classes
│   └── src/main/resources/
│       ├── actor/playwright/              # Handlebars templates (.hbs)
│       │   ├── helpers/                   # Generated test helpers
│       │   │   └── visualElementIds/      # Auto-generated element ID map
│       │   └── tests/                     # Empty test directory placeholder
│       └── playwright-e2e.yaml            # Generator manifest
├── judo-ui-playwright-e2e-template-itest/ # Integration tests
│   └── ActionGroupTest/                   # Sample test project with UI model
├── docs/                                  # Documentation
├── .github/workflows/                     # CI/CD pipelines
├── pom.xml                                # Parent POM (multi-module)
└── mvnw / mvnw.cmd                        # Maven wrapper
```

## Core Modules

### Generator Module

| Module | Type | Purpose |
|--------|------|---------|
| `judo-ui-playwright-e2e-template/` | OSGi bundle | Contains Handlebars templates and Java helper classes that generate a complete Playwright E2E test project from a JUDO UI model |

Key source files:

| File | Purpose |
|------|---------|
| `PlaywrightGeneralHelper.java` | `@TemplateHelper` — naming/path utilities: `pathName()` converts FQ names to snake_case, `getActorFqNameForApiUrl()` builds API URL segments, `testName()` generates test file names |
| `VisualElementHelper.java` | `@TemplateHelper` — traverses `PageContainer` → `VisualElement` trees, filters out `Flex` layout nodes, emits TypeScript objects mapping element names to XMI IDs (`getTsObjectExport()`), handles duplicate name resolution |
| `playwright-e2e.yaml` | Generator manifest — maps Handlebars template files to output paths in the generated project |

### Integration Tests

| Module | Type | Purpose |
|--------|------|---------|
| `judo-ui-playwright-e2e-template-itest/` | pom | Integration tests that validate generation using a sample UI model (`ActionGroupTest`) |

### Documentation

| Module | Type | Purpose |
|--------|------|---------|
| `docs/` | jar | AsciiDoc/Markdown project documentation |

## Technology Stack

### Core Technologies
- **Java 21** — language for template helper classes
- **Handlebars** (.hbs templates) — template engine for code generation
- **Eclipse EMF / XMI** (ecore-xmi 2.2.3) — reads JUDO UI models
- **Spring Expression Language** (5.0.0) — expression evaluation in templates
- **Lombok** (1.18.34) — reduces boilerplate in helper classes
- **Apache Felix** (maven-bundle-plugin 5.1.2) — OSGi bundle packaging
- **Playwright** — generated E2E test framework (TypeScript)

### JUDO Ecosystem Dependencies
- **judo-meta-ui** — UI metamodel definitions (PageContainer, VisualElement, Table, Button, etc.)
- **judo-generator-commons** — Generator framework with `@TemplateHelper` annotation support and `StringHelper` utilities
- **judo-ui-react-template** — Shared React generator helpers (`UiTableHelper`)
- **judo-ui-typescript-rest-commons** — REST API utilities (`UiCommonsHelper.restParamName`)

### Build & Quality
- **Maven 3.8.6** (via wrapper)
- **Maven Surefire** (3.5.1) — test execution
- **JaCoCo** (0.8.12) — code coverage
- **SonarQube** — code quality analysis
- **frontend-maven-plugin** (1.12.1) — installs Node.js 18.14.2 and pnpm 8.3.1 for itest module
- **flatten-maven-plugin** — CI-friendly `${revision}` version resolution

## Build Commands

```bash
# Full build (all modules)
./mvnw clean install

# Skip tests
./mvnw -DskipTests clean install

# Build specific module
./mvnw -f judo-ui-playwright-e2e-template clean install

# Build with artifact signing (for deployment)
./mvnw -Psign-artifacts deploy

# Deploy to JUDO Nexus
./mvnw -Prelease-judong deploy
```

### Maven Profiles

| Profile | Purpose |
|---------|---------|
| `sign-artifacts` | GPG-signs build artifacts for release deployment |
| `release-dummy` | Deploys to a local `/tmp/` directory for testing the release process |
| `release-judong` | Deploys to JUDO Nexus (https://nexus.judo.technology/) |
| `generate-github-asciidoc-diagrams` | Renders PlantUML diagrams from AsciiDoc documentation |
| `update-source-code-license` | Updates EPL-2.0 license headers across source files |
| `prepare-nodejs` | Installs Node.js and pnpm for integration tests (active by default unless `-DskipPrepareNodeJS`) |

## Key Configuration Files

| File | Purpose |
|------|---------|
| `pom.xml` | Parent POM — defines modules, dependency versions, plugin management, and profiles |
| `playwright-e2e.yaml` | Generator manifest — maps 11 Handlebars templates to output file paths |
| `.mvn/maven-wrapper.properties` | Maven wrapper version (3.8.6) |
| `.mvn/extensions.xml` | Maven extensions (wagon, build-time tracking) |
| `.mvn/jvm.config` | JVM configuration for Maven builds |
| `logback-test.xml` | Logging configuration for tests |

## Development Environment

**Required:**
- Java 21 JDK
- Maven 3.8.3+ (or use the included `./mvnw` wrapper)

**Automatic (handled by build):**
- Node.js 18.14.2 and pnpm 8.3.1 are installed automatically by `frontend-maven-plugin` when building the itest module

## Git Workflow

- **Main Branch:** `develop`
- **Versioning:** CI-friendly `${revision}` property (currently `1.0.0-SNAPSHOT`); CI computes snapshot versions as `1.0.0.yyyyMMdd_HHmmss_commitId_branchName`
- **Branch naming:** `feature/JNG-<N>_summary`, `bugfix/JNG-<N>_summary`, `hotfix/JNG-<N>_summary`
- **Commit rule:** Every commit must reference a JIRA ticket (`JNG-xxx`)
- **CI/CD:** GitHub Actions — build, test, deploy to Nexus, create releases (see `.github/CIFLOW.md`)

## Important Notes

1. The entire generator logic lives in just two Java classes (`PlaywrightGeneralHelper` and `VisualElementHelper`) totaling ~316 lines — the bulk of the project is Handlebars templates
2. The `@TemplateHelper` annotation is what makes static methods in helper classes callable from Handlebars templates — this is a convention from `judo-generator-commons`
3. `VisualElementHelper.getTsObjectExport()` is the most complex method — it recursively traverses the UI model tree (Container → children, TabController → tabs, Table → columns/filters/action groups, ButtonGroup → buttons) and emits nested TypeScript objects
4. The `scanPackages` configuration in the generator plugin is critical — it must include all four packages (`commons`, `react`, `typescript.rest.commons`, `playwright`) for template helpers to resolve correctly
5. Generated Playwright projects use `pnpm` (not npm) — a pre-generated `pnpm-lock.yaml` is included in the templates
6. The itest module's `ActionGroupTest` contains a `.model` file (EMF XMI) that exercises the generator with action group UI elements

## Related Documentation

- [Introduction](docs/pages/00_intro.md) — Project overview with module and dependency diagrams
- [Playwright E2E Template Generator](docs/pages/01_playwright.md) — Generator usage, generated file descriptions, and VisualElementIds explanation
- [CI/CD Flow](.github/CIFLOW.md) — Branching strategy, version numbering, and GitHub Actions workflow details
