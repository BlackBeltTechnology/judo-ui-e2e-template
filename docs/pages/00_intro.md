# Introduction

JUDO UI Playwright E2E templates and utilities — a code generation toolkit that produces complete [Playwright](https://playwright.dev/) end-to-end test projects for JUDO React frontends.

## What This Project Does

This project is part of the JUDO NG generator ecosystem. It reads a JUDO UI model (in EMF/XMI format) and generates a fully bootstrapped Playwright test project, including:

- **Playwright configuration** with sensible defaults (Chromium, retries, timeouts, HTML reporter)
- **TypeScript helpers** for API interaction, table manipulation, and general utilities
- **Auto-generated visual element identifiers** that map UI model element names to their XMI IDs, so tests can reference UI components by stable identifiers
- **Package management** via pnpm with a pre-generated lockfile

## Module Overview

```mermaid
graph TD
    subgraph "judo-ui-e2e-template"
        Template["judo-ui-playwright-e2e-template<br/><i>Handlebars templates + Java helpers</i><br/>OSGi bundle"]
        ITest["judo-ui-playwright-e2e-template-itest<br/><i>Integration tests</i>"]
        Docs["docs<br/><i>AsciiDoc documentation</i>"]
    end

    subgraph "External Dependencies"
        MetaUI["judo-meta-ui<br/><i>UI metamodel</i>"]
        GenCommons["judo-generator-commons<br/><i>Template framework</i>"]
        ReactTemplate["judo-ui-react-template<br/><i>Shared React helpers</i>"]
        RESTCommons["judo-ui-typescript-rest-commons<br/><i>REST utilities</i>"]
    end

    Template --> MetaUI
    Template --> GenCommons
    Template --> ReactTemplate
    Template --> RESTCommons
    ITest -.->|tests| Template
```

## How Generation Works

```mermaid
sequenceDiagram
    participant Plugin as judo-ui-generator-maven-plugin
    participant Manifest as playwright-e2e.yaml
    participant Helpers as Java @TemplateHelper classes
    participant HBS as Handlebars Templates
    participant Output as Generated Playwright Project

    Plugin->>Manifest: Load template manifest
    Manifest->>Plugin: List of template → output path mappings
    Plugin->>Helpers: Register PlaywrightGeneralHelper, VisualElementHelper
    Plugin->>HBS: Render each .hbs template with UI model context
    HBS->>Helpers: Call helper methods (pathName, getTsObjectExport, ...)
    Helpers-->>HBS: Return computed strings
    HBS-->>Output: Write generated .ts, .json, .env files
```

The two Java helper classes provide all the logic the templates need:

| Helper Class | Responsibility |
|-------------|---------------|
| `PlaywrightGeneralHelper` | Naming and path utilities — converts FQ names to file paths, builds API URL segments, generates test names |
| `VisualElementHelper` | Traverses the `PageContainer` → `VisualElement` tree from the UI model, filters out layout-only (`Flex`) nodes, and emits TypeScript objects mapping element names to XMI IDs |
