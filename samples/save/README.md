> **Sample status:** **Proof** · Not required for PR CI merge; run locally. See [samples/README.md](../README.md).

# Save sample

**Save facade** proof for ticket **10**: packaged `assets/i18n/strings.csv` (`en` + `es`), restore `locale` + `progress` from `EngineServices.save()` on create, mutate with **L** (locale) / **P** (progress), flush with **S** (Save) and `pause()`. Game-owned keys only: `locale`, `progress`. Payload stays Preferences-small (one string + one int). Overlay `setViewport` passes `graphics.safeInsets()` and `graphics.density()` as `uiScale`.

Author guide: [`docs/guide/save.md`](../../docs/guide/save.md). Game sources must not import `com.badlogic.gdx` — enforced by `SaveGameNoGdxImportTest` and the monorepo `SamplesBackendsImportGateTest`.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`).
- Browser run: a modern Chromium-based browser (Chrome recommended).

Nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Headless tests

```bash
./gradlew -p samples/save :game:test
```

Windows:

```bat
.\gradlew.bat -p samples/save :game:test
```

Covers empty-store defaults, two-session restore via a shared Fake durable map, unflushed isolation, pause→flush, and the no-GDX import gate. **Fake ≠ visual AC.**

Two-session share pattern (same as T1 Fake API):

```java
Map<String, Object> durable = new HashMap<>();
FakeEngineServices bagA = new FakeEngineServices(durable);
// ... put + flush ...
FakeEngineServices bagB = new FakeEngineServices(durable); // cold-start equivalent
```

## Manual validation (desktop) — M1 + M2 + M3

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat`.

```bash
./gradlew -p samples/save :desktop:run
```

Windows:

```bat
.\gradlew.bat -p samples/save :desktop:run
```

Engine Preferences store name is forced to `io.github.worldsmiths.core.save` (see the save guide).

### Desktop smoke checklist

1. **M2 — first launch defaults:** Window opens titled `Save — ticket 10`. Locale English, HUD progress **0**. No missing-key crash.
2. Press **L** once → Spanish strings. Press **P** three times → progress **3**. Press **S** (Save) to flush.
3. **M1 — relaunch restore:** Quit cleanly and run `:desktop:run` again. Active locale is Spanish and progress shows **3**.
4. **M3 — unflushed lost:** Change locale/progress with **L**/**P** but do **not** press **S** and do **not** let the window lose focus / pause (pause flushes). Kill the process (Task Manager / force quit) so pause never runs. Relaunch — only previously flushed values (or defaults) appear.
5. Close the window cleanly after a flush to confirm pause-on-background is optional once **S** already persisted.

**Who runs it:** human (GPU/window + Preferences). **Remaining for QA:** visual confirmation — not claimed by Fake alone.

### Honesty limits (platforms)

- **Web quota / private mode.** Preferences map to `localStorage` (plus web `storagePrefix`). Origin quota is typically ~5 MiB; oversized or blocked writes can make `flush` throw. This sample keeps only `locale` + `progress`. Optional: after a flush, reload the browser tab and confirm restore.
- **Android soft durability.** LibGDX Preferences flush uses `SharedPreferences.Editor.apply()` — async to disk. Prefer the pause / Save seat; a hard kill immediately after flush can still drop the last write. Android is not required for CI Done.
- **Desktop.** Same Preferences store across relaunches for this sample process user. Clear the store (delete the engine `.prefs` for `io.github.worldsmiths.core.save`) when you need a true empty first-run.

## Build / compile (no window)

```bash
./gradlew -p samples/save :desktop:compileJava :game:test
```
