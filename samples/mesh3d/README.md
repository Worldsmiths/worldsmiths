# Mesh3d sample

glTF **MESH** proof for ticket 05h: packaged `assets/meshes/demo.gltf` with **external**
`demo_basecolor.png`, `demo_checker.png`, and `demo.bin` (no required embedded GLB). The game
requests `AssetKind.MESH`, binds via `d3().createModelFromLoaded` after `LoadHandle` reaches
COMPLETE, draws with `ModelBatch`, and swaps two packaged albedo maps every two seconds at a fixed
neutral albedo so the visible change is the map pattern (A ↔ B), not a tint toggle.

Desktop, browser (TeaVM / gdx-teavm), Android, and iOS share the same `:game` sources. Game sources must not import
`com.badlogic.gdx` or `net.mgsx.gltf` — enforced by `Mesh3dGameNoGdxImportTest`.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).
- Android package: Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`).

This sample is a nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Assets

| Path | Role |
| --- | --- |
| `assets/meshes/demo.gltf` | Async MESH key `meshes/demo.gltf`; references external image + bin |
| `assets/meshes/demo_basecolor.png` | Albedo map A (glTF external base color) |
| `assets/meshes/demo_checker.png` | Albedo map B (distinct checker for A↔B swap UAT) |
| `assets/meshes/demo.bin` | External geometry buffer |
| `assets/ws-ship-marker.txt` | Ship/package marker (same convention as other samples) |

## Headless tests

```bash
./gradlew -p samples/mesh3d :game:test
```

Covers FakeAssets MESH → pump → COMPLETE, FakeD3 bind/draw/`SET_ALBEDO_MAP` swap, no-GDX/gltf import gate, and glTF packaging contract (both albedo PNGs).

## Manual validation (desktop + web) — AC5

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.

Both maps are sync-preloaded at create so the ~2 s swap does not cold-open. Cold `textures().preload` /
`setAlbedoMap` on a large map can hitch that frame — keep maps small or warm ahead of bind.

### Desktop

```bash
./gradlew -p samples/mesh3d :desktop:run
```

**UAT checklist (desktop):**

1. Window opens titled `Mesh3d`.
2. After a short async load, a shaded cube (or mesh) is visible in the center of the view.
3. Every ~2 seconds the surface pattern changes visibly between map A (base color) and map B (checker) at fixed/neutral albedo — not a warm↔cool tint-only shift.
4. Close the window cleanly.

Compile-only: `./gradlew -p samples/mesh3d :desktop:compileJava`

### Web

```bash
./gradlew -p samples/mesh3d :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/mesh3d :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`).

**UAT checklist (web):**

1. Canvas loads without requiring an embedded GLB (assets are `.gltf` + external files).
2. Mesh becomes visible after async MESH completes (may hitch one frame on cooperative load).
3. Same ~2 s A↔B albedo-map pattern change as desktop (checker vs base color).
4. Stop the server with Ctrl+C.

### Android assemble / install smoke — AC6 / M3

```bash
./gradlew -p samples/mesh3d :android:assembleDebug
./gradlew -p samples/mesh3d :android:installDebug
```

Requires Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`). There is no `:android:run` task — launch from
the device/emulator launcher (or `adb`) after install. Same bind/draw/map-swap behaviour when MESH
completes; game main sources stay free of GDX / gdx-gltf types.

## Build / compile (no window)

```bash
./gradlew -p samples/mesh3d :desktop:compileJava :game:test
```
