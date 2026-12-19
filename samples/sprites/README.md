> **Sample status:** **Proof** · Not required for PR CI merge; run locally. See [samples/README.md](../README.md).

# Sprites sample

Textured 2D sprites proof: packaged PNGs + scene JSON under `assets/`, loaded on create via
`scenes().load`. The backend draws retained textured quads (and one colored-rect sprite with a
null texture). The demo hero sits at cell `(2, 3)` with `hero.png`, **width 2 cells**, **rotation
90 degrees**, and a **higher layer** than the coin neighbor.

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
| `assets/scenes/demo.json` | Schema v1 scene: hero width 2 / rotation 90 / layer 1, plus coin and plain sprites |
| `assets/hero.png` | Texture key `hero.png` |
| `assets/coin.png` | Texture key `coin.png` |
| `assets/ws-ship-marker.txt` | Ship/package marker (same convention as other samples) |

## Headless tests

```bash
./gradlew -p samples/sprites :game:test
```

Covers FakeFiles + FakeTextures preload/CREATE recording, SceneWalk dest size / degrees / layer,
and the no-GDX import gate.

## Manual validation (desktop + web + Android)

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.

### Desktop

```bash
./gradlew -p samples/sprites :desktop:run
```

Smoke: window opens titled `Sprites` → hero is twice as wide, rotated a quarter turn about the
bottom-left origin, and draws above the coin neighbor; coin stays one unrotated cell; blue colored
rect remains → close window.

Compile-only (no window): `./gradlew -p samples/sprites :desktop:compileJava`

### Web

```bash
./gradlew -p samples/sprites :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/sprites :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`). Smoke: canvas shows the same posed
hero + coin + colored rect as desktop. Stop the server with Ctrl+C.

Wasm is compile-checked with the build above; JS run is the interactive smoke path.

### Android

```bash
./gradlew -p samples/sprites :android:assembleDebug
./gradlew -p samples/sprites :android:installDebug
```

Launch from device/emulator. Smoke: same posed hero, coin, and colored rect. APK under
`.worldsmiths/gen/android/build/outputs/apk/debug/`.

There is no `android:run` task.

## Build / compile (no window)

```bash
./gradlew -p samples/sprites :desktop:compileJava :game:test
```
