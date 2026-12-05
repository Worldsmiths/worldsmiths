# Localization

Multi-locale string tables on `EngineServices.localization()`. Package: `io.github.worldsmiths.core`. No LibGDX types in the contract.

Proof sample: [`samples/i18n`](../../samples/i18n/). See also [Files](files.md) for packaged paths, [UiKit](uikit.md) for overlay widgets, [Ui](ui.md) for `Font.drawString`.

## API

| Method | Meaning |
| --- | --- |
| `load(internalPath)` | Read a packaged multi-locale CSV via [Files](files.md); **second call replaces all** prior locale maps from the earlier load |
| `setLocale(localeId)` | Switch the active locale used by `tr` (no notify callback — authors rebuild UI) |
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

## Usage

```java
@Override
public void create(EngineServices services) {
  services.localization().load("i18n/strings.csv");
  buildLocalizedUi(services);
}

void buildLocalizedUi(EngineServices services) {
  Localization loc = services.localization();
  UiKit kit = services.uiKit();
  kit.clear();
  kit.button("menu-go", loc.tr("ui.go"));  // widget id ≠ key
  kit.label("menu-title", loc.tr("hud.title"));
  kit.layout();
}

void onLocaleSwitched(EngineServices services, String localeId) {
  services.localization().setLocale(localeId);
  services.uiKit().clear();
  buildLocalizedUi(services);
  // Re-resolve HUD Font strings the same way — leaves are immutable after create.
}
```

Call `load` with forward-slash **internal** paths (packaged under the sample `assets/` root). On web, only internal packaged files are available ([Files](files.md)).

## Locale switch ritual (UiKit + HUD)

`UiKit` `button` / `label` text is **fixed at create time**. `Font.drawString` has no key binding either. After `setLocale`:

1. `services.uiKit().clear()`
2. Recreate leaves with fresh `loc.tr(...)` strings (keep **stable widget ids**; only visible text changes)
3. Repaint HUD / title strings that still hold the old locale

The [`samples/i18n`](../../samples/i18n/) demo binds **L** (edge-detected) to toggle `en` ↔ `es` and runs this ritual every switch.

## Missing-key sentinel

When `tr` finds no value for the active locale, it returns `???key???` (marked, visible, non-throwing). Use this in demos to prove fail-safe behaviour — the sample's `demo.missing` key is **not** in `assets/i18n/strings.csv`; the `i18n-missing` label shows the sentinel.

`FakeLocalization` records a `MISS` command when a sentinel is returned (assert in tests).

## Out of scope (later tickets)

- **Locale persistence** across sessions → ticket **10** ([Save](save.md)); restore with `setLocale(services.save().getString("locale", "en"))` after load, still with manual UI rebuild.
- **Key-bound UiKit leaves** / automatic locale refresh → ticket **11** (full UiKit); until then pass resolved `tr` strings into `button` / `label`.
- Plurals, format args, RTL, non-Latin font shaping, async table assets, public LibGDX `I18NBundle`.

## Honesty limits

- No notify API when locale changes — games must know when to rebuild.
- `FakeLocalization.load` records `LOAD` and calls `Files#readString` on the path but does **not** parse CSV; headless games seed maps with `putTable` (production `DefaultLocalization` parses on GDX; tests may use `FakeFiles` + `DefaultLocalization` or `FakeLocalization` + `putTable`).
- Second `load` **replaces all** locale data from the previous load (documented replace-all; not merge-by-key).

## Tests

`FakeEngineServices.localization()` returns `FakeLocalization` sharing the bag `FakeFiles`.

- Seed packaged CSV: `services.files().putInternal("i18n/strings.csv", csvText)` then `load` (path read + `LOAD` command).
- Seed resolved strings: `putTable("en", map)` / `putTable("es", map)` when using the Fake (CSV parse lives in `DefaultLocalization`).
- Use `FakeLocalization.clearCommands()` to drop recorded commands between phases (e.g. after `create`, before locale toggle) while keeping seeded tables and the active locale.
- Assert `SET_LOCALE`, `MISS`, and sentinel text without a display.

**UiKit Fake layout:** call `uiKit().seedMeasureAdvance(text, width)` once per **distinct** visible string before `layout()` / `draw`. After a locale switch, seed **both** locales' strings if tests render both phases (duplicate seed for the same text throws). Seed sentinel strings such as `???demo.missing???` if layout measures them.

Sample harness: `./gradlew -p samples/i18n :game:test` (`I18nGameTest`).