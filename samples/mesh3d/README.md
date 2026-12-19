> **Sample status:** **Proof** · Not required for PR CI merge; run locally. See [samples/README.md](../README.md).

# Mesh3d sample

SceneCodec **MeshInstance3D** proof for tickets **05k** / **05o** / **05q** / **05r**: packaged `assets/scenes/mesh3d.json`
places `meshes/demo.gltf` with flat albedo overrides, a current `Camera3D`, WorldSeats-matching
`SceneEnvironment` lights, and a nested child mesh. `Scenes.load` requests MESH and preloads the
scene `albedoMap`; the host retained 3D pass draws the meshes with the scene camera/lights
(author `render()` is empty). No scene camera would keep the bag default lit seat. The sample
swaps two packaged albedo maps every two seconds by mutating `MeshInstance3D.albedoMap` (A ↔ B)
at a fixed neutral albedo.

Desktop, browser (TeaVM / gdx-teavm), Android, and iOS share the same `:game` sources. Game sources must not import
`com.badlogic.gdx` or `net.mgsx.gltf`, must not call `createModelFromLoaded` / `createInstance`, and
must not reference author `ModelBatch` / binder APIs — enforced by `Mesh3dGameNoGdxImportTest`.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).
- Android package: Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`).

This sample is a nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Assets

| Path | Role |
| --- | --- |
| `assets/scenes/mesh3d.json` | Scene with Transform3D + MeshInstance3D, nested child, Camera3D, SceneEnvironment |
| `assets/meshes/demo.gltf` | Async MESH key `meshes/demo.gltf`; references external image + bin |
| `assets/meshes/demo_basecolor.png` | Albedo map A (scene default / glTF external base color) |
| `assets/meshes/demo_checker.png` | Albedo map B (distinct checker for A↔B swap UAT) |
| `assets/meshes/demo.bin` | External geometry buffer |
| `assets/ws-ship-marker.txt` | Ship/package marker (same convention as other samples) |

## Headless tests

```bash
./gradlew -p samples/mesh3d :game:test
```

Covers Fake scene load → MESH pump → empty author `render` → host `updateAndRender` BATCH_* / map
swap, no-GDX / factory / binder source gate, black-screen COMPLETE→host-draw harness, and glTF +
scene packaging contract.

## Manual validation (desktop + web) — empty-render mesh

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.

The visible mesh must come from packaged `assets/scenes/mesh3d.json` (`Transform3D` + `MeshInstance3D`, current `Camera3D`, `SceneEnvironment`, nested child) via `Scenes.load` + host retained 3D — not from hand `createModelFromLoaded` / `createInstance` or author batch in the game main. Map A is warmed by `Scenes.load`; map B is preloaded at create so the ~2 s swap does not cold-open. After resize or rotate, the engine-owned camera viewport matches logical size.

### Desktop

```bash
./gradlew -p samples/mesh3d :desktop:run
```

**UAT checklist (desktop):**

1. Window opens titled `Mesh3d`.
2. After a short async MESH load, a shaded cube (or mesh) is visible in the center — authored by scene JSON, drawn by the host (empty `render()`).
3. Every ~2 seconds the surface pattern changes visibly between map A (base color) and map B (checker) at fixed/neutral albedo — not a warm↔cool tint-only shift.
4. Close the window cleanly (engine releases retained Models / batch; sample has no author GPU dispose).

Compile-only: `./gradlew -p samples/mesh3d :desktop:compileJava`

### Web

```bash
./gradlew -p samples/mesh3d :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/mesh3d :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`).

**UAT checklist (web):**

1. Canvas loads without requiring an embedded GLB (assets are `.gltf` + external files + scene JSON).
2. Mesh becomes visible after async MESH completes (scene-authored path; may hitch one frame on cooperative load).
3. Same ~2 s A↔B albedo-map pattern change as desktop (checker vs base color).
4. Stop the server with Ctrl+C.

### Android assemble / install smoke

```bash
./gradlew -p samples/mesh3d :android:assembleDebug
./gradlew -p samples/mesh3d :android:installDebug
```

Requires Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`). There is no `:android:run` task — launch from
the device/emulator launcher (or `adb`) after install. Same bind/draw/map-swap behaviour when MESH
completes; game main sources stay free of GDX / gdx-gltf / raw mesh factory / author batch APIs.

## Build / compile (no window)

```bash
./gradlew -p samples/mesh3d :desktop:compileJava :game:test
```
