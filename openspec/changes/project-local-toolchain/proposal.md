## Why

This change is part of the multi-module feature: **project-local-toolchain**

### Master Feature Context
> Master change for feature `project-local-toolchain` (JNG-6469, branch `feature/JNG-6469_ProjectLocalToolchain`).
> Module changes (template-local deltas, created or continued at ship time by the orchestra planner):
> - `template/judo-esm-fullstack-project-template`: draft exists (`template-resources`, `template-test`). It also needs
>   `template-application` (web-root custom-frontend slot) and `template-helpers` (`mavenVersion`, node/pnpm defaults,
>   `customFrontendDir`/`customFrontendDist`). Align it with this master change at ship time.
> - `template/judo-jsl-fullstack-karaf-project-template`: `root-templates`, `application-templates`, `template-helpers`,
>   `template-integration-tests`.
> - `template/judo-ui-react-template`: `application-structure`, `code-generation`, `integration-testing`.
> - `template/judo-ui-e2e-template`: `playwright-template-generator`, `playwright-template-itest`.
> - `runtime/judo-tatami-tests`, `runtime/judo-tatami-jsl-tests`: generator-template and reference projects.
>
> Scope (prospective, confirmed at branch fan-out): `judo-ui-react-template` (rank 6), `judo-ui-e2e-template` (rank 7),
> `judo-esm-fullstack-project-template` and `judo-jsl-fullstack-karaf-project-template` (rank 10),
> `judo-tatami-tests` and `judo-tatami-jsl-tests` (rank 11), `judo-versions` (rank 12, pins at closeout).

## Why

Generated JUDO projects depend on tools installed outside the project:

- Both fullstack templates generate a `judo.sh` that runs Maven through a global `mvnd` (ESM 13, JSL 12 call sites) and a global `mvn` (version evaluation). sdkman installs both machine-wide (`.sdkmanrc`: `maven=3.9.10`, `mvnd=1.0.2`). No Maven wrapper is generated.
- Node and pnpm are pinned only inside Maven (`.nodejs/`). Day-to-day frontend work (`pnpm dev`, vitest, biome, Playwright, `node --inspect`) runs on whatever global node and pnpm are installed.
- Generated React actor frontends ship `setup-node-env.sh`, which installs NVM globally with `curl | bash`. The Playwright e2e README tells users to install NVM, Node 18.15.0 and pnpm globally. Several generated READMEs and a helper script use bare `mvn`.

A real project (GhibliPOC) shows the drift: global node 24.15.0 vs pinned 24.13.1, `./mvnw test` not running the frontend tests, agents and pipelines calling bare `mvn`/`npm`. The rule for JUDO projects is **project-local wrappers only** (`./mvnw`, `./pnpmw`). `mvnd` is allowed only as an explicit opt-in. The templates own the build, so they must make the rule the default for new projects and reachable for existing ones through `./judo.sh update` + `./judo.sh generate-root`.

## What Changes

- **Maven wrapper (ESM, JSL, product-test reference roots)**: generated `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties` (script-only, `mavenVersion` default 3.9.10, i.e. today's Maven; mirrors via `MVNW_REPOURL`), committed together with `.sdkmanrc` and a new root `.gitattributes` (CRLF `.cmd`). Upgrade stays the standard `./judo.sh update` + `./judo.sh generate-root`. A hand-made wrapper is replaced.
- **`judo.sh` Maven selection**: all Maven calls use the project's `mvnw`. `JUDO_MVN` may only select `mvnd` (any other value is an error). Version evaluation uses `mvnw` against `MODEL_DIR` from any working directory. **BREAKING** (behavioural): implicit `mvnd` is gone; set `JUDO_MVN=mvnd` to keep it.
- **sdkman**: generated `.sdkmanrc` pins only `java` and `mvnd`. `judo.sh` applies it from the project root (`sdk env install`), and `JUDO_SDKMAN=0` skips sdkman (CI, tests).
- **`pnpmw`**: generated root wrapper with the node/pnpm versions baked in. It provisions `.nodejs/` through `mvnw` only when needed, runs the pinned pnpm on the pinned node, keeps a real TTY on POSIX shells, works under Git Bash, and never lets pnpm switch to a `packageManager` version.
- **One version source**: every node/pnpm pin (module poms, `pnpmw`, React `.nvmrc`) and the frontend-maven-plugin version come from one default per template, overridable through `nodeVersion`/`pnpmVersion`. Pins stay in the modules, as `model-build-pipeline` requires and JNG-6459's separate JSL e2e directory needs.
- **Custom-frontend slot (ESM)**: opt-in `customFrontendDir` (+ `customFrontendDist`, default `dist`) makes `web-root` build a hand-written SPA in its own `.nodejs/web-root`: install/build before packaging, `test` in `test` (honours `skipTests` and `maven.test.skip`), `lint` in `verify`, e2e behind a profile. Conflicting or invalid settings are rejected at generation. It replaces full `web-root/pom.xml.hbs` overrides.
- **React actor frontends**: no more `setup-node-env.sh` (**BREAKING** for anyone running it by hand). The README writes every command as `pnpmw …` and names the expected pnpm/Node versions for other setups. No `packageManager` field.
- **Playwright e2e**: the README drops the global NVM/Node/pnpm instructions and the hard-coded Node version, and uses the project wrapper.
- **Generated docs and scripts**: root/application/module READMEs, `keycloak-theme/test-theme-with-compose.sh`, the `judo.sh` usage and (ESM) `AGENTS.md` use only `./judo.sh`, `./mvnw`, `./pnpmw`.
- **Product tests**: `judo-tatami-tests` and `judo-tatami-jsl-tests` mirror the root contract in their own generator-templates, regenerate and commit their reference projects, and stay green.
- **Verification by execution**: ESM and JSL template builds run a POSIX smoke test of the generated wrappers and `judo.sh` Maven selection (no global `mvn`, decoy global node/pnpm).

## Capabilities

### New Capabilities
- `project-toolchain`: the local build toolchain of a generated JUDO fullstack project. Covers the Maven wrapper, `judo.sh` Maven selection, the sdkman scope, `pnpmw` and the one-source node/pnpm versions, the custom-frontend lifecycle, the generated frontend/e2e modules' use of the project wrapper, generated docs/scripts, and the product-test reference roots.

### Modified Capabilities
- `model-build-pipeline`: the workflow-layout "unchanged" requirement allows the `project-toolchain` outputs, which change identically in both layouts. Module poms keep their node/pnpm properties.
- `actor-frontend-selection`: "HUMAN-only models are unaffected" refers to the reviewed baselines, which later capabilities may re-capture.

Template-local deltas live in the module changes listed above.

## Impact

- **Templates**: ESM/JSL `-root` (`judo.sh.hbs`, `pom.xml.hbs`, `sdkmanrc`, README, new wrapper and `pnpmw` templates, `fullstack-project.yaml`; `AGENTS.md.hbs` ESM). ESM/JSL `-application` (`sdkmanrc`, module poms' default source, READMEs, keycloak-theme script; ESM `web-root`). ESM/JSL `-common` helpers. `judo-ui-react-template` (`ui-react.yaml`, `setup-node-env.sh.hbs` removed, `README.md.hbs`, `package.json.hbs`, new test). `judo-ui-e2e-template` (`README.md.hbs`, itest check).
- **Product tests**: generator-templates and all committed reference projects of `judo-tatami-tests` (8) and `judo-tatami-jsl-tests` (1).
- **Generated projects**: after the upgrade steps, wrappers are present, `judo.sh`/poms/`.sdkmanrc` are rewritten, and an unmodified `setup-node-env.sh` is removed. Full overrides (`judo.sh.hbs`, `web-root/pom.xml.hbs`) must be merged by hand. `AGENTS.md` is one-shot and not updated in existing projects.
- **Out of scope**: `judo-jsl-springboot-archetype` (decided: not yet), override drift detection (`judo-generator-commons`), agent-side enforcement and overlay (JUDO pi plugin, follow-up of JNG-6380), JSL `customFrontendDir`, module developer scripts.
- **Compatibility / rollback**: custom-frontend slot is opt-in. `JUDO_MVN=mvnd` restores the daemon. Pinning the previous template versions restores the old output.


### Module-Specific Context (judo-ui-e2e-template)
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
- **Lombok** 1.18.34 · **Apache Felix `maven-bundle-plugin`** 5.1.2 — OSGi packaging
- **Playwright** — the generated E2E test framework (TypeScript)

**JUDO ecosystem dependencies**

- **`judo-meta-ui`** — the UI metamodel (`PageContainer`, `VisualElement`, `Table`, `Button`, …)
- **`judo-generator-commons`** — generator framework: `@TemplateHelper` support, `StringHelper`
- **`judo-ui-react-template`** — shared React generator helpers (`UiTableHelper`)
- **`judo-ui-typescript-rest-commons`** — REST naming (`UiCommonsHelper.restParamName`)

**Build & quality**

- Maven 3.8.6 (via wrapper) · Surefire 3.5.1 · JaCoCo 0.8.12 · SonarQube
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


## What Changes

Changes specific to `judo-ui-e2e-template` as part of the project-local-toolchain feature.
See design.md and tasks.md for implementation details.
