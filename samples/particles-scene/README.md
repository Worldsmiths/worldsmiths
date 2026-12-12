> **Sample status:** **Proof** · Not required for PR CI merge; run locally. See [samples/README.md](../README.md).

# Particles Scene sample

SceneCodec **Emitter2D** / **Emitter3D** proof for ticket **05l**: packaged
`assets/scenes/particles-scene.json` places WORLD 2D sparks and a WORLD 3D billboard under
`Transform2D` / `Transform3D`. `Scenes.load` preloads emitter textures; the bag particle binder
creates and syncs emitters (author `render()` is empty — no `createEmitter2D` / `createEmitter3D`
glue). Bag world camera already feeds 3D particles.

Desktop, browser (TeaVM / gdx-teavm), Android, and iOS share the same `:game` sources. Game sources
must not import `com.badlogic.gdx`, must not call `createEmitter2D` / `createEmitter3D`, and must
not reference `SceneParticleBinder` — enforced by `ParticlesSceneGameNoGdxImportTest`.

The imperative bridge sample remains `samples/particles` (hand `createEmitter*`).

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).
- Android package: Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`).

This sample is a nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Assets

| Path | Role |
| --- | --- |
| `assets/scenes/particles-scene.json` | Scene with Transform2D+Emitter2D and Transform3D+Emitter3D (schemaVersion 1) |
| `assets/textures/spark.png` | Emitter texture key `textures/spark.png` (same spark as imperative particles) |
| `assets/ws-ship-marker.txt` | Ship/package marker (same convention as other samples) |

## Headless tests

```bash
./gradlew -p samples/particles-scene :game:test
```

Covers Fake scene load → CREATE/EMIT both → SET_POSITION before UPDATE → DRAW_WORLD + DRAW_3D →
unload/replace dispose, no-GDX / createEmitter* / binder source gate, and scene + texture packaging
contract.

## Manual validation (desktop + web) — scene WORLD particles

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.

WORLD 2D sparks and the WORLD 3D billboard must come from packaged
`assets/scenes/particles-scene.json` via `Scenes.load` + bag binder — not from restoring
`createEmitter2D` / `createEmitter3D` glue in the game main.

### Desktop

```bash
./gradlew -p samples/particles-scene :desktop:run
```

**UAT checklist (desktop):**

1. Window opens titled `Particles Scene`.
2. WORLD 2D sparks are visible (scene-authored Emitter2D, no createEmitter* in game main).
3. A WORLD 3D billboard particle effect is visible (scene-authored Emitter3D; bag world camera feeds 3D).
4. Close the window cleanly (engine releases scene-owned emitters; sample has no author GPU dispose).

Compile-only: `./gradlew -p samples/particles-scene :desktop:compileJava`

### Web

```bash
./gradlew -p samples/particles-scene :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/particles-scene :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`).

**UAT checklist (web):**

1. Canvas loads with packaged scene JSON + spark texture.
2. WORLD 2D sparks and WORLD 3D billboard become visible (scene-authored path).
3. Stop the server with Ctrl+C.

### Android assemble / install smoke

```bash
./gradlew -p samples/particles-scene :android:assembleDebug
./gradlew -p samples/particles-scene :android:installDebug
```

Requires Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`). There is no `:android:run` task — launch
from the device/emulator launcher (or `adb`) after install. Same bind/draw behaviour when textures
are ready; game main sources stay free of GDX / createEmitter* / binder APIs.

## Build / compile (no window)

```bash
./gradlew -p samples/particles-scene :desktop:compileJava :game:test
```
