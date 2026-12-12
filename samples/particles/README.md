> **Sample status:** Golden — **headless / compile** · Required PR CI: `:game:test` (headless). See [samples/README.md](../README.md).

# Particles sample

CPU **particle facade** proof for ticket 05c: `create` enables stock tint, starts a **world**-tagged
2D emitter (grades with the world), an **overlay**-tagged emitter (stays sharp after post), and a
thin **3D billboard** world emitter via the same `particles()` facade. The engine ticks and
auto-draws emitters inside `pipeline().runFrame` — game code never spams one Sprite / ModelInstance
per particle.

Desktop, browser (TeaVM / gdx-teavm), Android, and iOS share the same `:game` sources. Game sources
must not import `com.badlogic.gdx` — enforced by `ParticlesGameNoGdxImportTest`.

This sample stays **raw 1:1** (no viewport scale mode). World Draw2D uses
`viewport().logicalWidth/Height` (equals the window under raw). For FIT letterbox + particle /
Draw2D content-space AT, use [`samples/postfx`](../postfx/).

See the author guide: [`docs/guide/particles.md`](../../docs/guide/particles.md). **CPU-only** —
GPU/compute sim is ticket **12b**.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).

This sample is a nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Headless tests

```bash
./gradlew -p samples/particles :game:test
```

Covers FakeParticles emit → update → DRAW_WORLD / DRAW_OVERLAY / DRAW_3D by pass tag, DIE/DISPOSE,
and the no-GDX import gate. **Fake ≠ visual AC.**

## Manual validation (desktop + web) — smoke checklist

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.

### Desktop (required for visual AC)

```bash
./gradlew -p samples/particles :desktop:run
```

**UAT checklist (desktop):**

1. Window opens titled `Particles`.
2. A large **yellow/gold** world panel shows a **cool-blue stock tint**.
3. **World sparks** near the panel participate in the tinted look (not raw white).
4. **3D billboard** sparks / smoke are visible in the world (camera-facing quads) and participate in
   the tinted world look.
5. **Overlay sparks** (upper-right) and the **sharp white** HUD bar stay **untinted**.
6. Close the window cleanly.

Compile-only: `./gradlew -p samples/particles :desktop:compileJava`

**Remaining for QA:** human visual confirmation of items 2–5 (not claimed by Fake alone).

### Web (if easy)

```bash
./gradlew -p samples/particles :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/particles :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`).

**UAT checklist (web):**

1. Canvas loads; world panel + world 2D/3D FX show the cool-blue tint.
2. Overlay sparks and white HUD bar remain sharp / untinted.
3. Stop the server with Ctrl+C.

**Remaining for QA:** human visual confirmation on web (same as desktop items 2–5).

**CI compile/test ≠ play confirmation.** There is no GPU / screenshot CI for this sample;
`:game:test` asserts FakeParticles lifecycle/draw kinds and the import gate headlessly.

## Build / compile (no window)

```bash
./gradlew -p samples/particles :desktop:compileJava :game:test
```
