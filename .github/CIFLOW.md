# Development Version and Branch Handling

This document describes the branching strategy, version numbering, and CI/CD automation for the judo-ui-e2e-template project. The workflow is based on GitFlow and is fully automated via GitHub Actions.

## Branches

The project follows a GitFlow-based branching model. Each branch type has a specific role in the development and release lifecycle:

| Branch Pattern | Purpose | Based On |
|----------------|---------|----------|
| `develop` | Active development — contains latest sources of the current version | — |
| `feature/JNG-<N>_summary` | New features for the current version | `develop` |
| `release/<version>` (e.g. `1.0-beta1`) | Stabilization before release; `release/` prefix reserved for CI | `develop` |
| `bugfix/JNG-<N>_summary` | Fixes applied to release branches (must also be merged forward to newer versions) | release branch |
| `support/JNG-<N>_summary` | Minor changes to a previous release | release branch |
| `hotfix/JNG-<N>_summary` | Urgent fixes applied to both release and master | `master` |
| `master` | Latest stable released version | release branch |
| `increment/*` | Auto-generated version increment branches (merged automatically after CI build) | `develop` |

### Branch Flow

```mermaid
gitGraph
    commit id: "init"
    branch develop order: 1
    commit id: "dev-1"
    branch feature/JNG-1 order: 2
    commit id: "feat-1"
    commit id: "feat-2"
    checkout develop
    merge feature/JNG-1 id: "merge-feat-1"
    branch feature/JNG-2 order: 3
    commit id: "feat-3"
    checkout develop
    merge feature/JNG-2 id: "merge-feat-2"
    branch release/1.0-beta1 order: 4
    commit id: "rc-1"
    branch bugfix/JNG-4 order: 5
    commit id: "bugfix-1"
    checkout release/1.0-beta1
    merge bugfix/JNG-4 id: "merge-bugfix"
    checkout develop
    merge release/1.0-beta1 id: "merge-release"
    checkout master
    merge release/1.0-beta1 id: "release-1.0"
```

## Version Numbers

Versions follow semantic versioning with specific rules per branch type:

| Branch | Version Rule |
|--------|-------------|
| `feature/*` | No version change — inherits from `develop` |
| `develop` | Minor version (2nd number) incremented when a release branch is created |
| `bugfix/*` | No version change — applied on release branches before merging to master |
| `support/*` | Patch version (3rd number) incremented when branch is created |
| `hotfix/*` | Hotfix version (4th number) incremented when branch is created |

> **Note:** On CI, snapshot versions use the format `major.minor.patch.yyyyMMdd_HHmmss_commitId_branchName` (e.g. `1.0.0.20260202_144548_0fc3c7ef_develop`). Release versions use plain `major.minor.patch`.

## GitHub Actions Workflows

The CI/CD pipeline consists of several interconnected GitHub Actions workflows. Here is how they relate to each other:

```mermaid
flowchart TD
    subgraph Triggers
        push[Push to develop]
        pr[PR to develop / master / increment / release]
        manual[Manual trigger]
        tag[Push merge-pr/* tag]
        masterPush[Push to master]
    end

    subgraph Workflows
        build[build.yml]
        mergePR[merge-pr-tagged.yml]
        createRelease[create-release-on-master.yml]
        release[release.yml]
    end

    push --> build
    pr --> build
    manual --> release
    tag --> mergePR
    masterPush --> createRelease

    build -->|creates merge-pr tag| mergePR
    mergePR -->|merges to master| createRelease
    mergePR -->|squashes to develop| build
    release -->|creates PRs| build
```

### build.yml — Main Build Workflow

This is the primary workflow, triggered on pushes to `develop` and pull requests targeting `develop`, `master`, `increment/*`, or `release/*` branches.

```mermaid
flowchart LR
    A[Determine version] --> B[Build & deploy to Nexus]
    B --> C[Create git tag v-version]
    C --> D{Branch type?}
    D -->|increment/*, release/*| E[Create merge-pr tag]
    E --> F[Trigger merge-pr-tagged.yml]
    D -->|develop| G[Build changelog]
    G --> H[Create GitHub pre-release]
```

**Version calculation:**
- For `master` and `release/*`: uses the version from `pom.xml` (without `-SNAPSHOT`)
- For `develop` and `increment/*`: appends `date_commitId_branchName` qualifier

### merge-pr-tagged.yml

Triggered when a `merge-pr/*` tag is pushed. Decides how to integrate changes based on the version format:

```mermaid
flowchart TD
    A[Get version from tag] --> B{Version format?}
    B -->|major.minor.patch| C[Merge PR to master]
    C --> D[Trigger create-release-on-master.yml]
    B -->|snapshot format| E[Squash PR to develop]
    E --> F[Trigger build.yml]
    G[Delete merge-pr tag] --> H[Done]
    D --> G
    F --> G
```

### create-release-on-master.yml

Triggered on push to `master`. Creates the final GitHub release with a generated changelog.

### release.yml

Triggered manually with an optional version input. Creates two pull requests:

```mermaid
flowchart TD
    A{Version input?} -->|auto| B[Read version from pom.xml]
    A -->|specified| C[Use given version]
    B --> D[Calculate next version]
    C --> D
    D --> E[Create PR to master with release version]
    D --> F[Create PR to develop with next version]
    E --> G[Triggers build.yml]
    F --> H[Triggers build.yml]
```

## How to Develop

Issue tracking uses [JIRA](https://blackbelt.atlassian.net/jira/dashboards).

> **Important:** There is no commit without a ticket number. Every pull request or commit must include `JNG-xxx` in the commit message.
