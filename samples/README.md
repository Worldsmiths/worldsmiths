# Engine samples

Twenty-two nested Gradle projects live as flat paths `samples/<name>/` (no `proof/` subtree). Each
sample README starts with a **Sample status** banner matching the tier below.

## Golden — ship

Required PR CI compiles, tests, and ships these samples (desktop, web, Android; iOS packaging is
deferred).

| Sample | Path |
|--------|------|
| Snake | [`snake/`](snake/) |
| Rollball | [`rollball/`](rollball/) |

## Golden — headless / compile

Required PR CI compiles and/or runs headless `:game:test` (no ship job on PR for these).

| Sample | Path | PR gate |
|--------|------|---------|
| Minimal | [`minimal/`](minimal/) | compile only |
| Relay | [`relay/`](relay/) | `:game:test` |
| Additive | [`additive/`](additive/) | `:game:test` |
| Physics | [`physics/`](physics/) | `:game:test` |
| Platformer | [`platformer/`](platformer/) | `:game:test` |
| Shell | [`shell/`](shell/) | `:game:test` |
| Particles | [`particles/`](particles/) | `:game:test` |
| UiKit Text | [`uikit-text/`](uikit-text/) | `:game:test` |

## Proof

Runnable demos and ticket proofs. **Not** invoked by required PR CI sample jobs; run locally, e.g.
`./gradlew -p samples/<name> :game:test` or platform `:desktop:run` when you need a window.

| Sample | Path |
|--------|------|
| Animation | [`animation/`](animation/) |
| Async load | [`asyncload/`](asyncload/) |
| Custom shader | [`custom-shader/`](custom-shader/) |
| Flow | [`flow/`](flow/) |
| i18n | [`i18n/`](i18n/) |
| Mesh3D | [`mesh3d/`](mesh3d/) |
| Music | [`music/`](music/) |
| Net | [`net/`](net/) |
| Particles scene | [`particles-scene/`](particles-scene/) |
| PostFX | [`postfx/`](postfx/) |
| Save | [`save/`](save/) |
| Sprites | [`sprites/`](sprites/) |

## Import gate

Every sample `game/src/main/java` tree is scanned by the monorepo
`SamplesBackendsImportGateTest` under `./gradlew build` (`:runtime:ws-core:test`). Game main
sources must not import `com.badlogic.gdx`, platform backends, or `*ApplicationConfiguration`
types. Per-sample `*NoGdxImportTest` classes mirror the gate when you run `./gradlew -p
samples/<name> :game:test`.