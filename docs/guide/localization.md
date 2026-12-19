# Localization

Multi-locale string tables on `EngineServices.localization()`. Package: `io.github.worldsmiths.core`. No LibGDX types in the contract.

Proof samples: [`samples/i18n`](../../samples/i18n/) (key-bound refresh), [`samples/shell`](../../samples/shell/) (Settings locale + save), [`samples/save`](../../samples/save/). See also [Files](files.md) for packaged paths, [UiKit](uikit.md) for key-bound leaves + `refreshLocalized`, [Ui](ui.md) for `Font.drawString`, [Save](save.md) for persisting locale.

## API

| Method | Meaning |
| --- | --- |
| `load(internalPath)` | Read a packaged multi-locale CSV via [Files](files.md); **second call replaces all** prior locale maps from the earlier load |
| `setLocale(localeId)` | Switch the active locale used by `tr` (no notify callback — authors refresh or rebuild UI) |
| `locale()` | Active locale id; default `"en"` before the first meaningful load |
| `tr(key)` | Resolve opaque key for the active locale; **missing keys** return `???` + key + `???` and **never throw** |

### Unknown locale id

`setLocale` accepts any non-null locale id and does not validate it against loaded columns. If no in-memory map exists for the active locale (or the key is absent in that map), `tr` returns the `???key???` sentinel and **never throws** — same as a missing key in a known locale. `FakeLocalization` records `MISS` when the sentinel is returned; `DefaultLocalization` does not record misses.

## CSV format (strict subset)

- Header row: `key,<locale>,…` with opaque key column plus one column per locale id (`en`, `es`, …).
- Body rows: one key per row; empty cells allowed when a locale has no translation.
- Line handling on parse (`DefaultLocalization`): strip a trailing `\r`, **trim** each line, and skip blank lines after trim (whitespace-only rows are ignored).
- Duplicate keys in one file → `EngineException` (fail closed).
- Missing **file** on `load` → `EngineException` with the path in the message (same spirit as [Files](files.md)).

Example (also packaged in the sample):

```text
key,en,es
ui.go,Go,Ir
hud.title,Localization demo,Demostración i18n
```

## Usage — key-bound UiKit (preferred)

Build leaves once with `buttonKey` / `labelKey`, then after `setLocale` call `refreshLocalized` — **no** required `clear()` / recreate for UiKit text:

```java
@Override
public void create(EngineServices services) {
  services.localization().load("i18n/strings.csv");
  buildLocalizedUi(services);
}

void buildLocalizedUi(EngineServices services) {
  Localization loc = services.localization();
  UiKit kit = services.uiKit();
  kit.setViewport(w, h, services.graphics().safeInsets(), services.graphics().density());
  VBox menu = kit.vbox("menu");
  Label title = kit.labelKey("menu-title", "hud.title"); // widget id ≠ key
  Button go = kit.buttonKey("menu-go", "ui.go");
  menu.add(title);
  menu.add(go);
  kit.focusScope().add(go);
  kit.refreshLocalized(loc); // first resolve (key-bound text empty until refresh)
  kit.layout();
}

void onLocaleSwitched(EngineServices services, String localeId) {
  Localization loc = services.localization();
  loc.setLocale(localeId);
  UiKit kit = services.uiKit();
  kit.refreshLocalized(loc);
  kit.layout();
  // Re-resolve author-owned Font.drawString HUD the same way (no key binding on Font).
}
```

Call `load` with forward-slash **internal** paths (packaged under the sample `assets/` root). On web, only internal packaged files are available ([Files](files.md)).

## Locale switch ritual

There is **no** locale-change notify API — games decide when to refresh.

| Surface | After `setLocale` |
| --- | --- |
| Key-bound UiKit leaves (`buttonKey` / `labelKey`) | `uiKit().refreshLocalized(loc)` then `layout()` — focus stays; no required DISPOSE/CREATE |
| Literal UiKit leaves / full tree swap / scene hop | `clear()` and rebuild (still valid; not required for locale-only key-bound updates) |
| `Font.drawString` HUD | Re-call `loc.tr(...)` when painting (or cache and refresh yourself) |

The [`samples/i18n`](../../samples/i18n/) demo binds **L** (edge-detected) to toggle `en` ↔ `es` and runs `refreshLocalized`. [`samples/shell`](../../samples/shell/) Settings persists locale via [Save](save.md) and refreshes the menu.

## Missing-key sentinel

When `tr` finds no value for the active locale, it returns `???key???` (marked, visible, non-throwing). Use this in demos to prove fail-safe behaviour — the sample's `demo.missing` key is **not** in `assets/i18n/strings.csv`; the `i18n-missing` label shows the sentinel. UiKit layout does not throw on sentinel text.

`FakeLocalization` records a `MISS` command when a sentinel is returned (assert in tests).

## Out of scope (later tickets)

- Plurals, format args, RTL, non-Latin font shaping, async table assets, public LibGDX `I18NBundle`.

Locale persistence across sessions is [Save](save.md) (ticket **10**): restore with `setLocale(services.save().getString("locale", "en"))` after load, then `refreshLocalized` for key-bound UiKit (shell proves the path).

## Honesty limits

- No notify API when locale changes — games must know when to refresh or rebuild.
- `FakeLocalization.load` records `LOAD` and calls `Files#readString` on the path but does **not** parse CSV; headless games seed maps with `putTable` (production `DefaultLocalization` parses on GDX; tests may use `FakeFiles` + `DefaultLocalization` or `FakeLocalization` + `putTable`).
- Second `load` **replaces all** locale data from the previous load (documented replace-all; not merge-by-key).

## Tests

`FakeEngineServices.localization()` returns `FakeLocalization` sharing the bag `FakeFiles`.

- Seed packaged CSV: `services.files().putInternal("i18n/strings.csv", csvText)` then `load` (path read + `LOAD` command).
- Seed resolved strings: `putTable("en", map)` / `putTable("es", map)` when using the Fake (CSV parse lives in `DefaultLocalization`).
- Use `FakeLocalization.clearCommands()` to drop recorded commands between phases (e.g. after `create`, before locale toggle) while keeping seeded tables and the active locale.
- Assert `SET_LOCALE`, `MISS`, and sentinel text without a display.

**UiKit Fake layout:** call `uiKit().seedMeasureAdvance(text, width)` once per **distinct** visible string before `layout()` / `draw`. After a locale switch + `refreshLocalized`, seed the newly resolved strings if tests render both phases (duplicate seed for the same text throws). Seed sentinel strings such as `???demo.missing???` if layout measures them. When a proof needs a non-default line height, call `seedMeasureLineHeight(height)` once (not a hidden seed key). For locale growth honesty, seed unequal advances that are not `length×8` theatre so longer resolved strings can widen bounds under Fake.

Sample harnesses: `./gradlew -p samples/i18n :game:test` (`I18nGameTest`); shell locale+save: `./gradlew -p samples/shell :game:test`.
