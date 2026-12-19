> **Sample status:** Golden — **headless / compile** · Required PR CI: `:game:test` (headless). See [samples/README.md](../README.md).

# Additive sample

Multi-root scene proof for ticket 03b: base → additive chunk → pack+instance ×2 → thin overlay →
selective unload → cascade replace via `services.scenes()`. SPACE / ENTER / touch advances one hop
per rising edge. Packaged JSON under `assets/scenes/` (base, chunk, prefab, overlay, next).
Retained 2D honors unused JSON scale: prefab `0.5` dest is half a cell; overlay banner
`2.0×0.4` dest is 64×12.8 px. Grafted prefabs sit at the spawn pose plus local cells (spawn
`(1.0, 0.5)`). Headless child-count checks stay the Done gate.

Desktop, browser (TeaVM / gdx-teavm), and Android share the same `:game` sources. Thin
`*Backend.start` / `attach` shells drive one shared `GdxEngineHost`, which draws all
`scenes().roots()`. Headless `:game:test` under FakeEngineServices is the Done gate.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).
- Android package: Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`).

This sample is a nested Gradle project. It applies `io.github.worldsmiths.engine` via `includeBuild` of the
monorepo `gradle-plugin`, and resolves `ws-core` / backends from the monorepo root with bare `includeBuild`
(ADR-0003). Game sources must not import `com.badlogic.gdx` — enforced by `AdditiveGameNoGdxImportTest`.

## Assets

| Path | Role |
| --- | --- |
| `assets/scenes/base.json` | Base world (initial `scenes().load`) — blue ground + spawn |
| `assets/scenes/chunk.json` | Additive sibling root — teal tile |
| `assets/scenes/prefab.json` | Packed prefab — magenta body (instance ×2 under spawn) |
| `assets/scenes/overlay.json` | Thin additive overlay — yellow banner |
| `assets/scenes/next.json` | Cascade replace target — orange finish |
| `assets/ws-ship-marker.txt` | Ship/package marker (same convention as other samples) |

## Headless tests

```bash
./gradlew -p samples/additive :game:test
```

Covers FakeFiles seed + FakeInput hop matrix (chunk / pack+instance / overlay / selective unload /
cascade), base survival until cascade, and the no-GDX import gate.

## Manual smoke (desktop + web + Android)

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.

- [ ] **Desktop:** `./gradlew -p samples/additive :desktop:run` — blue base → SPACE teal chunk → SPACE magenta prefabs (half-cell dest from scale 0.5) → SPACE yellow overlay (banner dest 2.0×0.4 cells) → SPACE base alone → SPACE orange next → close
- [ ] **Web:** `./gradlew -p samples/additive :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build` then `:web:gdx_teavm_web_js_run` — same hop colors in the browser URL Gradle prints
- [ ] **Android:** `./gradlew -p samples/additive :android:assembleDebug` then `:android:installDebug` — launch from device/emulator; same hop colors (APK under `.worldsmiths/gen/android/build/outputs/apk/debug/`)
- [ ] Touch / ENTER also advance one hop per rising edge (same as SPACE)
- [ ] After selective unload, only the blue base remains (no teal / magenta / yellow)
- [ ] Final hop leaves only the orange next scene (cascade wiped every prior root)

## Build / compile (no window)

```bash
./gradlew -p samples/additive :game:test
```
