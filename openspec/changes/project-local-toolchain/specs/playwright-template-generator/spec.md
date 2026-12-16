## ADDED Requirements

### Requirement: Generated README SHALL NOT require global tooling

The generated actor `playwright/README.md` SHALL NOT instruct developers to install NVM, Node or pnpm globally and SHALL NOT hard-code a Node version. It SHALL run Playwright and pnpm commands through the project's pnpm wrapper (`pnpmw exec playwright test`; `./pnpmw -C <path to this module> …` from the fullstack project root).

#### Scenario: No global tooling
- **WHEN** the actor `playwright/README.md` is generated
- **THEN** it contains no `nvm`, `npm i -g` or `18.15.0`, and runs commands as `pnpmw exec playwright test` and `pnpmw exec playwright test --ui`

### Requirement: Generated README SHALL name the toolchain versions for other setups

For setups without `pnpmw` the README SHALL name the values of the `nodeVersion` and `pnpmVersion` template parameters, and SHALL use wording without versions for a parameter that is empty or unset.

#### Scenario: README with node and pnpm parameters
- **GIVEN** a generation with `nodeVersion` `18.14.2` and `pnpmVersion` `8.3.1`
- **WHEN** the actor `playwright/README.md` is generated
- **THEN** it names `Node 18.14.2` and `pnpm 8.3.1` for other setups

#### Scenario: README without node and pnpm parameters
- **GIVEN** a generation where `nodeVersion` and `pnpmVersion` are empty
- **WHEN** the actor `playwright/README.md` is generated
- **THEN** it contains no version number and no unresolved template expression, and still runs commands through `pnpmw`

### Requirement: Generated README heading

The README heading SHALL be the model name and the actor name of the generated application.

#### Scenario: README heading follows the application
- **GIVEN** the `ActionGroupTest` model and its `God` actor
- **WHEN** the actor `playwright/README.md` is generated
- **THEN** its heading is `# ActionGroupTest - God`
