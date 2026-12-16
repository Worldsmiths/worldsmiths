# Draw2D

Immediate-mode 2D overlay drawing through `EngineServices.draw2d()`. Package: `io.github.worldsmiths.core`. No LibGDX types in the contract.

Use this for author-drawn grids, debug overlays, and simple shapes. Retained sprites still go through `Scene` / `SceneWalk` (the shared `core.gdx` `SceneShapeRenderer` draws them after `game.render`).

## Ownership / dispose

The bag's `Draw2D` is **bag-owned**. The host frees it after author `WorldsmithsGame.dispose()` (GDX-backed impls own a `ShapeRenderer`). Do **not** call `services.draw2d().dispose()` for the bag instance — leftover author calls are leaf-safe on **GDX** but redundant; **Fake** may still record multiple `DISPOSE`. Do not create a second Draw2D; reuse the bag instance. See [Lifecycle](lifecycle.md).

**Breaking (05j / migrate):** Host owns bag Draw2D teardown after author `dispose`. Stop calling `services.draw2d().dispose()` for the bag instance — leftover author calls stay leaf-safe on GDX (Fake may record multiple `DISPOSE`) but guides and samples no longer teach them.

## API

| Method | Meaning |
| --- | --- |
| `setOrtho2D(x, y, width, height)` | Screen-space ortho (origin bottom-left) |
| `setColor(r, g, b, a)` | Color for subsequent `line` / `rect` / `texturedRect` |
| `begin(DrawMode mode)` | Start a batch (`LINE` or `FILLED`) |
| `line(x1, y1, x2, y2)` | Stroke a line segment |
| `rect(x, y, width, height)` | Draw a rect in the current mode |
| `texturedRect(path, x, y, width, height)` | Textured quad in current ortho, tinted by `setColor`. Resolves `path` through the bag `Textures` cache. A missing or unloadable path throws `EngineException` and is not a successful blit. UiKit `Image` uses this |
| `end()` | End the current batch |
| `pushScissor(x, y, width, height)` | Push a GL/Fake scissor clip in ortho space (origin bottom-left); nested pushes intersect. Primarily UiKit around Scroll; safe for overlay clipping |
| `popScissor()` | Pop the top scissor; restores previous, or clears when the stack is empty |
| `dispose()` | Release backend resources (host calls after author dispose; GDX leaf-idempotent; Fake may record multiple `DISPOSE`) |

**Scissor notes:** Coordinates match `line` / `rect` / `texturedRect` (current ortho, bottom-left). GDX uses GL scissor so Font draws and textured blits after a push are clipped too. Logical HDPI converts the rect through LibGDX `HdpiUtils` so the clip matches the logical viewport when the backbuffer scale is not 1. UiKit owns push/pop around Scroll content; authors rarely call these. Fake records `PUSH_SCISSOR` / `POP_SCISSOR` and exposes `currentScissor*()`.

## Ortho under scale modes

Draw2D does **not** auto-set ortho. Authors call `setOrtho2D` each pass (no engine Draw2D
auto-ortho / inject):

- **World (`render`):** use `viewport().logicalWidth()` / `logicalHeight()` so Draw2D shares content space with retained and WORLD particles under FIT/FILL/STRETCH/EXTEND. Before the first positive resize (logical ≤ 0), fall back to graphics width/height or your design size.
- **Overlay (`renderOverlay`):** use `graphics().getWidth()` / `getHeight()` so HUD stays full-display sharp after present (same display space as OVERLAY particles).
- **Opt-out:** keep window-sized `setOrtho2D` in world if you intentionally want full-window coordinates (raw 1:1 already has logical = window).

**Breaking (05h / migrate):** Guides and samples teach world Draw2D in **logical / content** space
under opt-in scale modes (not full-window by default). Update world `render` ortho to
`viewport().logicalWidth/Height`; overlay stays graphics/display. Particles are pass-aware in the
engine; Draw2D remains author `setOrtho2D` only.

See [Viewport](viewport.md), [Particles](particles.md), and [`samples/postfx`](../../samples/postfx/).

## Usage

```java
public void create(EngineServices services) {
  this.services = services;
}

public void render() {
  // World pass — content / logical space under scale modes
  Viewport vp = services.viewport();
  float w = vp.logicalWidth();
  float h = vp.logicalHeight();
  if (w <= 0f) {
    w = services.graphics().getWidth();
  }
  if (h <= 0f) {
    h = services.graphics().getHeight();
  }
  Draw2D g = services.draw2d();
  g.setOrtho2D(0f, 0f, w, h);
  g.begin(DrawMode.LINE);
  g.setColor(0.25f, 0.25f, 0.28f, 1f);
  g.line(0f, 0f, 320f, 0f);
  g.end();
}

public void renderOverlay() {
  // Overlay — full display / window space
  float w = services.graphics().getWidth();
  float h = services.graphics().getHeight();
  Draw2D g = services.draw2d();
  g.setOrtho2D(0f, 0f, w, h);
  // … HUD …
}

public void dispose() {
  // Author-owned resources only — host frees bag Draw2D after this returns.
}
```

Hold the bag from `create(EngineServices)`. Pair every `begin` with `end`. Do not dispose the bag's Draw2D yourself.

## Tests

`FakeEngineServices.draw2d()` returns a recording `FakeDraw2D`: inspect `lastOrthoWidth` / `lastOrthoHeight`, `commands()`, `currentScissor*()`, and `disposed()`.
