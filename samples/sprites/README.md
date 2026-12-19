> **Sample status:** **Proof** · Not required for PR CI merge; run locally. See [samples/README.md](../README.md).

# Sprites sample

Textured 2D sprites proof: packaged PNGs + scene JSON under `assets/`, loaded on create via
`scenes().load`. The backend draws retained textured quads (and one colored-rect sprite with a
null texture). The demo hero sits at cell `(2, 3)` with `hero.png`, **width 2 cells**, **rotation
90 degrees**, and a **higher layer** than the coin neighbor. A current `Camera2D` sits at the
640×480 identity center `(10, 7.5)`, zoom 1. A WORLD `Emitter2D` shares that camera with the
sprites. Overlay HUD stays pinned to the display.

Desktop, browser (TeaVM / gdx-teavm), and Android share the same `:game` sources.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).
- Android package: Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`).

This sample is a nested Gradle project. It applies `io.github.worldsmiths.engine` via `includeBuild` of the
monorepo `gradle-plugin`, and resolves `ws-core` / backends from the monorepo root with bare `includeBuild`
(ADR-0003). Game sources must not import `com.badlogic.gdx` — enforced by `SpritesGameNoGdxImportTest`.

## Assets

| Path | Role |
| --- | --- |
| `assets/scenes/demo.json` | Schema v1 scene: hero width 2 / rotation 90 / layer 1, coin, plain, WORLD sparks, current Camera2D |
| `assets/hero.png` | Texture key `hero.png` (also the WORLD emitter) |
| `assets/coin.png` | Texture key `coin.png` |
| `assets/fonts/hud.fnt` + `hud.png` | Overlay HUD font |
| `assets/ws-ship-marker.txt` | Ship/package marker (same convention as other samples) |

## Controls

- **Arrows:** pan the current camera one cell
- **Drag / swipe:** pan the camera (Android / touch)
- **Q / E:** zoom out / in (`zoom` is magnification; 1 keeps 32 logical px per cell)
- **C:** toggle `Camera2D.current` (off → identity ortho, same frame as no camera)
- **F:** enable FIT with logical 640×480 (default run is raw 1:1). Restart to return to raw.

## Headless tests

```bash
./gradlew -p samples/sprites :game:test
```

Covers FakeFiles + FakeTextures preload/CREATE recording, SceneWalk dest size / degrees / layer,
camera pan, overlay HUD, and the no-GDX import gate.

## Manual validation (desktop + web + Android)

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.

### Desktop

```bash
./gradlew -p samples/sprites :desktop:run
```

Smoke (raw 1:1): window opens titled `Sprites` → hero is twice as wide, rotated a quarter turn about the
bottom-left origin, and draws above the coin neighbor; coin stays one unrotated cell; blue colored
rect remains; overlay HUD is pinned. Right arrow pans one cell — sprites and WORLD sparks move
together; HUD does not. `C` restores the identity frame. Press `F`, then pan again under FIT
letterbox. Close window.

FIT: default window is 640×480, so FIT matches raw until the window is larger. Resize the window
after `F` to see letterbox gutters; pan/zoom still move sprites and WORLD particles together.

Compile-only (no window): `./gradlew -p samples/sprites :desktop:compileJava`

### Web

```bash
./gradlew -p samples/sprites :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/sprites :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`). Smoke: canvas shows the same posed
hero + coin + colored rect as desktop; arrows pan sprites and WORLD sparks together; HUD stays
pinned. Press `F` and resize the browser for FIT. Stop the server with Ctrl+C.

Wasm is compile-checked with the build above; JS run is the interactive smoke path.

### Android

```bash
./gradlew -p samples/sprites :android:assembleDebug
./gradlew -p samples/sprites :android:installDebug
```

Launch from device/emulator. Smoke: same posed hero, coin, and colored rect; drag pans sprites
and WORLD sparks together; overlay HUD stays pinned. Default is raw. Keyboard `F` enables FIT on
desktop/web; Android FIT AT needs a window whose size differs from 640×480 after FIT is on
(or a FIT-on-create rebuild). APK under `.worldsmiths/gen/android/build/outputs/apk/debug/`.

There is no `android:run` task.

### M12 human AT checklist (2D sprites)

Human AT only — CI does not measure this. Run on a mid Android device and in Chrome Android.

1. Put about 200 2D sprites on screen.
2. Hold that load for 60 seconds.
3. Record the device and Chrome version.
4. Pass: the run stays at 60 fps without hitching current samples.

## Build / compile (no window)

```bash
./gradlew -p samples/sprites :desktop:compileJava :game:test
```
