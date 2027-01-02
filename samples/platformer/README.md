> **Sample status:** Golden — **headless / compile** · Required PR CI: `:game:test` (headless). See [samples/README.md](../README.md).

# Platformer sample

Scene-authored 2D gameplay proof for the scene-physics increment: `create` loads
`scenes/platformer.json` (floor, kinematic moving platform, `CharacterBody2D` player, `Area2D`
coin, current `Camera2D`). The author loop finds `player`, sets `velocityX` from `move_right` /
`move_left`, jumps on `grounded`, polls coin `justEntered` for score once, and casts a downward
ray of length 2 with the ground mask. Retained sprites use origin at half size so dest centers
sit on body centers. Overlay HUD shows score and the ray result. Game sources must not import
`com.badlogic.gdx` — enforced by `PlatformerGameNoGdxImportTest`.

See the author guide: [`docs/guide/physics.md`](../../docs/guide/physics.md).

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).
- Android package: Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`).
- iOS is compile-only (`:ios` packaging). Desktop / web / Android share the same `:game` sources.

This sample is a nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Assets

| Path | Role |
| --- | --- |
| `assets/scenes/platformer.json` | Floor, kinematic platform, player, coin, camera |
| `assets/fonts/hud.fnt` + `hud.png` | Overlay HUD font |
| `assets/ws-ship-marker.txt` | Ship/package marker |

## Controls

- **Move:** Left / Right arrows, `A` / `D`, or gamepad D-pad
- **Jump:** Space, Up, `W`, or gamepad A (only when grounded)

## Headless tests

```bash
./gradlew -p samples/platformer :game:test
```

Covers scene load, four live bodies, rest/grounded, jump, platform motion, coin score once,
downward ray, sprite-body alignment, overlay HUD, and the no-GDX import gate. **Fake ≠ visual AC.**

## Manual validation (desktop + web + Android) — M1–M3

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.
Human AT only — the agent does not run windowed or device play.

### M1: Desktop

```bash
./gradlew -p samples/platformer :desktop:run
```

Windows:

```bat
.\gradlew.bat -p samples/platformer :desktop:run
```

**Checklist (desktop):**

1. Window opens titled `Platformer`.
2. Player falls and **rests on the floor**.
3. **Jump** (Space / Up) leaves the floor, then the player lands and rests again.
4. The **platform moves** horizontally.
5. Walk right into the **coin**; score becomes **1** and stays 1 while overlapping.
6. Overlay HUD shows **score** or the **ray** result and is readable.
7. Player and coin sprites sit on their body centers.
8. Close the window cleanly.

Compile-only: `./gradlew -p samples/platformer :desktop:compileJava`

### M2: Web

```bash
./gradlew -p samples/platformer :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/platformer :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`). Click the canvas for keyboard focus.

**Checklist (web):** same jump/rest, moving platform, coin collect, and readable HUD as desktop
items 2–6. Stop the server with Ctrl+C.

### M3: Android

```bash
./gradlew -p samples/platformer :android:assembleDebug
./gradlew -p samples/platformer :android:installDebug
```

Launch from the device/emulator. There is no `android:run` task. APK under
`.worldsmiths/gen/android/build/outputs/apk/debug/`.

**Checklist (Android):** same jump/rest, moving platform, coin collect, and readable HUD. Hold
the left third of the screen to move left, the right third to move right, and tap the middle
third to jump.

### iOS (compile-only)

```bash
./gradlew -p samples/platformer :ios:compileJava
```

iOS device CI is out of scope for this slice.

**CI compile/test ≠ play confirmation.** There is no GPU / screenshot CI for this sample;
`:game:test` asserts Fake scene physics and the import gate headlessly.

## Build / compile (no window)

```bash
./gradlew -p samples/platformer :desktop:compileJava :game:test
```
