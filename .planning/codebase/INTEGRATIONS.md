# Integrations

## Internal JUDO Ecosystem Dependencies

### JUDO Meta UI Model
- **What**: EMF-based UI metamodel providing `Application`, `PageContainer`, `VisualElement`, `Container`, `Table`, `Button`, `TabController`, `ButtonGroup`, `Filter`, `Column`, etc.
- **How**: Java helpers traverse the model tree to extract element IDs (`getXMIID()`), names, and hierarchy for code generation
- **Artifact**: `hu.blackbelt.judo.meta:hu.blackbelt.judo.meta.ui.model`

### JUDO UI Generator Maven Plugin
- **What**: Maven plugin that drives Handlebars template execution against a UI model
- **How**: Configured in itest pom with `<type>playwright-e2e</type>`, scans helper packages, processes templates per actor/application
- **Artifact**: `hu.blackbelt.judo.meta:judo-ui-generator-maven-plugin`

### JUDO Generator Commons
- **What**: Shared generator infrastructure — `@TemplateHelper`, `StringHelper`, annotation scanning
- **Package scanned**: `hu.blackbelt.judo.generator.commons`

### JUDO UI React Template
- **What**: Provides `UiTableHelper` used by `PlaywrightGeneralHelper` (table column utilities)
- **Package scanned**: `hu.blackbelt.judo.ui.generator.react`

### JUDO UI TypeScript REST Commons
- **What**: Provides `UiCommonsHelper` for REST parameter naming
- **Package scanned**: `hu.blackbelt.judo.ui.generator.typescript.rest.commons`

## External Services (Generated Code)

### Application Under Test
- Generated tests target a JUDO application at `APP_URL` (default `http://localhost:8181`)
- API interactions use regex matching on REST endpoints: `{APP_URL}/api/{actorFqName}/...`
- Endpoint patterns: `~get`, `~list`, `~range`, `~template`, `~validate`

## CI/CD

### GitHub Actions
- Runs on self-hosted `judong` runner
- Build workflow: Maven build + deploy to Nexus + SonarQube + version tagging
- Deploys to: `https://nexus.judo.technology/repository/maven-judong-snapshots/`
- Discord notifications via webhook

### Nexus
- **Mirror**: `https://nexus.judo.technology/repository/maven-judong/`
- **Deploy target**: `maven-judong-snapshots`

## No External Databases or Auth Providers
This is a template/generator project — it doesn't connect to databases or auth systems directly. The *generated* test code interacts with whatever JUDO application is running.
