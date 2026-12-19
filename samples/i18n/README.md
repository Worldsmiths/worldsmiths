> **Sample status:** **Proof** · Not required for PR CI merge; run locally. See [samples/README.md](../README.md).

# Localization (i18n) sample

**Localization facade** proof for ticket **09**: packaged `assets/i18n/strings.csv` (`en` + `es`), `localization().load`, UiKit + one HUD `drawString` from `tr`, locale toggle (**L**) → `setLocale` → `uiKit().clear()` + rebuild. Widget ids (`i18n-toggle`, `i18n-title`, `i18n-missing`) stay stable and differ from translation keys. Key `demo.missing` is absent from the CSV so the missing label shows the `???demo.missing???` sentinel. Overlay `setViewport` passes `graphics.safeInsets()` and `graphics.density()` as `uiScale`.

Author guide: [`docs/guide/localization.md`](../../docs/guide/localization.md). Game sources must not import `com.badlogic.gdx` — enforced by `I18nGameNoGdxImportTest` and the monorepo `SamplesBackendsImportGateTest`.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`).
- Browser run: a modern Chromium-based browser (Chrome recommended).

Nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Headless tests

```bash
./gradlew -p samples/i18n :game:test
```

Windows:

```bat
.\gradlew.bat -p samples/i18n :game:test
```

Covers Fake `LOAD` / `SET_LOCALE` / `MISS`, UiKit recreate on locale toggle, resolved English/Spanish HUD banner, sentinel text, and the no-GDX import gate. **Fake ≠ visual AC.**

## Manual validation (desktop) — M1 + M2

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat`.

```bash
./gradlew -p samples/i18n :desktop:run
```

Windows:

```bat
.\gradlew.bat -p samples/i18n :desktop:run
```

### M1: Toggle locale updates UiKit and HUD

**UAT checklist:**

1. Window opens titled `Localization — ticket 09`.
2. UiKit shows English: button **Go**, title **Localization demo**, HUD line **Press L — English**.
3. Press and release **L** once — without restarting the app, button becomes **Ir**, title **Demostración i18n**, HUD **Pulse L — español**.
4. Press **L** again — English strings return (same layout, stable widget positions).
5. Close the window cleanly.

### M2: Missing-key sentinel visible

**UAT checklist:**

1. On the same desktop run, find the third UiKit label (under the title).
2. It must read **`???demo.missing???`** in both locales (key deliberately missing from `strings.csv`).
3. App must not crash when that label is shown.

**Who runs it:** human (GPU/window). **Remaining for QA:** visual confirmation of items above — not claimed by Fake alone.

## Build / compile (no window)

```bash
./gradlew -p samples/i18n :desktop:compileJava :game:test
```