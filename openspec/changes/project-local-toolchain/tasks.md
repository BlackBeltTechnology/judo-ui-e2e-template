## Tasks for judo-ui-e2e-template

Part of feature: **project-local-toolchain**

## 2. judo-ui-e2e-template (rank 7)

### 2.1 Tests first
- [x] 2.1.1 Add itest test: e2e README needs no global tooling — copy harness glue from `judo-ui-playwright-e2e-template-itest/pom.xml` (add a content check after generation, e.g. an enforcer `requireFileContents`-style rule or a small verify script; the module has no JUnit); Triple: e2e itest generated with `nodeVersion`/`pnpmVersion` parameters / read the actor `playwright/README.md` / no `nvm`, `npm i -g`, `18.15.0`; commands via `pnpmw`; names the parameter versions (test-plan #TP-64). Verify it fails on the current template.

### 2.2 Implementation (D11, D6)
- [x] 2.2.1 Rewrite `actor/playwright/README.md.hbs`: drop global NVM/Node/pnpm instructions and the hard-coded Node version, run Playwright via `pnpmw exec playwright test` (same wording as the React README), and name `{{pnpmVersion}}`/`{{nodeVersion}}` for other setups. Verify TP-64 passes.
- [x] 2.2.2 Make sure the generator exposes `nodeVersion`/`pnpmVersion` to the README template (default empty → wording without versions). Verify TP-64 with and without parameters; `./mvnw clean install` green.
- [x] 2.2.3 Update `openspec/specs` deltas (`playwright-template-generator`, `playwright-template-itest`) and the directory `AGENTS.md` rows. Verify `openspec validate` in the module passes.

