# Lifecycle (pause / resume / dispose)

Host-owned **OS / application** pause, resume, and dispose through the shared `GdxEngineHost`.
This is not an in-game pause menu API — gameplay pause overlays stay author-owned.

LibGDX backends forward platform pause/resume into the host. The host owns the
authoritative paused bit, freezes the engine frame path while paused, and exposes
default no-op hooks plus a bag query for authors. Quit / `pagehide`-shaped teardown
runs dispose at most once; after dispose the host is terminal.

Package: `io.github.worldsmiths.core` (`WorldsmithsGame`, `EngineServices`); host in
`io.github.worldsmiths.core.gdx`.

## Platform asymmetries

| Platform / event | What the backend does | What the host does |
| --- | --- | --- |
| Web tab hide / `visibilitychange` | gdx-teavm may keep calling `render` (RAF) after pause | Freezes the frame path anyway — continued `render` / `updateAndRender` early-return with no clear, no input pump, no `runFrame` |
| Web `pagehide` (incl. bfcache `persisted`) | teavm typically pause then dispose on every `pagehide` | Dispose runs once; bfcache restore may find a disposed host — accepted web asymmetry (no wrap/fork in **05j**) |
| Android / iOS backgrounding | Stop or skip render while backgrounded | Same freeze; author `pause` / `resume` fire once each transition |
| Desktop minimize | Stop or skip render (LibGDX default) | Same freeze |
| Desktop focus-loss (window still visible) | Does **not** pause by default (LibGDX default) | No pause. No `DesktopConfig` focus / minimize knobs in this slice |

Web is the important asymmetry: the host must freeze even when the backend keeps delivering frames. On web quit / navigation, accept every-`pagehide` dispose (including when the page may enter bfcache).

## Ordering contract

| Transition | Host order |
| --- | --- |
| Pause | Set paused flag → call author `WorldsmithsGame.pause()` |
| Resume | Call author `WorldsmithsGame.resume()` → clear paused flag |
| Dispose | Mark disposed → author `WorldsmithsGame.dispose()` → drawer → bag `Draw2D` → `disposeTextures` |

So `EngineServices.isPaused()` is already `true` inside `pause()`, and still `true` for the duration of `resume()` until that callback returns. Duplicate pause or resume is a no-op (no second author callback).

**Dispose-after-pause:** platform quit is usually pause then dispose. Pause then dispose fires one `pause` and one `dispose` — dispose does not re-fire pause. A second `host.dispose()` is a no-op (no second author callback; teardown stages do not run again). Dispose may also run while still running (Fake / harness); the host does not auto-pause from dispose.

**Post-dispose:** the host is terminal — further `render` / `updateAndRender` / author `pause` / `resume` are no-ops.

## Author callback exceptions

The host does not catch author `pause()` / `resume()` throws. Ordering decides what the paused flag does:

| Callback | If it throws | Host paused flag |
| --- | --- | --- |
| `WorldsmithsGame.pause()` | Propagates | Stays **true** (set before the callback) — safe freeze: frames stay idle |
| `WorldsmithsGame.resume()` | Propagates | Stays **true** (cleared only after a successful `resume()` return) — freeze continues until a later resume path succeeds |

A failed resume therefore leaves the engine paused; the next successful `resume()` (after the no-op guard sees the flag still set) clears it.

**Dispose throw + finally:** if author `dispose()` throws, the exception propagates, but the host still finishes engine teardown in `finally` (drawer, bag Draw2D, `disposeTextures`) and stays marked disposed — a second host dispose is silent.

## Author surface

| Hook / query | Meaning |
| --- | --- |
| `WorldsmithsGame.pause()` | Default no-op. Override to stop sounds, flush author state, etc. |
| `WorldsmithsGame.resume()` | Default no-op. Override to restart loops or refresh after backgrounding. |
| `WorldsmithsGame.dispose()` | Default no-op. Host calls at most once. Free **author-owned** resources only — do **not** call `services.draw2d().dispose()` for the bag instance (host frees it after this returns). |
| `EngineServices.isPaused()` | `true` while the host freeze is active (Fake bag too) |

```java
public final class MyGame implements WorldsmithsGame {
  private EngineServices services;
  private ModelBatch batch; // author-owned example

  @Override
  public void create(EngineServices services) {
    this.services = services;
  }

  @Override
  public void pause() {
    // Optional: stop one-shots and author Music. Engine mute → backlog 07b.
    // Optional: flush author save seam. Save store → ticket 10.
    // Flush stays seated on pause — dispose is not a flush bus.
  }

  @Override
  public void resume() {
    // Optional: restart what pause stopped
  }

  @Override
  public void dispose() {
    // Author-owned only. Host frees bag Draw2D after this returns.
    // Music.dispose() drops the handle; the native stream stays with the registry until bag teardown.
    // The host does not stop author Music — call stop/dispose yourself.
    if (batch != null) {
      batch.dispose();
      batch = null;
    }
  }

  @Override
  public void update(float delta) {
    if (services.isPaused()) {
      return; // usually unnecessary — host already skips runFrame while paused
    }
    // …
  }
}
```

## Save and mute seams

Pause is the documented seat for author stop/flush and for later engine work. Engine mute and the save store are outside **05f** / **05j**:

- **Music** — streaming BGM is `request(MUSIC)` → `COMPLETE` → `createMusicFromLoaded` ([Audio](audio.md)). Stop it in `pause` or `dispose`. `Music.dispose()` drops the author handle; the native stream stays with the assets registry until bag teardown. The host freeze leaves playback running until the game stops it.
- **Mute** — engine mute and Music-vs-SFX master volume are backlog **07b**. Authors stop sounds and Music in `pause` themselves.
- **Positional audio** — pan and location playback are backlog **07c**.
- **Save / flush** — authors may flush their own state in `pause`; the portable save store is ticket **10**. Flush remains on pause only — do not move flush into `dispose` for quit coverage (mobile kill may never reach dispose).

Neither mute nor save is implemented by the host freeze itself. Host dispose-once keeps a future flush-on-pause path from double-firing if dispose is re-entered.

## Dispose and bag Draw2D

The bag's `Draw2D` is host-teardown after author `dispose` (order: game → drawer → Draw2D → textures). Authors stop calling `services.draw2d().dispose()` for the bag instance. Leftover author calls remain leaf-safe on **GDX** but samples and guides drop them; **Fake** may still record multiple `DISPOSE`. First-dispose stage order is host-proven under Fake (closes bug **05e** texture-order assert). See [Draw2D](draw2d.md).

**Breaking (05j / migrate):** Host dispose runs at most once, and the host frees bag `Draw2D` after author `dispose`. Stop calling `services.draw2d().dispose()` for the bag instance — leftover author calls stay leaf-safe on GDX (Fake may record multiple `DISPOSE`) but guides and samples no longer teach them.

## Out of scope here

- In-game pause menus / UiKit pause overlays
- `DesktopConfig` `pauseWhenLostFocus` / minimize knobs
- AssetManager / managed-texture loading-screen resume → backlog **02b**
- Editor play-mode chrome → ticket **13**
- bfcache wrap/fork, `disposeTextures` redesign, ×4 backend dispose CI

See also [Services](services.md), [Quick start](quick-start.md), [Draw2D](draw2d.md), [Audio](audio.md), [Clock](clock.md).
