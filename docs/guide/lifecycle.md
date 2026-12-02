# Lifecycle (pause / resume)

Host-owned **OS / application** pause and resume through the shared `GdxEngineHost`.
This is not an in-game pause menu API — gameplay pause overlays stay author-owned.

LibGDX backends forward platform pause/resume into the host. The host owns the
authoritative paused bit, freezes the engine frame path while paused, and exposes
default no-op hooks plus a bag query for authors.

Package: `io.github.worldsmiths.core` (`WorldsmithsGame`, `EngineServices`); host in
`io.github.worldsmiths.core.gdx`.

## Platform asymmetries

| Platform / event | What the backend does | What the host does |
| --- | --- | --- |
| Web tab hide / `visibilitychange` | gdx-teavm may keep calling `render` (RAF) after pause | Freezes the frame path anyway — continued `render` / `updateAndRender` early-return with no clear, no input pump, no `runFrame` |
| Android / iOS backgrounding | Stop or skip render while backgrounded | Same freeze; author `pause` / `resume` fire once each transition |
| Desktop minimize | Stop or skip render (LibGDX default) | Same freeze |
| Desktop focus-loss (window still visible) | Does **not** pause by default (LibGDX default) | No pause. No `DesktopConfig` focus / minimize knobs in this slice |

Web is the important asymmetry: the host must freeze even when the backend keeps delivering frames.

## Ordering contract

| Transition | Host order |
| --- | --- |
| Pause | Set paused flag → call author `WorldsmithsGame.pause()` |
| Resume | Call author `WorldsmithsGame.resume()` → clear paused flag |

So `EngineServices.isPaused()` is already `true` inside `pause()`, and still `true` for the duration of `resume()` until that callback returns. Duplicate pause or resume is a no-op (no second author callback). Pause then dispose fires one `pause` and one `dispose` — dispose does not re-fire pause. Full host dispose-once / quit tear-down hygiene is ticket **05j**, not this page.

## Author callback exceptions

The host does not catch author `pause()` / `resume()` throws. Ordering decides what the paused flag does:

| Callback | If it throws | Host paused flag |
| --- | --- | --- |
| `WorldsmithsGame.pause()` | Propagates | Stays **true** (set before the callback) — safe freeze: frames stay idle |
| `WorldsmithsGame.resume()` | Propagates | Stays **true** (cleared only after a successful `resume()` return) — freeze continues until a later resume path succeeds |

A failed resume therefore leaves the engine paused; the next successful `resume()` (after the no-op guard sees the flag still set) clears it.

## Author surface

| Hook / query | Meaning |
| --- | --- |
| `WorldsmithsGame.pause()` | Default no-op. Override to stop sounds, flush author state, etc. |
| `WorldsmithsGame.resume()` | Default no-op. Override to restart loops or refresh after backgrounding. |
| `EngineServices.isPaused()` | `true` while the host freeze is active (Fake bag too) |

```java
public final class MyGame implements WorldsmithsGame {
  private EngineServices services;

  @Override
  public void create(EngineServices services) {
    this.services = services;
  }

  @Override
  public void pause() {
    // Optional: stop one-shots / author loops. Engine mute → ticket 07.
    // Optional: flush author save seam. Save store → ticket 10.
  }

  @Override
  public void resume() {
    // Optional: restart what pause stopped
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

Pause is the documented seat for later work — not an engine mute or save store in **05f**:

- **Mute / Music** — authors may stop sounds in `pause` today; richer engine mute lands with ticket **07**.
- **Save / flush** — authors may flush their own state in `pause`; the portable save store is ticket **10**.

Neither mute nor save is implemented by the host freeze itself.

## Out of scope here

- In-game pause menus / UiKit pause overlays
- `DesktopConfig` `pauseWhenLostFocus` / minimize knobs
- Host dispose idempotency → **05j**
- AssetManager / managed-texture loading-screen resume → backlog **02b**
- Editor play-mode chrome → ticket **13**

See also [Services](services.md), [Quick start](quick-start.md), [Audio](audio.md), [Clock](clock.md).
