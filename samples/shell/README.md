> **Sample status:** Golden — **headless / compile** · Required PR CI: `:game:test` (headless). See [samples/README.md](../README.md).

# Shell sample

**Product-shell** proof for ticket **11** / UiKit basics chrome: padded skinned HUD Panel title, menu VBox (Play / Settings), Settings inside `settings-modal` with music/volume in a two-column Grid (Toggle + Slider `labelledBy`, stub save floats) plus CheckBox / difficulty Dropdown / locale control, bottom-docked Image+ProgressBar. Locale toggle → `setLocale` → `save` put/flush → `refreshLocalized`. Escape / Android Back / pad B close an open dropdown first, then Settings. Play → `scenes().load` gameplay with UiKit clear on hop. `UiActions.poll` runs only in menu/Settings mode. UiKit draws from `renderOverlay` using graphics width/height (not FIT logical), `graphics.safeInsets()`, and `graphics.density()` as `uiScale`. Menu HUD, Play/Settings, and the docked strip load from `ui/menu.json`; hidden Settings attaches from `ui/settings.json`; look loads from `ui/theme.json`. Java still applies save-backed Settings values after attach. Closing Settings still hides `settings-modal`.

Author guides: [`docs/guide/uikit.md`](../../docs/guide/uikit.md), [`localization.md`](../../docs/guide/localization.md), [`input.md`](../../docs/guide/input.md), [`scene-flow.md`](../../docs/guide/scene-flow.md). Game sources must not import `com.badlogic.gdx` — enforced by `ShellGameNoGdxImportTest` and the monorepo `SamplesBackendsImportGateTest`.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`).
- Browser run: a modern Chromium-based browser (Chrome recommended).
- Android package: Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`).

Nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003). Desktop, web, and Android share the same `:game` sources (iOS launcher optional).

## Assets

| Path | Role |
| --- | --- |
| `assets/i18n/strings.csv` | `en` + `es` shell strings |
| `assets/scenes/menu.json` | Menu world scene (sprite backdrop; no widgets) |
| `assets/scenes/gameplay.json` | Gameplay scene after Play |
| `assets/fonts/hud.fnt` (+ `hud.png`) | UiKit / HUD font |
| `assets/ui/hud-icon.png` | Bottom chrome Image and Play Button icon |
| `assets/ui/panel.png` | Theme Panel nine-slice skin (32×32; 8-texel borders) |
| `assets/ui/menu.json` | Overlay menu HUD, Play/Settings, and docked strip |
| `assets/ui/settings.json` | Hidden Settings modal attached after menu load |
| `assets/ui/theme.json` | Ghost Button variation and Panel nine-slice look |
| `assets/ws-ship-marker.txt` | Ship/package marker |

## Headless tests

```bash
./gradlew -p samples/shell :game:test
```

Windows:

```bat
.\gradlew.bat -p samples/shell :game:test
```

Covers Fake focus/accept → gameplay, pointer Play, locale+save restore across bags, gameplay no menu poll, clear on hop, overlay viewport hook, NoGdx gate, and packaging contract. **Fake ≠ visual AC.**

## Manual validation (desktop) — M1–M3 + M13 skinned Panel

From the monorepo / worktree root that contains `samples/shell`. On Windows use `.\gradlew.bat`.

```bash
./gradlew -p samples/shell :desktop:run
```

Preferences store: LibGDX Preferences name used by the engine Save seat (locale key `locale`). Relaunch the desktop app after a locale toggle to confirm restore (M2).

### M1: Menu focus, activate, Play → gameplay

1. Window opens titled `Shell — ticket 11`.
2. Top HUD Panel shows the localized title with nine-slice chrome (corners should not look stretched).
3. Tab / arrows move focus between **Play** and **Settings**.
4. Enter/Space on **Play** loads the green gameplay scene; menu chrome is gone.

### M2: Settings locale persists across relaunch

1. Focus **Settings**, activate — dialog opens with Settings controls inside `settings-modal`; locale toggle shows **Español** when English; music/volume sit in a two-column Grid.
2. Activate the locale toggle — strings switch (e.g. **Jugar** / **Ajustes**) and locale is flushed. Escape, Android Back, or pad B closes the dialog.
3. Quit and relaunch — menu shows the restored locale before interaction.

### M3: Pointer Play and modal capture

1. Open Settings; click the dimmed menu Play — Play underneath must not start gameplay. Tab stays inside the dialog.
2. Close Settings with Escape / Back / pad B, then click **Play** — gameplay becomes current.

### M13: Skinned Panel visual smoke (human)

1. On menu (and Settings), inspect the top HUD Panel: corners keep their texel inset; edges stretch; UI remains usable.
2. Click the **Volume** label — Slider focuses without jumping value; drag still works.

**Who runs it:** human (GPU/window) when no display is available to the agent.

## Packaging checklist (web / Android) — M4

Settings declare `desktop`, `web`, and `android` (asserted by `ShellPackagingContractTest`). From monorepo root:

### Web assemble (optional browser run)

```bash
./gradlew -p samples/shell :web:gdx_teavm_web_js_build
# optional live server:
./gradlew -p samples/shell :web:gdx_teavm_web_js_run
```

### Android assemble (optional device install)

```bash
./gradlew -p samples/shell :android:assembleDebug
# optional:
./gradlew -p samples/shell :android:installDebug
```

There is no `:android:run` task — launch from the device/emulator after install. APK output: `.worldsmiths/gen/android/build/outputs/apk/debug/`. Real device/browser smoke is human-owned; agent Done is settings assert + this checklist.

## Build / compile (no window)

```bash
./gradlew -p samples/shell :desktop:compileJava :game:test
```
