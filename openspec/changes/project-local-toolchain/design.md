## Context

Part of feature: **project-local-toolchain**

## Module: judo-ui-e2e-template

### Module Architecture (from AGENTS.md)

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


## Design

## Context

See proposal.md (Why). Facts that constrain the approach, verified in the module sources (several corrected by the doubt review, see the end):

- **Two fullstack templates, one root layout.** ESM (`template/judo-esm-fullstack-project-template`) and JSL Karaf (`template/judo-jsl-fullstack-karaf-project-template`) both render from their `-root` module: `judo.sh.hbs`, `pom.xml.hbs` (`synchronize-root-gitignore` `ignoredFiles` = `pom.xml,**/pom.xml,judo.sh,.mvn/jvm.config`), `.mvn/jvm.config`, `sdkmanrc` (copied, tracked, and therefore listed in the `.gitignore` generator block, i.e. not committed) and `README.adoc.hbs`. Only ESM generates `AGENTS.md`, once (in `.generator-ignore` since JNG-6380). An unregistered `-application/src/main/resources/sdkmanrc` also exists in both.
- **`judo.sh` today.** ESM has 13 `mvnd` call sites, JSL 12. Version evaluation uses a global `mvn …help:evaluate` (`start_karaf` without `-f`, `load_application_image` with `-f ${MODEL_DIR}`; `MODEL_DIR` can be set in `judo.properties`). `setup_sdkman` runs first on every call in `$PWD`: it installs SDKMAN with `curl | bash` if missing (then `sdk env install`), otherwise `sdk env`. `update` runs `sdk selfupdate; sdk env install` in `$PWD`, then Maven with `-DgenerateRoot -DupdateJudoVersions=true`. Maven interpolates the template version into `<uris>` when it builds the model, so this run still renders with the **old** template and only bumps the version properties. The next `generate-root` executes the old `judo.sh` against the new template (reproduced by the cross-model reviewer). `.sdkmanrc` pins `java=21.0.7-zulu`, `maven=3.9.10`, `mvnd=1.0.2`. `install_maven_wrapper` is dead code. `-F` passes `-DskipReact -DskipFrontendModel -DskipPrepareNodeJS`, `-q` passes `-DskipPrepareNodeJS`, reckless/profile passes `-Dmaven.test.skip=true`, and `-f` (frontend-only) builds `model` + `frontend-react` only.
- **node/pnpm pins.** ESM `frontend-react`, `e2e`, `model` poms render `<node-version>`/`<pnpm-version>` with literal defaults 24.13.1 / 10.15.0 and install into `${maven.multiModuleProjectDirectory}/.nodejs`. JSL `frontend-react` uses `.nodejs`. JSL `e2e` uses `.nodejs/e2e` on purpose: parallel builds raced on shared binaries (JNG-6459). `model-build-pipeline` requires the pipeline-mode model pom to define `node-version`, `pnpm-version`, `node-install-dir`. `web-root` has no node setup today and sits in the `build-sdk` profile with no reactor dependency on `frontend-react`. In ESM workflow mode the actor pom passes `nodeVersion` but not `pnpmVersion` to the ui-react generator. The frontend-maven-plugin version literal `1.12.1` is repeated in several poms.
- **frontend-maven-plugin 1.12.1 / pnpm 10.** The plugin puts the pinned node first on `PATH` for pnpm. Its `pnpm` goal binds `skipTests` only to `${skipTests}`. `NodeInstaller` compares `node --version` (with leading `v`) to the configured version. pnpm 10 defaults `manage-package-manager-versions=true` (it downloads and re-executes a `packageManager` version), and the check also runs on `pnpm -v`.
- **Generator semantics.** Tracked files are checksummed in `.generated-files` (actor-scoped templates in `.generated-files-<actor>`), and the root `.gitignore` is itself tracked. The checksum goal runs after the gitignore sync. The delete pass removes tracked files the template no longer produces before checksum validation, even modified ones, and a modified one then fails validation. Templates render concurrently, so the first helper exception wins. A pre-existing file that is not tracked and not ignored is overwritten without warning. `.generator-ignore` paths are skipped. Overrides replace, fragments merge. Generation renders every template even when its condition is false. Validation therefore goes into SpEL-only gate helpers that log at ERROR before throwing (the `systemActorFrontendsValid` pattern from JNG-6466). Within one Maven invocation, the gitignore sync uses the pom read at start.
- **Product tests.** `runtime/judo-tatami-tests` (8 ESM models) and `runtime/judo-tatami-jsl-tests` (1 JSL model) render each model's root (`pom.xml`, `judo.sh` with 12 `mvnd`, `sdkmanrc` pinning `java=21.0.4-zulu`, `maven=3.9.4`, `mvnd=1.0-m7-m39`, a static `gitignore` without `.nodejs`) from their own `generator-template/src/main/resources/models/model/*.hbs`. They have no gitignore sync and no generator parameters. CI builds the models as reactor modules with the module root's `./mvnw -f models/<M>`. Nothing runs a model's `judo.sh`. Reference models already have `.mvn/jvm.config`. Only the module roots carry jar-based wrappers.
- **Frontend/e2e templates.** `judo-ui-react-template` (rank 6) registers `actor/setup-node-env.sh` (global NVM via `curl | bash`) and `actor/.nvmrc` (`v{{ nodeVersion }}`). Its README makes the script the setup step and lists bare `pnpm` commands. Its output is also consumed outside the fullstack root layout. `judo-ui-e2e-template` (rank 7) README instructs a global NVM install with hard-coded Node 18.15.0 and `npm i -g pnpm`.
- **Generated docs/scripts with bare tools (both templates).** `application/`, `frontend-react/`, `schema/`, `keycloak-theme/` READMEs use bare `mvn`. `keycloak-theme/test-theme-with-compose.sh` runs `mvn help:evaluate`.
- **Test harnesses.** ESM `-test`: JUnit over generated trees plus an invoker `clean install` of Northwind (plain Maven, no `judo.sh`). JSL `-test`: generator executions only. `judo-ui-react`: JUnit plus a `target/` itest with `src/**/*.tsx` snapshots. `judo-ui-e2e-template`: `target/` itest, no JUnit.

## Goals / Non-Goals

**Goals:**
- A generated fullstack project (ESM or JSL) can be built, tested and developed, backend and frontend including dev server and debugger, with project-local wrappers only. sdkman remains the JDK and opt-in mvnd installer.
- One source per tool version: `mavenVersion` (Maven), `nodeVersion`/`pnpmVersion` (node/pnpm), `.sdkmanrc` (JDK, mvnd).
- Existing projects get the toolchain through the standard `./judo.sh update` + `./judo.sh generate-root` (+ generate), unless they fully override `judo.sh.hbs` or `web-root/pom.xml.hbs`, or list toolchain files in `.generator-ignore`.
- ESM, JSL and the product-test reference roots implement one contract (`project-toolchain`). Wrappers are verified by execution.

**Non-Goals:**
- `judo-jsl-springboot-archetype`, override drift detection (`judo-generator-commons`), agent-side enforcement (JUDO pi plugin), a JSL `customFrontendDir` slot.
- Removing sdkman; moving node/pnpm pins out of module poms.
- Eclipse launchers (`M2_RUNTIME=EMBEDDED`), product-test CI workflows (`playwright-e2e.yml.hbs`), judo-ng modules' own developer scripts.
- Interactive parity of `pnpmw.cmd` with POSIX `pnpmw`, and automated Windows runtime tests.

## Decisions

### D1: Generate the Maven wrapper; default to today's Maven
Register `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties` in both root `fullstack-project.yaml` files and both product-test generator-templates. Use the script-only distribution type (no jar). `distributionUrl` comes from `mavenVersion` (default **3.9.10**, the Maven sdkman provides today) and `mavenRepoUrl` (default Maven Central; a committed setting for internal mirrors). The wrapper's `MVNW_REPOURL` still overrides it per machine. Delete the dead `install_maven_wrapper`. A hand-made wrapper in an existing project is replaced on the first generation (generator semantics). The release notes say so and point to `mavenVersion`/`MVNW_REPOURL`. A leftover `maven-wrapper.jar` is unused and can be deleted. For the product tests, 3.9.10 replaces their sdkman 3.9.4.

### D2: Commit the toolchain files; second gitignore sync inside `generate-root`; upgrade runs `generate-root` twice
Add `mvnw,mvnw.cmd,.mvn/wrapper/maven-wrapper.properties,pnpmw,pnpmw.cmd,.sdkmanrc,.gitattributes` to `synchronize-root-gitignore` `ignoredFiles` in both root poms. `.sdkmanrc` must be committed, otherwise a fresh clone's `sdk env` has nothing to apply. The new `judo.sh` `generate-root` runs the gitignore sync **and the root checksum goal** once more as a separate non-recursive `mvnw` invocation after generation (only if `mvnw` exists, so a rollback that deletes it doesn't fail). Later `ignoredFiles` changes then take effect in one command without leaving a stale `.gitignore` checksum.

For **this** upgrade the first `generate-root` still runs the old `judo.sh` with the old pom (Context), and gitignores the new files. The documented upgrade is therefore `update`, then `generate-root` **twice**. The template test reproduces this deterministically: pass 1 generates the root with the last released template artifact (resolved like the develop baseline) and runs that generated pom's own gitignore sync. Pass 2 generates with the in-tree template into the same directory and runs the newly generated pom's sync and checksum executions (invoker against the generated root, not inline test-pom configuration). The test asserts the block after pass 1 (wrappers listed) and pass 2 (clean). It does not rely on `update`, which resolves the latest published `judo-versions`. Rollback mirrors the upgrade: pin the previous version in `judo-version.properties`, then run `generate-root` twice. Product tests have no gitignore sync. Their static `gitignore` template gains `.nodejs` and must not list toolchain files.
- *Alternative:* make the sync read the freshly written pom. Rejected: `judo-generator-commons` change, out of scope.

### D3: `judo.sh` Maven selection
`PROJECT_ROOT` is resolved from the script location. `MVN="$PROJECT_ROOT/mvnw"`, unless `JUDO_MVN` is set: its file name must be `mvnd`, `mvnd.cmd` or `mvnd.exe`, otherwise `judo.sh` exits with an error naming `JUDO_MVN`. In `mvnd` mode the selection is printed once, and daemon stop/purge runs only in that mode. The usage notes that mvnd uses its own embedded Maven, not `mavenVersion`. Argument parsing and `JUDO_MVN` validation move before `setup_sdkman`. Informational output (`Java home`, `Schema name`, sdkman's `Using …`, the mvnd notice) goes to stderr. Version evaluation lives in one function used by `start_karaf` and `load_application_image`, exposed as `./judo.sh version` (prints only the version on stdout, no Docker/Karaf). `PROJECT_ROOT` is the script directory. A `model_dir` in `judo.properties` that differs from it is reported as unsupported for the toolchain (warning). It runs `"$PROJECT_ROOT/mvnw" -q -f "${MODEL_DIR}" … -DforceStdout`, with wrapper download output kept off stdout (warm-up `-v` to stderr when Maven is not yet downloaded). This also fixes `start_karaf`'s missing `-f`. An empty `JUDO_MVN` counts as unset.

### D4: sdkman pins the JDK and mvnd, applied from the project root
The root `sdkmanrc` becomes a template (`sdkmanJava`, `sdkmanMvnd` parameters, one default per template) with `java=` and `mvnd=` and no `maven=`. Teams change the JDK through the parameter instead of editing a tracked file. The unregistered application `sdkmanrc` is deleted. The product-test generator-templates get the same content with literal defaults. All sdkman calls (`setup_sdkman` and the `update` branch's `sdk selfupdate`/env) go through one function that `cd`s to `PROJECT_ROOT`, runs `sdk env || sdk env install` (no network call when the candidates are installed; installs only missing ones; tolerates candidates retired from the sdkman API), and returns immediately when `JUDO_SDKMAN=0`. README text: sdkman provides the JDK and mvnd, `mvnw` provides Maven, and direct `./mvnw`/`./pnpmw` use needs the pinned JDK in the shell (`sdk env` in the project root, or sdkman's `sdkman_auto_env=true`). `judo.sh` applies it only inside its own process.

### D5: `pnpmw`: baked-in versions, provisions through `mvnw`
`pnpmw`/`pnpmw.cmd` are rendered by root generation with `nodeVersion`, `pnpmVersion` and the frontend-maven-plugin version baked in (D6). They never parse a pom. `pnpmw` (POSIX sh):
1. export `npm_config_manage_package_manager_versions=false` first, before any pnpm invocation, and also pass `--config.manage-package-manager-versions=false` on the final call (CLI beats project `.npmrc`);
2. resolve `PROJECT_ROOT` from the script location. Under MSYS/Git Bash, use `node.exe`, strip `\r` from captured output and convert paths passed to Java with `cygpath -w`;
3. check `.nodejs/node/node --version` against `v<nodeVersion>` and the installed pnpm package version (read from its `package.json`, not by running pnpm). If either differs, run `"$PROJECT_ROOT/mvnw" -q -N -f "$PROJECT_ROOT/pom.xml" com.github.eirslett:frontend-maven-plugin:<ver>:install-node-and-pnpm` with `nodeVersion=v<nodeVersion>`, `pnpmVersion`, `installDirectory=$PROJECT_ROOT/.nodejs` (exact property names are confirmed in the first task). All its output goes to stderr. `MAVEN_ARGS` (settings, local repo, offline) is inherited. Without a JDK, the error says one is needed (`sdk env` in the project root provides it);
4. prepend `.nodejs/node` to `PATH` and `exec` the pinned node on the pinned `pnpm.cjs` with arguments unchanged, in the caller's working directory.

`pnpmw.cmd` does the same with batch constructs. It has no `exec`, so Ctrl-C and signals behave like any batch launcher (documented). `pnpmw` uses `.nodejs`, shared with the ESM frontend/model and JSL frontend modules, with identical versions. JSL e2e (`.nodejs/e2e`) and the custom-frontend `web-root` (`.nodejs/web-root`, D7) are isolated.
- *Alternative:* run pnpm through `./mvnw …frontend:pnpm`. Rejected for interactive use (about 2 s per call, no TTY, Ctrl-C). It remains the CI path through bound executions.

### D6: One source for node/pnpm/plugin versions; pins stay in the modules
One helper per template defines the defaults (`nodeVersion`, `pnpmVersion`, frontend-maven-plugin version). Every pom template, `pnpmw` and the ui-react generator parameters use it instead of literals. Both root and application generation receive `nodeVersion`/`pnpmVersion`. The ui-react generator already reads `<pnpm-version>`/`<node-version>` from the actor project properties. The ui-e2e generator does not: its pipeline fragment (`model/pipeline.yaml.generator-ui-e2e.fragment.hbs`) and workflow configuration gain `nodeVersion`/`pnpmVersion` template parameters, so its README can name them. The React `.nvmrc` and READMEs are rendered by the UI generators during the build, so they follow a parameter change after the next build. Module poms keep their properties (`model-build-pipeline`, JNG-6459). Users change versions in `generator-parameter.properties` and regenerate. A module override of `node-version` is an unsupported divergence: `pnpmw` follows the parameters (Risks). Product tests have no parameter channel. Their generator-templates repeat the default, and a product-test check asserts it equals the template default.

### D7: Optional custom-frontend slot in the ESM `web-root`
New ESM parameters `customFrontendDir` (relative to `application/`, default empty = off) and `customFrontendDist` (default `dist`). An empty or unset `customFrontendDir` means off, and then `customFrontendDist` is ignored. When `customFrontendDir` is set:
- `web-root/pom.xml.hbs` declares node/pnpm (from D6) with install directory `.nodejs/web-root`, so parallel builds never share binaries with `frontend-react`. Default web-root content is not generated, and `customFrontendDist` is packaged.
- Executions: `install-node-and-pnpm` + `pnpm install --frozen-lockfile` (`generate-resources`), `pnpm run build` (`process-resources`), `pnpm run test` (`test`), `pnpm run lint` (`verify`), `pnpm run test:e2e` (`verify`, profile `custom-frontend-e2e`). Every pnpm execution sets `npm_config_manage_package_manager_versions=false`. A frontend whose `packageManager` names yarn or npm is unsupported.
- Skips: `skipCustomFrontend` (all pnpm steps), `skipPrepareNodeJS` (install), `skipTests` and `maven.test.skip` (both `test` and `test:e2e`). The pom computes one `customFrontend.skipTests` property, true when either is set, through profiles activated by each property. It never turns a user's `-DskipTests=false` into true. `judo.sh -F` adds `-DskipCustomFrontend`. When skipped and `customFrontendDist` is missing, the build warns (naming the directory and `./pnpmw -C application/<dir> run build`) and packages a generated placeholder page, so `-F` keeps working on a fresh clone. `judo.sh -f` (frontend-only) does not build `web-root` (documented).
- Validation: templates render concurrently and several of them already call `shouldGenerateSingleActorApplication()`/`shouldGenerateWebrootModule()`, so a check on a few registry entries could lose the race to an unrelated exception. The custom-frontend checks therefore live in one private validation that **every** web-root/single-actor accessor in `StoredVariableHelper` runs first. Whichever template evaluates first throws the same message, logged at ERROR. It rejects (only when `customFrontendDir` is non-empty) `generateSingleActorApplication=true`, `generateWebrootModule=false`, explicit `generateWebrootContent=true`, and path rules for both parameters (absolute/drive, `..`, backslash, `.`/whitespace-only, inside or equal to a generated directory). JNG-6466 kept validation out of Handlebars-called helpers. These accessors already throw from Handlebars today (the single-actor/webroot conflict), so this follows their existing behaviour.
- Script names `build`, `test`, `lint`, `test:e2e` are a convention. A missing script fails the build.

### D8: JSL template mirrors D1–D6 and the docs part of D11
Same wrapper, `ignoredFiles`, `judo.sh`, sdkman, version source and `pnpmw` changes, with identical wrapper file contents. JSL has no `AGENTS.md`. Its `-test` module gets static JUnit checks and the smoke run (D13).

### D9: React actor frontends drop the global installer
In `judo-ui-react-template`:
- Remove `actor/setup-node-env.sh` from `ui-react.yaml` and delete the template. The delete pass removes unmodified tracked copies.
- `README.md.hbs`: setup says "use the project's pnpm wrapper `pnpmw` (at the root of JUDO fullstack projects: `./pnpmw -C <path to this module> …`); other setups need pnpm {{pnpmVersion}} and Node {{nodeVersion}}". Every command in the list and the CI section is written as `pnpmw …`.
- No `packageManager` field. It would make Maven-run pnpm switch versions on a mismatch, and the README already names the versions.
- `.nvmrc` unchanged (`v{{ nodeVersion }}`).
- Tests: a JUnit rendering test (exemplar `ReactStoredVariableHelperTest`) for README content and the absence of `setup-node-env.sh` in the registry. The itest seeds one actor directory with an unmodified `setup-node-env.sh` and its entry in the actor-scoped checksum file (`.generated-files-<actor>`) before generation, and asserts it is deleted. A user who modified the script must back it up or list it in `.generator-ignore` before upgrading: the delete pass removes it and the checksum check then fails (release note).

### D10: Product tests mirror the root contract
`judo-tatami-tests` and `judo-tatami-jsl-tests` update `generator-template/src/main/resources/models/model/*`: wrapper templates, `pnpmw`, `.gitattributes`, `judo.sh` (D3, D4), `sdkmanrc` (D4), `gitignore` (`.nodejs`, no toolchain files). They regenerate and commit their reference projects. Their CI build stays as is (module-root `./mvnw -f models/<M>`) and must stay green. A static check asserts the reference roots satisfy the contract and the duplicated defaults equal the template defaults. Running `models/<M>/pnpmw` provisions a per-model `.nodejs` (models already carry `.mvn/`). That is accepted, because the reference projects are not used interactively.

### D11: E2E README and generated docs/scripts
- `judo-ui-e2e-template` `actor/playwright/README.md.hbs`: no global NVM/Node/pnpm, no hard-coded Node version; commands as `pnpmw exec playwright test` with the same wording as D9. A content check goes into its itest pom (no JUnit in that module).
- Both fullstack templates: application/module READMEs and `keycloak-theme/test-theme-with-compose.sh` use the project root's `mvnw`.
- ESM `AGENTS.md.hbs`: wrapper-only commands. It is one-shot, so existing projects keep their copy. The JUDO pi plugin's doctor covers that.

### D12: Rank order and version wiring
`judo-ui-react-template` (6) → `judo-ui-e2e-template` (7) → ESM and JSL templates (10) → `judo-tatami-tests` and `judo-tatami-jsl-tests` (11) → `judo-versions` (12). `judo-tatami-pipeline` is in the computed scope as a dependency. It needs no change and is confirmed or dropped at fan-out.

### D13: Wrapper smoke run in the template builds
ESM and JSL `-test` modules gain a POSIX smoke run (an exec step bound after generation, skipped on Windows) against a freshly generated project:
- `PATH` without `mvn`, with decoy `node`/`pnpm` scripts that fail if called, a recording stub `mvnd`, and a fake `$HOME/.sdkman` whose `sdk` function records its calls and working directory;
- an isolated `MAVEN_USER_HOME` (so the "not downloaded yet" scenarios really run), with the Maven distribution (`org.apache.maven:apache-maven:<mavenVersion>:zip:bin`) resolved by the outer build into its local repository and served through `MVNW_REPOURL=file://…`. This works offline and behind mirrors;
- `MAVEN_ARGS` carrying the outer build's settings files, local repository and offline flag (as the existing invoker passes them);
- Maven selection observed with recording stubs: the real `mvnw` is moved aside and replaced by a recorder for the `judo.sh` selection checks, which run a cheap command such as `./judo.sh build -KA -M` with Docker steps skipped;
- checks: `./mvnw -v` version; `./pnpmw -v` provisioning then reuse (no Maven call on the second run, stdout = version only); `./pnpmw -C <fixture module> exec node -v`; exit code 3 pass-through; `packageManager` mismatch; `judo.sh` `JUDO_MVN` unset / empty / `mvnd` / rejected; `judo.sh version` from another directory; sdkman calls from the project root, `sdk env` first, `JUDO_SDKMAN=0` makes no call (including `update`).

ESM also builds a generated custom-frontend fixture project (invoker run with a minimal fixture SPA). It checks packaging, test/lint phases, both test-skip properties, skip with and without output (placeholder), missing script, foreign `packageManager` and the separate `.nodejs/web-root`. Validation failures are asserted by generation-only variants expected to fail.

Interactive TTY/Ctrl-C behaviour and Windows runtime stay manual-only.

### D14: Line endings
`mvnw.cmd`/`pnpmw.cmd` templates are stored with CRLF. Each template repository (ESM, JSL, both product tests) adds its own `.gitattributes` so the template bytes survive `core.autocrlf`: `*.cmd`, `*.cmd.hbs` as `eol=crlf`; `mvnw`, `pnpmw`, `*.sh`, `*.hbs` for those scripts (`judo.sh.hbs`, `pnpmw.hbs`, `mvnw.hbs`, `*.sh.hbs`) as `eol=lf`. The existing index entries are renormalised in the same commit. A generated root `.gitattributes` (`*.cmd text eol=crlf`, `mvnw`, `pnpmw`, `*.sh` `text eol=lf`) keeps generated projects stable, with an extra fragment hook in `generator-overrides` for project rules (for example LFS). An existing project `.gitattributes` is replaced on upgrade. The release notes say to move its rules into the fragment first. Static checks assert the bytes.

## Risks / Trade-offs

- **[Risk] Full overrides or `.generator-ignore` entries shadow the change** (`judo.sh.hbs`, `web-root/pom.xml.hbs`, ignored `judo.sh`/`.sdkmanrc`; GhibliPOC overrides both templates). → Release notes list each case with merge steps. `customFrontendDir` lets `web-root` overrides be deleted. Drift detection is the follow-up.
- **[Risk] Hand-made wrappers and an existing `.gitattributes` are replaced on upgrade.** → Release notes, `mavenVersion`, `MVNW_REPOURL`, the `.gitattributes` fragment hook.
- **[Trade-off] This upgrade needs `generate-root` twice** (the old `judo.sh` runs the first pass). → Documented, and reproduced by the two-pass template test. Later upgrades need one run (second sync in the new `judo.sh`).
- **[Trade-off] `-F` on a fresh clone packages a placeholder web root** instead of failing. → Loud warning naming the build command.
- **[Risk] `pnpmw` provisioning races a parallel Maven build on `.nodejs`.** Same versions, so only on first use or after a version change. → Documented. JSL e2e and custom-frontend `web-root` use their own directories.
- **[Risk] A module override of `node-version`** makes `pnpmw` and that module replace each other's `.nodejs` content. → Unsupported divergence, documented.
- **[Trade-off] `pnpmw.cmd` batch limits; no automated Windows runtime tests.** → Documented; static line-ending checks; Git Bash users use `pnpmw`.
- **[Trade-off] Product-test defaults duplicated.** → Equality check (D10).
- **[Risk] Many generated files change** (baselines, reference projects). → Re-captured in the same change, with master deltas to `model-build-pipeline` and `actor-frontend-selection`. Reviewed against an allow-list.
- **[Risk] Implicit-`mvnd` users see slower builds; mvnd ignores `mavenVersion`.** → `JUDO_MVN=mvnd` documented, mvnd still installed by sdkman, embedded-Maven note in usage.

## Migration Plan

1. Land modules in rank order (D12). Release each. Pin in `judo-versions`.
2. Consumer upgrade: move custom `.gitattributes` rules into the new fragment hook (if any), then `./judo.sh update`, then `./judo.sh generate-root` **twice**, then a normal generate. Wrappers, `.gitattributes` and committed `.sdkmanrc` appear. `judo.sh` and poms are rewritten. An unmodified `setup-node-env.sh` is removed. Then:
   - commit the new toolchain files (`git add mvnw* pnpmw* .mvn/wrapper .sdkmanrc .gitattributes`);
   - full `judo.sh.hbs` override, or `judo.sh`/`.sdkmanrc` in `.generator-ignore`: merge by hand;
   - full `web-root/pom.xml.hbs` override for a custom SPA (ESM): set `customFrontendDir` (+ `customFrontendDist`), delete the override, regenerate, diff;
   - keep the daemon: `export JUDO_MVN=mvnd`;
   - a hand-made wrapper was replaced: set `mavenVersion` / `MVNW_REPOURL` if needed; optionally delete `maven-wrapper.jar`.
3. Rollback: pin the previous template versions and regenerate. Tracked toolchain files are deleted, and `judo.sh` returns to sdkman's Maven/mvnd.

## Doubt Review

Three cycles over proposal, design and specs (`doubt-driven-review`). Reviewers: `doubt-reviewer` with a fresh context on the author's model, and the cross-model reviewer running automatically on `@propose-review-1` (Gemini, different family; probed OK). Both got ARTIFACT and CONTRACT only. Stop condition: 3 cycles reached. The remaining open points were escalated to the user (see the end).

| Cycle | Reviewer | Findings (blocker / major / minor) |
|---|---|---|
| 1 | single-model | 2 / 6 / 9 |
| 1 | cross-model | 3 / 6 / 2 |
| 2 | single-model | 1 / 7 / 14 |
| 2 | cross-model | 3 / 7 / 3 |
| 3 | single-model | 0 / 7 / 12 |
| 3 | cross-model | 1 / 5 / 7 |

Findings that changed the plan (class → action):

| Finding (cycle) | Class | Action |
|---|---|---|
| Product-test reference roots come from their own generator-template; they never run `judo.sh` or the model's `mvnw` (1, 2) | valid, actionable + user decision | User chose mirroring (D10); runtime verification moved to template smoke runs (D13) |
| sdkman installs global Maven/mvnd; effective Maven is 3.9.10 (1) | valid, actionable + user decision | User chose sdkman for JDK + mvnd (D4); `mavenVersion` default 3.9.10 (D1) |
| Moving pins to the root pom contradicts `model-build-pipeline`, reverts JNG-6459, breaks product tests (1) | valid, actionable | Pins stay in modules; one parameter source (D6) |
| Byte-identity / workflow-unchanged requirements contradicted (2) | valid, actionable | MODIFIED deltas for `model-build-pipeline` and `actor-frontend-selection` |
| `.sdkmanrc` is gitignored, fresh clone has none (2) | valid, actionable | Committed (D2); parametrised (D4) |
| `update` renders with the old template; first `generate-root` runs old `judo.sh` (1, 3; contradicted in 2) | valid (reproducer in 3) → trade-off | Upgrade runs `generate-root` twice; two-pass test; second sync in new `judo.sh` (D2) |
| `packageManager` makes pnpm self-switch (2) | valid, actionable | Field dropped (D9); env + CLI flag in `pnpmw`, env in web-root executions (D5, D7) |
| web-root shares `.nodejs` under `-T`/mvnd; no node setup today (2) | valid, actionable | `.nodejs/web-root` (D7) |
| Custom-frontend dist dir, skips, `maven.test.skip`, single-actor/webroot conflicts, validation order (1–3) | valid, actionable | `customFrontendDist`, placeholder on skip, property mapping, gate before module flags (D7) |
| `JUDO_MVN` other values / path-qualified mvnd / empty (2, 3) | valid, actionable | Only `mvnd*` accepted, empty = unset (D3) |
| sdkman in `$PWD`, `update` branch, network on every call, hermetic CI (2, 3) | valid, actionable | One function, project root, `sdk env \|\| sdk env install`, `JUDO_SDKMAN=0` (D4) |
| Windows: CRLF `.cmd`, template repos without `.gitattributes`, MSYS paths and `\r` (2, 3) | valid, actionable | D14 + D5 MSYS handling; runtime manual-only |
| User `.gitattributes` overwritten (3) | valid trade-off | Fragment hook + release note (D14) |
| Many runtime scenarios had no harness (2, 3) | valid, actionable | Smoke run with stubs, custom-frontend fixture build, seeded deletion itest (D9, D13) |
| Bare `mvn` in application READMEs and keycloak-theme script; e2e README NVM/Node 18 (2) | valid, actionable | Scope extended (D11) |
| Stale ESM module draft contradicts master (3) | valid, actionable | Module draft realigned with the folded module tasks |
| Context errors (13 vs 12 call sites, dead `install_maven_wrapper`, committed jars, itest projects not committed) | contract misread / factual | Context corrected |
| Eclipse launchers use embedded Maven (2) | noise for this scope | Non-goal |
| pnpm honouring the env override for future majors (3) | unverified | Covered by the smoke run's `packageManager` scenario on every build |

**Cycle 4 (beyond the skill's 3-cycle bound, explicitly approved by the user).** Single-model: 0 blocker / 5 major / 13 minor. Cross-model (`@propose-review-1`): 1 blocker / 6 major / 3 minor. All verified findings folded:

| Finding | Class | Action |
|---|---|---|
| Second gitignore sync leaves a stale `.gitignore` checksum (blocker) | valid, actionable | Second invocation runs sync and checksum (D2) |
| Upgrade test with inline sync and in-tree template can't reproduce the bug | valid, actionable | Pass 1 with the last released template, syncs through the generated pom (D2) |
| `./pnpmw exec` fails at a root without `package.json` | valid, actionable | Scenario and smoke run use a module (spec, D13) |
| `judo.sh` stdout noise; sdkman before arg/`JUDO_MVN` validation | valid, actionable | Info to stderr, validation first (D3) |
| Concurrent template rendering races the validation | valid, actionable | Validation inside every web-root/single-actor accessor (D7) |
| Wrapper download ignores `MAVEN_ARGS`; cached Maven hides first-use | valid, actionable | Isolated `MAVEN_USER_HOME`, `MVNW_REPOURL` to local repo (D13) |
| Blank vs empty `customFrontendDir`; `customFrontendDist` validation scope | valid, actionable | Empty = off, whitespace-only = error (spec, D7) |
| Template repos need LF rules too | valid, actionable | D14 extended, renormalised |
| e2e generator gets no node/pnpm params | valid, actionable | Fragment and workflow parameters (D6) |
| Internal mirror lost on wrapper replacement | valid, actionable | `mavenRepoUrl` parameter (D1) |
| JDK not selected for direct `mvnw`/`pnpmw` | valid, actionable | README: `sdk env` / auto-env; correct error text (D4, D5) |
| Tautological baseline scenarios | valid, actionable | Explicit allow-list in the `model-build-pipeline` delta |
| mvnd mode vs helper invocations; `test:e2e` skip; actor-scoped checksum file; delete-pass order; `.nvmrc` on build; rollback sequence; `model_dir` | valid, actionable | Spec/design wording, release notes |
| Eclipse launchers embedded Maven; Playwright browser cache | trade-off | Non-goals (IDE, cache rather than tool pin) |
| ESM main specs still mention bare `mvn` commands | valid, actionable | ESM module deltas (`template-application`, `template-resources`) cover them |

**Conclusion.** Review stopped after cycle 4 by user decision. The user explicitly accepted the remaining trade-offs: (a) this upgrade runs `generate-root` twice, (b) the tracked `.gitattributes` replaces an existing one (fragment hook + release note), (c) `-F` on a fresh clone packages a placeholder web root with a warning. No unresolved blocking finding remains.

