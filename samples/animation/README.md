> **Sample status:** **Proof** · Not required for PR CI merge; run locally. See [samples/README.md](../README.md).

# Animation sample

**Animation facade** proof for ticket **08**: `create` starts a Transform2D position tween, a
keyed Sprite alpha play, and a Transform3D position tween. The engine ticks
`animation()` after physics and before particles; sample `update` does **not** lerp those
driven fields. 3D draws via a sample `ModelInstance` bridge that reads the live
`Transform3D` each `render`. Desktop / web share the same `:game` sources. Game sources must
not import `com.badlogic.gdx` — enforced by `AnimationGameNoGdxImportTest` and the monorepo
ban-list.

See the author guide: [`docs/guide/animation.md`](../../docs/guide/animation.md). Flipbook/UV
→ **08b**; retained 2D rotation/scale draw → **08d**; Dynamic physics bodies are not animation
targets (kinematic → **06d**).

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).

This sample is a nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Headless tests

```bash
./gradlew -p samples/animation :game:test
```

Covers Fake 2D + 3D field motion (≥60 × `1/60` `runFrame`), update-does-not-lerp, and the
no-GDX import gate. **Fake ≠ visual AC.**

## Manual validation — M1 smoke checklist (visible 2D + 3D)

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.

### Desktop (required for visual AC / M1)

```bash
./gradlew -p samples/animation :desktop:run
```

Windows:

```bat
.\gradlew.bat -p samples/animation :desktop:run
```

**UAT checklist (desktop M1):**

1. Window opens titled `Animation — tween + keyed + 3D`.
2. An orange 2D rect **eases horizontally** across the upper area (Transform2D tween — not a
   sample timer). ~8s one-shot.
3. A cyan 2D square on a **dark plate** **pulses** (keyed Sprite alpha — dims toward the plate
   then returns). Same ~8s window — watch it darken then brighten (engine writes `Sprite.a`;
   sample maps that into Draw2D color).
4. A purple **3D cube slides** left→right in the lower/center view (Transform3D + mesh bridge).
   ~8s one-shot.
5. Close the window cleanly.

Compile-only: `./gradlew -p samples/animation :desktop:compileJava`

**Remaining for QA:** human visual confirmation of items 2–4 (not claimed by Fake alone).
Demos run ~8s so you can focus the window and still catch mid-flight motion.

## Manual validation — M2 (pause freezes motion)

Host pause is **OS / application** freeze (`GdxEngineHost`), not an in-game pause key. See
[`docs/guide/lifecycle.md`](../../docs/guide/lifecycle.md).

**UAT checklist (desktop M2):**

1. Run desktop as in M1. You have ~8s of motion — focus the window, then minimize while orange /
   cyan / purple are still mid-flight (around 2–4s in is plenty).
2. **Pause:** minimize the window (or switch the app to background on Android / iOS). Desktop
   focus-loss alone does **not** pause.
3. Wait ~2 seconds while minimized/backgrounded — driven poses must **hold still** (no
   animation advance).
4. **Resume:** restore the window / foreground the app — motion continues or completes from the
   frozen pose (no snap through skipped time beyond what the next deltas apply).

**Remaining for QA:** human confirmation that mid-motion freeze holds until resume.

### Web (if easy)

```bash
./gradlew -p samples/animation :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/animation :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`).

**UAT checklist (web):** same visible motion as desktop M1 items 2–4. Tab hide / `visibilitychange`
freezes the host frame path (M2 peer). Stop the server with Ctrl+C.

**CI compile/test ≠ play confirmation.** There is no GPU / screenshot CI for this sample;
`:game:test` asserts Fake field motion and the import gate headlessly.

## Build / compile (no window)

```bash
./gradlew -p samples/animation :desktop:compileJava :game:test
```
