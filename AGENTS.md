# judo-ui-e2e-template — module agent doctrine

## Module purpose

`judo-ui-e2e-template` generates the *acceptance-test project* that drives a
generated JUDO frontend from the outside. From the same JUDO UI model instance
(`judo-meta-ui` — the `Application`, its `PageContainer` → `VisualElement`
trees, tables with their columns/filters/action groups, button groups, actors)
that `judo-ui-react-template` turns into a React app, this module emits a ready
to run **Playwright** (TypeScript) project per actor: `playwright.config.ts`,
`package.json` with a pre-generated `pnpm-lock.yaml`, `.env`, `.gitignore`,
`README.md`, an empty `tests/` directory the project team fills with real
scenarios, and — the part that makes those scenarios writable at all —
`helpers/`.

The helpers are what tie the tests to the model rather than to rendered markup.
`VisualElementIds.ts` is generated as a nested TypeScript object mapping
model element names to the XMI IDs the React generator stamps into the DOM, so
a test selects a button or a column by its *model identity* and keeps working
when layout changes; `TableHelper.ts` drives the generated MUI DataGrid
(paging, filtering, row selection), `ApiHelper.ts` reaches the backing JUDO REST
endpoints for setup and assertion outside the browser, and `utils.ts` carries
the shared plumbing. What the generated suite drives, therefore, is the
generated React application against a live JUDO backend — browser interaction
plus REST-side fixtures.

Mechanically this is a small generator: eleven Handlebars template entries in
`playwright-e2e.yaml` and two `@TemplateHelper` classes; the substance is in the
templates and in the model traversal. It ships as an OSGi bundle loaded by
`judo-ui-generator-maven-plugin`, and it deliberately reuses the sibling
generators' helper packages so that the ids and names it emits are the same ones
the UI and REST layers emit.

**Repository:** BlackBeltTechnology/judo-ui-e2e-template ·
**Artifact:** `judo-ui-e2e-template` (packaging `pom`, version `${revision}` =
`1.0.0-SNAPSHOT`; CI computes `1.0.0.yyyyMMdd_HHmmss_commitId_branchName`) ·
**License:** EPL-2.0 · **Java:** 21 · **Build:** Maven 3.8.6 via `./mvnw`.

## Reactor map

The root `pom.xml` declares three modules, built in the declared order.
`judo-ui-playwright-e2e-template` is the artifact consumers actually resolve.

<modules>
  <module>docs</module>
  <module>judo-ui-playwright-e2e-template</module>
  <module>judo-ui-playwright-e2e-template-itest</module>
</modules>

| Module | Artifact / packaging | What it contributes |
|---|---|---|
| `docs` | `judo-ui-e2e-template-docs`, `jar` | The AsciiDoc/Markdown documentation set — module and dependency diagrams, generator usage, an explanation of every generated file and of the VisualElementIds mechanism — packaged so it travels with the release instead of only living in the repo. |
| `judo-ui-playwright-e2e-template` | `judo-ui-playwright-e2e-template`, `bundle` (Felix OSGi) | The generator. Templates under `src/main/resources/actor/playwright/` (project config, `package.json` plus its dev-dependency and script fragments, the three runtime helpers, the `VisualElementIds` emitter, the `tests/` placeholder), bound to output paths by the eleven-entry `playwright-e2e.yaml` manifest; and two helper classes in `hu.blackbelt.judo.ui.generator.playwright` — `PlaywrightGeneralHelper` (naming and paths: `pathName()` snake-cases FQ names, `getActorFqNameForApiUrl()` builds API URL segments, `testName()` derives test file names) and `VisualElementHelper` (walks `PageContainer` → `VisualElement` trees, drops `Flex` layout nodes, resolves duplicate names, and emits the nested id object via `getTsObjectExport()`). |
| `judo-ui-playwright-e2e-template-itest` | `judo-ui-playwright-e2e-template-itest`, `pom` | Aggregator whose single child `ActionGroupTest` holds a real `.model` (EMF XMI) exercising action-group UI elements, generates the Playwright project from it, and installs Node.js/pnpm to validate the output is a real, resolvable project — not just text that looked right. |

## Build commands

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

### Maven profiles

| Profile | Purpose |
|---|---|
| `sign-artifacts` | GPG-signs build artifacts for release deployment. |
| `release-dummy` | Deploys to a local `/tmp/` directory for testing the release process. |
| `release-judong` | Deploys to JUDO Nexus (https://nexus.judo.technology/). |
| `generate-github-asciidoc-diagrams` | Renders PlantUML diagrams from AsciiDoc documentation. |
| `update-source-code-license` | Updates EPL-2.0 license headers across source files. |
| `prepare-nodejs` | Installs Node.js and pnpm for integration tests (active by default unless `-DskipPrepareNodeJS`). |

## Technology stack

- **Java 21** — the template helper classes
- **Handlebars** — template engine for the generated TypeScript project
- **Eclipse EMF / XMI** (`ecore-xmi` 2.2.3) — reads JUDO UI models
- **Spring Expression Language** 5.0.0 — path expressions in the generator manifest
- **Lombok** 1.18.48 · **Apache Felix `maven-bundle-plugin`** 5.1.2 — OSGi packaging
- **Playwright** — the generated E2E test framework (TypeScript)

**JUDO ecosystem dependencies**

- **`judo-meta-ui`** — the UI metamodel (`PageContainer`, `VisualElement`, `Table`, `Button`, …)
- **`judo-generator-commons`** — generator framework: `@TemplateHelper` support, `StringHelper`
- **`judo-ui-react-template`** — shared React generator helpers (`UiTableHelper`)
- **`judo-ui-typescript-rest-commons`** — REST naming (`UiCommonsHelper.restParamName`)

**Build & quality**

- Maven 3.8.6 (via wrapper) · Surefire 3.5.1 · JaCoCo 0.8.16 · SonarQube
- `frontend-maven-plugin` 1.12.1 — installs Node.js 18.14.2 and pnpm 8.3.1 for the itest module
- `flatten-maven-plugin` — CI-friendly `${revision}` resolution

## Architecture pointers

- `judo-ui-playwright-e2e-template/src/main/resources/playwright-e2e.yaml` — the generator manifest mapping the eleven Handlebars templates to output paths. A new generated file starts here.
- `VisualElementHelper.getTsObjectExport()` is the most intricate piece: it recurses the UI model tree (Container → children, TabController → tabs, Table → columns/filters/action groups, ButtonGroup → buttons) and emits nested TypeScript objects. Treat changes to it as changes to every generated test's selector surface.
- `@TemplateHelper` (from `judo-generator-commons`) is what makes a static method callable from a Handlebars template — the annotation is the contract, not a decoration.
- The generator plugin's `scanPackages` configuration must list all four helper packages (`commons`, `react`, `typescript.rest.commons`, `playwright`); miss one and template helpers fail to resolve.
- Generated Playwright projects use **pnpm**, not npm — the templates ship a pre-generated `pnpm-lock.yaml`.
- Build infrastructure: `.mvn/maven-wrapper.properties` pins Maven 3.8.6, `.mvn/extensions.xml` adds wagon and build-time tracking, `.mvn/jvm.config` sets Maven JVM options, and the repo-root `logback-test.xml` configures test logging.
- [Introduction](docs/pages/00_intro.md) — project overview with module and dependency diagrams.
- [Playwright E2E Template Generator](docs/pages/01_playwright.md) — generator usage, generated file descriptions, VisualElementIds explained.
- [CI/CD Flow](.github/CIFLOW.md) — branching strategy, version numbering, GitHub Actions workflow details.

## Development environment

**Required:** Java 21 JDK · Maven 3.8.3+ (or the bundled `./mvnw`).
**Automatic (handled by the build):** Node.js 18.14.2 and pnpm 8.3.1, installed
by `frontend-maven-plugin` when building the itest module.

## Git workflow

- **Main branch:** `develop`
- **Versioning:** CI-friendly `${revision}` (currently `1.0.0-SNAPSHOT`); CI computes snapshots as `1.0.0.yyyyMMdd_HHmmss_commitId_branchName`
- **Branch naming:** `feature/JNG-<N>_summary`, `bugfix/JNG-<N>_summary`, `hotfix/JNG-<N>_summary`
- **Commit rule:** every commit must reference a JIRA ticket (`JNG-xxx`)
- **CI/CD:** GitHub Actions — build, test, deploy to Nexus, create releases (see `.github/CIFLOW.md`)

## Scope guard — invariants an edit must not break

1. **Almost nothing here is Java.** The two helper classes total roughly 316 lines; the generator's behaviour lives in the templates and the manifest. Look there first.
2. **Selector identity is a contract.** The ids emitted into `VisualElementIds.ts` must stay in step with what the React generator stamps into the DOM — changing one side alone silently breaks every downstream test suite.
3. **Never speculate about code you have not opened.** Read the referenced file before answering; ground every claim in it.
4. **Keep changes minimal and DRY.** Smallest edit that works; a repeated pattern belongs in a fragment or shared helper.
5. **Implement test-first.** Define the expected behaviour as a failing test, then write the minimal code that satisfies it.
6. **Check in before a major change.** Explain the plan and get it verified before large or structural edits, and summarise what changed after each step.

<!-- dox-doctrine -->
## Documentation Update Protocol (WRITE discipline)

Per-directory `AGENTS.md` files form a tree. Each directory `AGENTS.md` is the
per-file record for the files in that directory. This module-root `AGENTS.md`
holds doctrine + architecture pointers only — never a per-file index.

**Keep the root lean.** This file loads into every agent turn — every byte costs
tokens on every turn. A verbose root file buries the rules the model must follow
(signal dilution) and measurably degrades adherence; a lean file keeps doctrine
salient. Default assumption: your update does NOT belong in the root — route it
by the table below.

**Route every doc update by kind:**

| Kind of update | Goes in |
|---|---|
| New file in a directory, or its per-file detail / change history | Nearest directory `AGENTS.md`. Add a `` | `<basename>` | <purpose> | `` row, path-alphabetical. |
| Data flow, protocol, architecture rationale | `docs/architecture.md` or a `docs/<topic>.md` |
| End-user / developer setup | `README.md` |
| Cross-cutting rule every agent needs every turn (rare) | this module-root `AGENTS.md` |

**Read before editing (chain walk).** Before editing a file, read the nearest
`AGENTS.md` chain root→leaf so you know the file's recorded purpose, contracts,
and change history. Do not edit blind.

**Update after editing (closeout pass).** After changing a file, update its row
in the nearest directory `AGENTS.md`: find the file's row, update its purpose in
place; if absent, add it in path-alphabetical order. New directory → scaffold
its `AGENTS.md`. One row per file. The purpose carries a one-line summary, key
exported symbols, contracts/invariants, and `See change: <id>` history.

**Row style (caveman).** Short declarative fragments. Drop articles. Subject →
verb → object, present tense. One fact per row. Prefer concrete tokens (paths,
symbols, env vars) over prose. Keep identifiers verbatim.

**Size rule — split an over-large directory `AGENTS.md` file-based.** pi
auto-injects a directory `AGENTS.md` on every turn when cwd sits at/below it, so
an over-large directory `AGENTS.md` is not supported. Split it file-based: a row
exceeding the length threshold promotes to a per-file `<File>.AGENTS.md`
sidecar carrying that file's full detail (including every `See change:`). The
sidecar is pull-only — its name is not `AGENTS.md`, so pi never auto-injects it
— yet it stays search-indexed (`agents` doc_type). The directory `AGENTS.md`
keeps a one-line summary plus a `→ see `<File>.AGENTS.md`` pointer. Rows within
the threshold stay verbatim (lossless).

## Finding docs (READ discipline)

`kb_*` tools are faster and cheaper than raw search — they return a one-line
purpose + key exports per file, not raw bytes. **This fires on the ACTION, not
the intent** — before you `grep`/`rg` for a symbol, `cat`/read a file to learn
what it does, or chase an import, the kb call goes first. It fires **even
mid-task when you already know the file**; knowing the file does not exempt you.
When your reflex is the left column, run the right column instead:

| You're about to… | Do this FIRST instead |
|---|---|
| `grep -rn "SymbolName" src/` — find where a fn / type / const lives | `kb_search --doc-type agents "SymbolName"` — tree indexes key exports per file |
| `grep -rn "feature\|topic" src/` — how does X work / where's X handled | `kb_search "feature topic"` |
| `cat` / read a file just to learn its purpose before editing | `kb agents <path>` — one-line purpose + exports + change history |
| chase imports / callers across files | `kb_neighbors <path\|heading>` |
| read one doc section in full | `kb_get <path> <section>` |

**Fall-through (explicit):** if the kb call returns nothing relevant, `rg` /
source read is allowed — then add the missing directory `AGENTS.md` row per the
WRITE discipline. kb does NOT replace grep; it goes first.

<!-- dox-check -->
## Pull request check for `AGENTS.md` rows

Which files need a row: files in a directory that has an `AGENTS.md`. Files in the repository root need none, and files
in an existing directory without an `AGENTS.md` need none until it gets one; never add them to this file. A new source
directory gets its own `AGENTS.md`. Without the `kb_*` tools, search with `rg` and read the files directly.

`.github/workflows/dox.yml` reports on a pull request: a changed file whose row was not updated, a deleted file that still
has a row, and in `src/` also a new file without a row, a new directory without an `AGENTS.md`, and a new row that
names a missing file. It does not ask for changes to `pom.xml` rows. With `--mode warn` in the workflow it only reports, with `--mode fail` it fails the pull request.
Run it before you push: `python3 .github/scripts/check-dox.py --base origin/develop` (`origin/master` in a repository
without `develop`).

Rows still right after the change? End a commit message with an empty line and then this line:
`Dox-Unchanged: <reason>`
It counts for every unchanged row of the pull request, so read them all first.
