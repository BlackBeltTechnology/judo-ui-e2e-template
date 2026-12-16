## ADDED Requirements

### Requirement: Generated README Content Check

After generation, the `ActionGroupTest` itest SHALL check the generated actor `playwright/README.md` (antrun in `process-sources`; the module has no JUnit), once with `node-version`/`pnpm-version` set and once with them empty, and SHALL fail the build when the README breaks the generator's no-global-tooling requirement.

#### Scenario: README names the parameter versions
- **GIVEN** the `action_group_test__god` module generated with `node-version` 18.14.2 and `pnpm-version` 8.3.1
- **WHEN** the build reaches `process-sources`
- **THEN** the check passes only if the README contains `Node 18.14.2`, `pnpm 8.3.1` and `pnpmw exec playwright test`, and none of `nvm`, `npm i -g`, `18.15.0`

#### Scenario: README without versions
- **GIVEN** the `action_group_test__god_unpinned` module generated with empty `node-version` and `pnpm-version`
- **WHEN** the build reaches `process-sources`
- **THEN** the check passes only if the README contains no version number
- **AND** the no-global-tooling, `pnpmw exec playwright test` and heading checks also pass

#### Scenario: Old README fails the check
- **GIVEN** a generator template that still recommends NVM or Node `18.15.0`
- **WHEN** the itest build runs
- **THEN** the build fails at the README check
