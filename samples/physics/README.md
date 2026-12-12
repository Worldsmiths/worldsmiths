> **Sample status:** Golden — **headless / compile** · Required PR CI: `:game:test` (headless). See [samples/README.md](../README.md).

# Physics sample

**Physics facade** proof for ticket **06**: `create` builds a STATIC floor and two DYNAMIC crates
bound to live `Transform2D`, applies forces only in `update`, and lets the engine fixed-step +
writeback before world draw. Bodies are drawn as Draw2D AABBs centered on each transform (matching
physics). Desktop / web share the same `:game` sources. Game sources must not import
`com.badlogic.gdx` — enforced by `PhysicsGameNoGdxImportTest`.

See the author guide: [`docs/guide/physics.md`](../../docs/guide/physics.md). **2D only** — 3D
bodies are backlog **06b** (do not treat this sample as closing 06b).

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).
- Desktop native collide/rest needs classic Box2D natives (shipped with the desktop target).

This sample is a nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Headless tests

```bash
./gradlew -p samples/physics :game:test
```

Covers Fake collide-then-rest on demo transforms (≥120 × `1/60` `runFrame`) and the no-GDX import
gate. **Fake ≠ visual AC.**

## Manual validation (desktop + web) — M1 smoke checklist

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.

### Desktop (required for visual AC / M1)

```bash
./gradlew -p samples/physics :desktop:run
```

Windows:

```bat
.\gradlew.bat -p samples/physics :desktop:run
```

**UAT checklist (desktop M1):**

1. Window opens titled `Physics — collide then rest`.
2. A wide floor bar is visible near the bottom of the view (same size as the STATIC collider).
3. Two colored crates (orange + blue) fall, **collide with each other and/or the floor**, then
   **come to rest on that wide bar** (no continuous bounce / slide; no extra 1-cell floor square).
4. Close the window cleanly.

Compile-only: `./gradlew -p samples/physics :desktop:compileJava`

**Remaining for QA:** human visual confirmation of items 2–3 (not claimed by Fake alone).

### Web (if easy)

```bash
./gradlew -p samples/physics :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/physics :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`).

**UAT checklist (web):**

1. Canvas loads; floor + two crates visible.
2. Crates collide then rest on the floor (same as desktop items 2–3).
3. Stop the server with Ctrl+C.

**Remaining for QA:** human visual confirmation on web (same as desktop items 2–3).

**CI compile/test ≠ play confirmation.** There is no GPU / screenshot CI for this sample;
`:game:test` asserts Fake collide/rest and the import gate headlessly.

## Build / compile (no window)

```bash
./gradlew -p samples/physics :desktop:compileJava :game:test
```
