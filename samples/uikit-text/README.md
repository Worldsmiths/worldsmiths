> **Sample status:** Golden — **headless / compile** · Required PR CI: `:game:test` (headless). See [samples/README.md](../README.md).

# UiKit Text gallery

Golden proof for **Input text / IME seat + UiKit TextField**, and the founder visual showcase for Theme skins and previously missing kit widgets. The gallery keeps a skinned HUD Panel, a name `TextField` row (`labelledBy`), sibling Toggle / Slider / CheckBox / Radio / Progress, default vertical Easy/Hard ring radios, and a Scroll-hosted page of labeled sections. New skins: default / ghost / selected / disabled / icon / icon-tint Buttons; default white and tinted Images; RECT and CIRCLE ColorRects; a horizontal wrap chip RadioGroup beside the default rings; unset white Label plus caption, banner, practice, and explicit color/fill Labels. Previously missing widgets: HBox, Spacer, Dropdown, List, Tabs, ModalOverlay, and a bottom-docked strip. Author loop polls `UiActions` → `UiPointers` → `UiText.poll` once per frame; overlay layout/draw uses graphics size + `safeInsets()` + `graphics.density()` as `uiScale` so every leaf keeps a similar physical size on desktop and Android.

Author guides: [`docs/guide/uikit.md`](../../docs/guide/uikit.md) (TextField / UiText, Theme variations, ColorRect, Image tint, Radio wrap, Label skins), [`input.md`](../../docs/guide/input.md) (platform text matrix). Game sources must not import `com.badlogic.gdx` — enforced by `UiKitTextGameNoGdxImportTest` and the monorepo `SamplesBackendsImportGateTest`.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`).
- Browser run: a modern Chromium-based browser (Chrome recommended).
- Android package: Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`).

Nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003). Desktop, web, and Android share the same `:game` sources (iOS launcher optional).

## Assets

| Path | Role |
| --- | --- |
| `assets/i18n/strings.csv` | Gallery labels |
| `assets/fonts/hud.fnt` (+ `hud.png`) | UiKit measure / paint font |
| `assets/ui/panel.png` | Theme Panel nine-slice skin |
| `assets/ui/gallery-icon.png` | Button icon and Image proof texture |
| `assets/ws-ship-marker.txt` | Ship/package marker |

## Headless tests

```bash
./gradlew -p samples/uikit-text :game:test
```

Windows:

```bat
.\gradlew.bat -p samples/uikit-text :game:test
```

Covers Fake focus → type → value / `Kind.TEXT` / `DRAW_TEXTFIELD` with sibling widgets present, Fake CREATE ids for the skin sections and previously missing widgets, Fake selection / Home / End / Delete / field scroll / hold-repeat, NoGdx gate, and packaging contract. **Fake ≠ visual AC.** Packaging assemble alone is **not** Done — see human smoke below. Android OSK often cannot produce Home, End, or Delete.

## Manual smoke (AC9 / V9 / M1–M3) — human required

From the monorepo / worktree root that contains `samples/uikit-text`. On Windows use `.\gradlew.bat`.

Desktop `.\gradlew.bat -p samples/uikit-text :desktop:run` is the founder visual check for the new skins and the previously missing widgets. Scroll the gallery and confirm Buttons, Images, ColorRects, wrap chips, Label skins, HBox, Spacer, Dropdown, List, Tabs, ModalOverlay, and the docked strip. The same desktop run still covers the TextField smoke in M1.

**Done criteria:** each of M1–M3 signed by a human. `:desktop:compileJava`, `:web:gdx_teavm_web_js_build`, or `:android:assembleDebug` alone does **not** satisfy Done.

### M1: Desktop Unicode typing

```bash
./gradlew -p samples/uikit-text :desktop:run
```

Windows:

```bat
.\gradlew.bat -p samples/uikit-text :desktop:run
```

1. Window opens titled `UiKit Text — gallery`.
2. Focus the **Name** TextField (starts focused; Tab / label click also work).
3. Type `café` on the hardware keyboard.
4. The field shows `café`. Sibling Toggle / Slider / CheckBox / Radio / Progress remain visible. Easy sits above Hard as ring radios.

**Who runs it:** human (real keyboard / desktop window).

### M2: Chromium canvas typing

```bash
./gradlew -p samples/uikit-text :web:gdx_teavm_web_js_build
# optional live server:
./gradlew -p samples/uikit-text :web:gdx_teavm_web_js_run
```

1. Open in Chromium; **click the canvas** so it has keyboard focus.
2. With the Name field focused, type `Hello`.
3. The field shows `Hello`.
4. Press Backspace — the last character is deleted (`Hell`).
5. Docs / platform matrix do **not** claim a soft keyboard (OSK N/A on web).

**Who runs it:** human (Chromium).

### M3: Android soft keyboard show / type / dismiss

```bash
./gradlew -p samples/uikit-text :android:assembleDebug
# optional:
./gradlew -p samples/uikit-text :android:installDebug
```

There is no `:android:run` task — launch from the device/emulator after install. APK: `.worldsmiths/gen/android/build/outputs/apk/debug/`.

1. Focus the Name TextField — soft keyboard becomes visible.
2. Type characters — they appear in the field.
3. Move focus away (Tab / another control) — soft keyboard hides.

**Who runs it:** human (device/emulator; no device farm in CI). The Android on-screen keyboard is not claimed to produce Home, End, or Delete.

### Remaining hardware check (not signed by headless tests)

Founder smoke still needs desktop `café`, Chromium typing, and Android OSK show/type/dismiss (M1–M3), plus hardware click-to-caret, Shift selection, Home, End, Delete, field scroll, and hold-repeat. Do not treat `:game:test` as that play gate.

## Packaging checklist (assemble ≠ Done)

Settings declare `desktop`, `web`, and `android` (asserted by `UiKitTextPackagingContractTest`). Assemble proves packaging wires; it does **not** replace M1–M3.

```bash
./gradlew -p samples/uikit-text :desktop:compileJava :game:test
./gradlew -p samples/uikit-text :web:gdx_teavm_web_js_build
./gradlew -p samples/uikit-text :android:assembleDebug
```
