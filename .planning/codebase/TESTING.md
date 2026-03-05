# Testing

## Test Strategy
This project uses **integration testing via code generation** — the itest module runs the generator against a real UI model and validates the output compiles/installs.

## Integration Test Structure

### Module: `judo-ui-playwright-e2e-template-itest`
- Located at `judo-ui-playwright-e2e-template-itest/`
- Uses `ActionGroupTest-ui.model` as the test UI model
- Tests one actor: `God` (FQ name: `God`, shortname: `god`)

### How It Works
1. `frontend-maven-plugin` installs Node.js 18.14.2 + pnpm 8.3.1 (in `prepare-nodejs` profile)
2. `judo-ui-generator-maven-plugin` runs with:
   - Template: `judo-ui-playwright-e2e-template` (this project)
   - Type: `playwright-e2e`
   - Model: `ActionGroupTest-ui.model`
   - Actor: `God`
   - Scans: `judo.generator.commons`, `judo.ui.generator.react`, `judo.ui.generator.typescript.rest.commons`, `judo.ui.generator.playwright`
3. Generated output goes to `target/playwright/`
4. `pnpm install` runs on the generated code to verify `package.json` validity

### What Gets Validated
- Templates render without errors
- Generated `package.json` is valid (pnpm install succeeds)
- Generated TypeScript compiles (implicit through pnpm install of typed dependencies)

### What Is NOT Tested
- No unit tests for Java helper methods
- No runtime execution of generated Playwright tests
- No snapshot/golden-file comparison of generated output

## Generated Test Framework

### Playwright Configuration (from template)
- Test directory: `./tests`
- Fully parallel execution
- 4 retries
- 2 workers on CI
- HTML reporter
- Chromium only (Firefox/WebKit commented out)
- 4-minute test timeout, 10-second action timeout, 5-second expect timeout
- Trace capture on first retry

### Test Data Strategy
- `TEST_DATA_PREFIX = 'X_TEST_'` — convention for prefixing test data
- `@faker-js/faker` available for generating test data

## Coverage
- JaCoCo configured in parent POM for Java code coverage
- SonarQube integration for metrics (runs on `develop` branch)
- No TypeScript/generated code coverage tracking
