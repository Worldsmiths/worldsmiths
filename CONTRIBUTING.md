# Contributing

**Audience:** repo founder and AI agents working in founder sessions — operational notes for changing the engine, keeping CI honest, and bumping consumer pins.

**External code contributions are not open yet.** The project is Apache-2.0, but there is no DCO/CLA and no invitation for outside pull requests until around v1. See [ADR-0001](docs/adr/0001-license-and-contributors.md). Revisit contributor terms the day the first non-founder PR is accepted.

## Build the engine

Same as the root README:

- JDK **21+**
- From the monorepo root: `./gradlew build` (Windows: `.\gradlew.bat build`)

Nested samples: `./gradlew -p samples/<name> <task>`. Proof-tier samples are not required for a green PR but should still pass the monorepo import gate on `./gradlew build`.

## Golden samples — CI allowlist

Required PR workflow (`.github/workflows/ci.yml`) exercises **goldens only**. Proof samples stay in-tree and runnable locally; they are **not** invoked by sample test/ship jobs. Canonical tier membership: [`samples/README.md`](samples/README.md).

| Tier | Samples | What CI does |
| --- | --- | --- |
| **Ship** | `snake`, `rollball` | `:game:test`, desktop/web/Android ship (reusable workflows), Snake Playwright web build |
| **Headless / compile** | `minimal` | Compile `:desktop:compileJava` only |
| **Headless / compile** | `relay` | On `build` matrix (ubuntu/macos/windows): compile + `:game:test` |
| **Headless / compile** | `additive`, `physics`, `platformer`, `shell`, `particles`, `uikit-text` | Ubuntu jobs: compile + `:game:test` |

The **`golden-summary`** aggregator job writes a markdown table of golden gates to the run summary and **fails if any required golden gate failed**. Recommended branch protection checks are documented in comments at the top of `ci.yml` (`build`, snake ship subset, `golden-summary`, etc.). Deferred iOS packaging jobs are absent from required CI.

When you change golden membership or gates, update **`samples/README.md`**, sample status banners, and **`ci.yml`** together so the allowlist cannot drift.

## Bump a consumer engine SHA pin

Games and template repos that `includeBuild` the engine should pin a **specific git commit** (or a release tag that points at one immutable SHA) for reproducible builds and for reusable workflow `engine-ref` inputs.

1. Choose the engine commit to adopt (merge to `main` or an integration branch you trust).
2. In the **consumer** repo: update the submodule path, second checkout ref, or `engine-ref` / documentation that names the SHA.
3. In reusable workflow `uses:` lines, prefer **`@v1`** (semver tag on this repo) or **`@<full-sha>`** — not a moving branch. Policy detail: [`.github/README.md`](.github/README.md).
4. Run the consumer’s CI (or locally: matching `-p` ship/test tasks) before merging the pin bump.

Example-basic and other out-of-tree consumers follow the same rule; migrating them to published Actions is a separate phase.

## CI ≠ device / simulator play

Green CI means compile, headless tests, ship archive asserts, and Snake’s automated browser check passed on GitHub-hosted runners. It is **not** evidence that Android APKs were played on hardware, that desktop `:desktop:run` was eyeball-tested, or that iOS simulators worked.

**Manual founder / human acceptance** for ship goldens:

- [`samples/snake/README.md`](samples/snake/README.md) — desktop run, browser, Android install, founder Android gate
- [`samples/rollball/README.md`](samples/rollball/README.md) — same pattern for the 3D ship sample

Headless goldens: run `:desktop:run` or platform tasks locally when a change needs visual confirmation; CI only runs `:game:test` / compile as listed above.

## Publishing and coordinates

No Maven Central or Plugin Portal publishing in this phase ([ADR-0003](docs/adr/0003-coordinates-and-publishing.md)). Do not document or wire Maven resolve paths for Worldsmiths artifacts until the pre-v1 publishing decision is recorded.

## Where to read more

- Consumer resolve + ship: root [`README.md`](README.md), [`docs/includebuild-substitutions.md`](docs/includebuild-substitutions.md)
- Reusable Actions: [`.github/README.md`](.github/README.md)
- Architecture decisions: [`docs/adr/`](docs/adr/)