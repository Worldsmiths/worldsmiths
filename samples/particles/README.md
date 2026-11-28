# Particles sample

CPU **particle facade** proof for ticket 05c: `create` enables stock tint, starts a **world**-tagged
2D emitter (grades with the world) and an **overlay**-tagged emitter (stays sharp after post). The
engine ticks and auto-draws emitters inside `pipeline().runFrame` — game code never spams one
Sprite per particle.

Desktop, browser (TeaVM / gdx-teavm), Android, and iOS share the same `:game` sources. Game sources
must not import `com.badlogic.gdx` — enforced by `ParticlesGameNoGdxImportTest`.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).

This sample is a nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Headless tests

```bash
./gradlew -p samples/particles :game:test
```

Covers FakeParticles emit → update → DRAW_WORLD / DRAW_OVERLAY by pass tag, DIE/DISPOSE, and the
no-GDX import gate.

## Manual validation (desktop + web) — draft smoke checklist

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.

### Desktop (required)

```bash
./gradlew -p samples/particles :desktop:run
```

**UAT checklist (desktop) — draft for T2; complete human smoke in T3:**

1. Window opens titled `Particles`.
2. A large **yellow/gold** world panel shows a **cool-blue stock tint**.
3. **World sparks** near the panel participate in the tinted look (not raw white).
4. **Overlay sparks** (upper-right) and the **sharp white** HUD bar stay **untinted**.
5. Close the window cleanly.

Compile-only: `./gradlew -p samples/particles :desktop:compileJava`

### Web (if easy)

```bash
./gradlew -p samples/particles :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/particles :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`).

**UAT checklist (web) — draft:**

1. Canvas loads; world panel + world sparks show the cool-blue tint.
2. Overlay sparks and white HUD bar remain sharp / untinted.
3. Stop the server with Ctrl+C.

**CI compile/test ≠ play confirmation.** There is no GPU / screenshot CI for this sample;
`:game:test` asserts FakeParticles lifecycle/draw kinds and the import gate headlessly.

## Build / compile (no window)

```bash
./gradlew -p samples/particles :desktop:compileJava :game:test
```
