# Structure

## Directory Layout
```
judo-ui-e2e-template/                          # Root (Maven reactor parent)
├── pom.xml                                     # Parent POM — version management, shared plugins
├── mvnw / mvnw.cmd                             # Maven wrapper
├── .mvn/                                       # Maven wrapper config
├── .github/
│   ├── workflows/
│   │   ├── build.yml                           # Main CI: build → deploy → sonar → tag → release
│   │   ├── bump-version.yml
│   │   ├── create-release-on-master.yml
│   │   ├── create-release-tagged.yml
│   │   ├── merge-pr-tagged.yml
│   │   ├── release.yml
│   │   ├── sync-labels.yml
│   │   ├── delete-old-draft-releases.yml
│   │   ├── jira-description-to-pr.yml
│   │   └── build-dependabot.yml
│   ├── ISSUE_TEMPLATE/                         # Bug, feature, documentation templates
│   ├── CIFLOW.adoc                             # CI flow documentation
│   └── *.png                                   # CI flow diagrams
│
├── docs/                                       # Documentation module
│   ├── pom.xml
│   └── pages/
│       ├── 00_intro.adoc
│       └── 01_playwright.adoc
│
├── judo-ui-playwright-e2e-template/            # MAIN MODULE — template + helpers
│   ├── pom.xml                                 # OSGi bundle packaging
│   └── src/main/
│       ├── java/.../playwright/
│       │   ├── PlaywrightGeneralHelper.java    # App-level helpers (names, paths, URLs)
│       │   └── VisualElementHelper.java        # Element tree → TS export generation
│       └── resources/
│           ├── playwright-e2e.yaml             # Template registry
│           ├── fragment.header.hbs             # Generated source header partial
│           └── actor/playwright/
│               ├── playwright.config.ts.hbs
│               ├── env.hbs
│               ├── gitignore
│               ├── package.json.hbs
│               ├── package.json.*.fragment.hbs # Composable fragments
│               ├── pnpm-lock.yaml              # Lock file (static)
│               ├── README.md.hbs
│               ├── tests/gitkeep
│               └── helpers/
│                   ├── ApiHelper.ts.hbs
│                   ├── TableHelper.ts.hbs
│                   ├── utils.ts.hbs
│                   └── visualElementIds/
│                       └── VisualElementIds.hbs
│
└── judo-ui-playwright-e2e-template-itest/      # ITEST MODULE — generation validation
    ├── pom.xml                                 # Parent, installs Node.js/pnpm
    └── ActionGroupTest/
        ├── pom.xml
        ├── model/
        │   └── ActionGroupTest-ui.model        # Test UI model
        └── action_group_test__god/
            └── pom.xml                         # Runs generator plugin + pnpm install
```

## Key Locations
- **Java helpers**: `judo-ui-playwright-e2e-template/src/main/java/hu/blackbelt/judo/ui/generator/playwright/`
- **Templates**: `judo-ui-playwright-e2e-template/src/main/resources/actor/playwright/`
- **Template registry**: `judo-ui-playwright-e2e-template/src/main/resources/playwright-e2e.yaml`
- **Test model**: `judo-ui-playwright-e2e-template-itest/ActionGroupTest/model/ActionGroupTest-ui.model`
- **CI config**: `.github/workflows/build.yml`

## Naming Conventions
- **Maven artifacts**: `judo-ui-playwright-e2e-template` (kebab-case)
- **Java packages**: `hu.blackbelt.judo.ui.generator.playwright`
- **Template files**: `{output-name}.hbs` (e.g., `playwright.config.ts.hbs` → `playwright.config.ts`)
- **Fragment templates**: `{base}.{type}.fragment.hbs` (e.g., `package.json.scripts.fragment.hbs`)
- **Generated path names**: `__` separator, lowercase with underscores (from `pathName()` helper)
- **Model actors**: lowercase snake_case (e.g., `action_group_test__god`)

## Module Relationships
- `judo-ui-playwright-e2e-template` — library (OSGi bundle), no external dependencies at runtime
- `judo-ui-playwright-e2e-template-itest` — integration test, depends on template module via generator plugin
- `docs` — standalone documentation, no code dependencies
