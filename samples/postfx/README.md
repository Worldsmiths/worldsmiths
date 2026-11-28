# Postfx sample

Stock **pipeline tint** proof for ticket 05b: `create` enables a cool-blue stock tint via
`services.pipeline().setStockTint(...)`, `render()` draws a bright world panel (receives the
tint), and `renderOverlay()` draws a sharp white HUD bar (after post — stays untinted).

**Migration note:** if an existing game enables stock tint and keeps HUD / UiKit in
`render()`, that UI will be graded with the world. Move sharp UI to `renderOverlay()`
(as this sample does). See [Pipeline](../../docs/guide/pipeline.md).

Desktop, browser (TeaVM / gdx-teavm), Android, and iOS share the same `:game` sources. Game
sources must not import `com.badlogic.gdx` — enforced by `PostfxGameNoGdxImportTest`.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).

This sample is a nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Headless tests

```bash
./gradlew -p samples/postfx :game:test
```

Covers FakePipeline world → post → overlay order after tint configure, Draw2D world/overlay
draws, and the no-GDX import gate.

## Manual validation (desktop + web) — AC3 / V3

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.

### Desktop (required)

```bash
./gradlew -p samples/postfx :desktop:run
```

**UAT checklist (desktop):**

1. Window opens titled `Postfx`.
2. A large **yellow/gold** world panel is visible in the center and clearly shows a **cool-blue
   stock tint** (panel looks bluish / cooler, not raw gold and not solid green from a multiply).
3. A **sharp white** HUD bar near the top-left stays **untinted** (no blue grade on the bar).
4. Close the window cleanly.

Compile-only: `./gradlew -p samples/postfx :desktop:compileJava`

### Web (if easy)

```bash
./gradlew -p samples/postfx :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/postfx :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`).

**UAT checklist (web):**

1. Canvas loads; world panel shows the same cool-blue tint as desktop.
2. White HUD bar remains sharp / untinted.
3. Stop the server with Ctrl+C.

**CI compile/test ≠ play confirmation.** There is no GPU / screenshot CI for this sample;
`:game:test` asserts FakePipeline order and the import gate headlessly.

## Build / compile (no window)

```bash
./gradlew -p samples/postfx :desktop:compileJava :game:test
```
