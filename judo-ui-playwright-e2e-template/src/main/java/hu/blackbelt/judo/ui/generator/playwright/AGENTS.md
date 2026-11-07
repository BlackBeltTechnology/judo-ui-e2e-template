# `judo-ui-playwright-e2e-template/src/main/java/hu/blackbelt/judo/ui/generator/playwright` — `@TemplateHelper` classes callable from the Handlebars templates under `src/main/resources`

| File | Purpose |
|---|---|
| `PlaywrightGeneralHelper.java` | Derives actor-scoped names and URL paths the Handlebars templates interpolate. Exports `getNameForEnv(Application)` (`MODELNAME_APPNAME`, feeding `.env` variable names), `pathName(String fqName)` (rewrites `.`, `::`, `#`, `/` to `__` then splits camelCase to `snake_case`, lowercased), `testName(Application)`, `getActorNameForAppUrl(Application)` (`modelName/appName`), `rootPathForApp(Application)` (actor package tokens joined by `/` plus simple name; bare simple name when no package), `getActorFqNameForApiUrl(Application)`, `upperCase(String)`. Registered by `@TemplateHelper` — every method is public static and name-bound into templates, so renaming one silently breaks the `.hbs` that calls it. |
| `VisualElementHelper.java` | Emits the generated `VisualElementIds.ts` object literal from a `PageContainer` visual tree, plus name/ID derivation used across the templates. → see `VisualElementHelper.java.AGENTS.md` |
