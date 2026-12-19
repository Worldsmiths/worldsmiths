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
| `applyCamera2D()` | Applies the resolved `worldCamera2D()` world projection. Authors who skip it keep `setOrtho2D`. No current camera uses identity ortho covering logical size |
| `setColor(r, g, b, a)` | Color for subsequent `line` / `rect` / `texturedRect` / `nineSlice` |
| `begin(DrawMode mode)` | Start a batch (`LINE` or `FILLED`) |
| `line(x1, y1, x2, y2)` | Stroke a line segment |
| `rect(x, y, width, height)` | Draw a rect in the current mode |
| `texturedRect(path, x, y, width, height)` | Full-texture quad in current ortho, tinted by `setColor`. Resolves `path` through the bag `Textures` cache. A missing or unloadable path throws `EngineException` and is not a successful blit. UiKit `Image` uses this. Fake records `TEXTURED_RECT` |
| `texturedRect(path, x, y, width, height, srcX, srcY, srcWidth, srcHeight)` | Region blit: destination rect in ortho, source rect in **texels** (origin top-left of the texture). Same resolve / fail-closed rules. Fake records `TEXTURED_REGION` with path, dest, and source |
| `nineSlice(path, x, y, width, height, left, right, top, bottom)` | Nine-slice frame into the dest rect. Border insets are **texels** on the source texture (not logical UI px). Expands to at most nine region patches (corners, edges, center). Invalid borders (non-finite, negative, or larger than the texture / dest) or a missing path throw `EngineException`. UiKit Theme Panel skin uses this when set |
| `end()` | End the current shape batch and flush any open textured submit |
| `pushScissor(x, y, width, height)` | Push a GL/Fake scissor clip in ortho space (origin bottom-left); nested pushes intersect. Primarily UiKit around Scroll; safe for overlay clipping |
| `popScissor()` | Pop the top scissor; restores previous, or clears when the stack is empty |
| `dispose()` | Release backend resources (host calls after author dispose; GDX leaf-idempotent; Fake may record multiple `DISPOSE`) |

### Region and nine-slice

Prefer full `texturedRect` for icons and sprites that stretch the whole texture. Use the region overload when you need a sub-rectangle (atlas cell, partial blit). Use `nineSlice` for frames that must keep corner texels unstretched while edges and center scale — border arguments are always **texels** on the packaged texture. Convert from logical design px yourself if art density differs from draw scale (`borderTexels = borderLogical × texturePxPerLogical`).

Fake honesty: full blit → `TEXTURED_RECT`; region / nine-slice patches → `TEXTURED_REGION`. Seed dimensions with `FakeTextures.putTexture(path, width, height)` when proving border math.

**Scissor notes:** Coordinates match `line` / `rect` / `texturedRect` (current ortho, bottom-left). GDX uses GL scissor so Font draws and textured blits after a push are clipped too. Logical HDPI converts the rect through LibGDX `HdpiUtils` so the clip matches the logical viewport when the backbuffer scale is not 1. UiKit owns push/pop around Scroll content; authors rarely call these. Fake records `PUSH_SCISSOR` / `POP_SCISSOR` and exposes `currentScissor*()`.

### Textured batching

Public `begin` / `end` stay. Consecutive `texturedRect` / `nineSlice` calls of the **same** texture may share one GPU submit. Authors must not assume one submit per blit. The open textured batch flushes on:

| Event | Flush |
| --- | --- |
| Texture switch | Yes — submit the previous texture first |
| `pushScissor` / `popScissor` | Yes — clip applies to the next submit |
| Shape `begin` / `line` / `rect` after textured | Yes |
| `setOrtho2D` / `applyCamera2D` | Yes |
| `end` | Yes |
| `dispose` | Yes |
| Pass end (host) | Yes — leftover blits after `render` / `renderOverlay` |

A missing or unloadable path still throws `EngineException` and does not count as a successful blit. Fake recordings stay command-shaped (`TEXTURED_RECT` / `TEXTURED_REGION`); they do not record GPU begin/end.

## Ortho under scale modes

Draw2D does **not** auto-set ortho. Authors call `setOrtho2D` each pass (no engine Draw2D
auto-ortho / inject). World authors who want the scene camera call `applyCamera2D()` instead of
identity `setOrtho2D`. Overlay stays display `setOrtho2D` and does not pan:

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

`FakeEngineServices.draw2d()` returns a recording `FakeDraw2D`: inspect `lastOrthoWidth` / `lastOrthoHeight`, `commands()`, `currentScissor*()`, and `disposed()`. Assert `TEXTURED_RECT` vs `TEXTURED_REGION` by `Command.Kind`; nine-slice proofs count ≤9 region patches and fail-closed missing/invalid cases.
