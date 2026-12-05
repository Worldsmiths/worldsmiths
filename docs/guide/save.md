# Save

Preferences-shaped writable KV on `EngineServices.save()`. Package: `io.github.worldsmiths.core`. No LibGDX types in the author contract.

Proof sample lands in ticket **10** T3 (`samples/save`). Until then use Fake bags or the GDX bag’s `DefaultSave`. See also [Lifecycle](lifecycle.md) for the pause flush seat and [Localization](localization.md) for restoring locale from save data.

## API

| Method | Meaning |
| --- | --- |
| `putBoolean` / `getBoolean` | Typed bool put/get; missing key → default argument |
| `putInt` / `getInt` | Typed int put/get; missing key → default argument |
| `putLong` / `getLong` | Typed long put/get; missing key → default argument |
| `putFloat` / `getFloat` | Typed float put/get; missing key → default argument |
| `putString` / `getString` | Typed string put/get; missing key → default argument |
| `contains(key)` | Whether the **session** map has the key |
| `remove(key)` / `clear()` | Session-only until the next `flush` |
| `flush()` | Persist the session map; I/O failure → `EngineException` |

Puts stay local to the session until `flush`. A new bag / process against the same durable store does **not** see unflushed puts. Getters never throw for missing keys — they return the provided default.

## Usage

```java
Save save = services.save();
String locale = save.getString("locale", "en");
int progress = save.getInt("progress", 0);

save.putString("locale", "es");
save.putInt("progress", 3);
save.flush();
```

Keys are **game-owned**. Keep the payload Preferences-small (a few strings / numbers). Large blobs and multi-slot file saves are backlog **10b**.

## Pause flush seat

Flush on `WorldsmithsGame.pause()` (and/or an explicit Save action). Do **not** rely on `dispose` as the only flush bus — mobile kill may never reach dispose. See [Lifecycle](lifecycle.md).

```java
@Override
public void pause() {
  services.save().flush();
}
```

## Honesty limits

- **Web quota / private mode.** Preferences map to `localStorage` (plus the existing web `storagePrefix`). Origin quota is typically ~5 MiB; oversized or blocked writes can make `flush` throw `EngineException`. Keep payloads tiny.
- **Android soft durability.** LibGDX `Preferences.flush()` uses `SharedPreferences.Editor.apply()` on modern Android — async to disk. Normal lifecycle transitions wait for in-flight writes; a hard process kill right after flush can still lose the last write. Prefer the pause seat over killing the process immediately after save.
- **Desktop name.** The engine forces Preferences store name `io.github.worldsmiths.core.save` so `.prefs` files do not collide across games. Authors do not choose the store name.
- **Fake vs production.** `FakeSave` records `PUT` / `GET` / `FLUSH` and shares a durable map across Fake bags. Production `DefaultSave` uses a platform-free `SaveBackend`; the GDX adapter wraps Preferences.

## Tests

`FakeEngineServices.save()` returns `FakeSave`. Share durable state with `new FakeEngineServices(map)` / `new FakeSave(map)`. Assert round-trip after flush, defaults on empty, unflushed isolation, and `setFlushFails(true)` → `EngineException` without a display.

`DefaultSaveTest` covers the same behaviours over an in-memory `SaveBackend` (no Application).
