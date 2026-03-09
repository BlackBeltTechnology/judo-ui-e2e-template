# playwright-template-itest Specification

## Purpose

Validates the Playwright E2E template generator by running it against sample JUDO UI models and verifying the generated project structure and content. This module provides integration tests that exercise the full generation pipeline.

## Architecture

The integration test module:

- Is packaged as a POM module (no Java source code)
- Contains the `ActionGroupTest` sub-module with a sample UI model (`ActionGroupTest-ui.model` in EMF XMI format)
- Uses `frontend-maven-plugin` to install Node.js 18.14.2 and pnpm 8.3.1 automatically
- Activates the `prepare-nodejs` profile by default (skip with `-DskipPrepareNodeJS`)
- Stores Node.js installation in a shared `.nodejs` directory at the project root

## Requirements

### Requirement: Node.js Environment Setup

The integration test module SHALL automatically install Node.js and pnpm when building, unless explicitly skipped.

#### Scenario: Default build installs Node.js
- **GIVEN** the `judo-ui-playwright-e2e-template-itest` module
- **WHEN** `./mvnw clean install` is run without `-DskipPrepareNodeJS`
- **THEN** Node.js 18.14.2 and pnpm 8.3.1 are installed into the `.nodejs` directory

#### Scenario: Skip Node.js installation
- **WHEN** `./mvnw clean install -DskipPrepareNodeJS` is run
- **THEN** the Node.js/pnpm installation step is skipped

### Requirement: ActionGroupTest Integration

The `ActionGroupTest` sub-module SHALL contain a valid JUDO UI model that exercises action group generation, producing a generated Playwright test project that can be inspected for correctness.

#### Scenario: Generate from ActionGroupTest model
- **GIVEN** the `ActionGroupTest-ui.model` UI model file
- **WHEN** the generator processes this model
- **THEN** a complete Playwright project is generated under `action_group_test__god/` with all expected files (config, helpers, VisualElementIds)

### Requirement: Generated Project Validity

The generated Playwright project SHALL be a valid Node.js project that can install dependencies and pass TypeScript compilation.

#### Scenario: Install generated project dependencies
- **GIVEN** a generated Playwright project
- **WHEN** `pnpm install` is run in the generated project directory
- **THEN** all dependencies are installed successfully without errors
