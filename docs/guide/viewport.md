# Viewport

Bag-owned scale-mode / present-rect facade via `EngineServices.viewport()`. Package:
`io.github.worldsmiths.core.viewport`. Authors configure mode and optional fixed resolutions;
the shared `GdxEngineHost` fans out window resize through the shared helper into viewport →
graphics → pipeline render targets → `WorldsmithsGame.resize`. Game sources never import LibGDX
`Viewport`, `Scaling`, or `FrameBuffer`.

Default policy is **raw 1:1** (no scale mode): present fills the window; render size follows the
display-matched window. Scale modes and fixed resolutions are opt-in.

Human acceptance checklist: [`viewport-human-at-checklist.md`](viewport-human-at-checklist.md).
Desktop vehicle: [`samples/postfx`](../../samples/postfx/README.md) (keys `1`–`5`, `T`, click pick).

## Configure

```java
Viewport vp = services.viewport();

vp.setScaleMode(ScaleMode.FIT);           // or STRETCH / FILL / EXTEND
vp.setLogicalResolution(1280, 720);       // design / world aspect source (optional)
vp.setRenderResolution(960, 540);         // fixed world/post FBO size (optional)

// Clear fixed sizes when returning to display-matched sizing:
vp.clearLogicalResolution();
vp.clearRenderResolution();
```

| Call | Effect |
| --- | --- |
| `setScaleMode(mode)` | Selects STRETCH / FIT / FILL / EXTEND. `null` throws `IllegalArgumentException` (prior policy unchanged). |
| `scaleMode()` | Current mode, or `null` while still on raw 1:1 default. |
| `setLogicalResolution(w, h)` | Fixed logical / design size (aspect for FIT/FILL/STRETCH; base for EXTEND). Non-positive → `EngineException`. |
| `setRenderResolution(w, h)` | Fixed render-target size for world/post FBOs. Non-positive → `EngineException`. |
| `hasFixedRenderResolution()` | `true` when a fixed render resolution is in effect. |
| `clearLogicalResolution()` / `clearRenderResolution()` | Drop the corresponding fixed size. |

Bad configure **fails closed**: the throwing call does not stick; a previously valid policy remains.

## Scale modes

| Mode | Present framing | Logical size |
| --- | --- | --- |
| *(default / unset)* | Full window (raw 1:1) | Matches window |
| `STRETCH` | Full window; nonuniform scale | Fixed logical if set, else window |
| `FIT` | Uniform scale; letterbox / pillarbox gutters | Fixed logical if set, else window |
| `FILL` | Uniform cover; crops overflowing edges | Fixed logical if set, else window |
| `EXTEND` | Uniform scale filling window | **Grows** to match window aspect (more world visible; no crop) |

After each applied resize, read:

- `logicalWidth()` / `logicalHeight()` — world / design size (grown under EXTEND)
- `renderWidth()` / `renderHeight()` — world/post FBO size (fixed render when set; else tracks
  logical under scale modes, or window under raw 1:1)
- `presentRect()` — destination rect in **logical window** coordinates (x, y, width, height)

## Resize fan-out

The shared host calls a resize helper on positive window size changes (non-positive width/height
is ignored — no fan-out, prior sizes unchanged):

1. `viewport().onWindowResize(windowW, windowH)` — recompute policy sizes + present rect
2. Fake graphics `setSize` when testing under `FakeEngineServices`
3. `pipeline().onResize(renderW, renderH)` — **render-target** dims (**breaking vs 05b:** not always
   window; see [Pipeline](pipeline.md) resize migrate note)
4. `WorldsmithsGame.resize(windowW, windowH)` — author hook with **window** ints

Cameras and UiKit are **author-owned** — the engine does not auto-track. Under `EXTEND`, world size
is `viewport().logicalWidth()` / `logicalHeight()` (may grow beyond the window); pass those to
`camera.setViewportSize`, not the resize callback ints alone:

```java
@Override
public void resize(int w, int h) {
  // w/h are window size; cameras under EXTEND need grown logical size from the viewport.
  int lw = services.viewport().logicalWidth();
  int lh = services.viewport().logicalHeight();
  camera.setViewportSize(lw, lh);
  camera.update();
  services.uiKit().setViewport(
      w, h, services.graphics().safeInsets(), services.graphics().density());
}
```

## Present vs overlay

When scale mode or fixed render resolution makes present non-1:1, the pipeline still captures the
world into policy-sized targets and **presents into `presentRect()`** — including with stock tint
**off**. Overlay (`renderOverlay` / UiKit / overlay-tagged particles) draws at **full display**
resolution after present, so HUD stays sharp while the world may be letterboxed or upscaled.

See [Pipeline](pipeline.md).

## Window ↔ content remap + pick

Same present rect drives blit and input:

```java
float[] out = new float[2];
if (services.viewport().windowToContent(mx, my, out)) {
  // out[0], out[1] in content / logical space
} else {
  // Letterbox gutter (or FILL crop miss) — no world hit
}

// Inverse (e.g. debug overlays):
if (services.viewport().contentToWindow(cx, cy, out)) {
  // out[0], out[1] in window space
}
```

Under `FILL`, remap uses cover-scale crop so picks match the visible region.

GDX `Camera.getPickRay` uses the same bag viewport remap; a pointer in the letterbox gutter throws
`EngineException` (miss). Prefer `windowToContent` when you want a boolean miss instead of an
exception. See [D3](d3.md).

2D world unproject: `windowToWorld2D(windowX, windowY, outXy)` does window → content → Y-flip →
resolved `Camera2D`. Returns `false` on letterbox miss. Writes world pixels (origin bottom-left,
Y-up). A content-center tap maps to the camera-centered cell. D3 pick stays unflipped. See
[2D camera](camera.md).

## Retained scene ↔ viewport

The shared retained drawer (host `SceneShapeRenderer`) orthos to **`viewport().logicalWidth()` /
`logicalHeight()`** under scale modes — the same content / design space authors already use for
world Draw2D under FIT. When a current `Camera2D` is resolved, retained 2D and WORLD 2D particles
share that pan/zoom on top of logical size. No current camera keeps identity ortho covering logical
size. Raw 1:1 stays window-sized (`logical` = `render` = window). Before the
first successful resize, when logical sizes are still non-positive, the host falls back to graphics
width/height (never a 0×0 ortho). Ortho is **not** bound to `presentRect()` (letterbox destination
stays a present/remap concern). See [2D camera](camera.md).

**Breaking (05g / migrate):** With an opt-in scale mode and no `setRenderResolution`, world/post
**render** size tracks logical/content (not the full window). Retained sprites are no longer
full-window ortho under those modes — place them in logical/content coordinates (scene cells →
pixels via `SceneWalk.CELL_SIZE`). Omitted sprite size is one cell (32 px); width/height in cells
and transform scale set dest size. Origin defaults to the dest bottom-left; rotation is degrees.
Present letterbox / `presentRect` and window↔content remap are unchanged. See
[`samples/postfx`](../../samples/postfx/README.md) (cyan retained marker under FIT).

## World-pass particles + author Draw2D

Under opt-in scale modes, **WORLD**-tagged 2D particles ortho to **logical / content**
(`logicalWidth` / `logicalHeight`) and share the resolved `Camera2D` with retained 2D;
**OVERLAY**-tagged particles ortho to **display / window** size and do not pan. Author Draw2D stays
author-owned — call `setOrtho2D` yourself, or `applyCamera2D()` for the world camera (world →
logical; overlay → graphics); the engine does **not** auto-ortho Draw2D. See [Particles](particles.md),
[Draw2D](draw2d.md), and [2D camera](camera.md).

**Breaking (05h / migrate):** WORLD 2D particle ortho under opt-in scale modes leaves full-window
space and matches logical/content (same as retained). Place WORLD `Emitter2D` positions in logical
pixels; keep OVERLAY emitters in display pixels. Games that parked WORLD sparks in window pixels
under FIT will see them pull into the letterboxed content. Raw 1:1 is unchanged (logical = window).
Human AT: [`viewport-human-at-checklist.md`](viewport-human-at-checklist.md) rows M1–M3 (M4 optional)
via [`samples/postfx`](../../samples/postfx/README.md) (WORLD + OVERLAY emitters).

## Tests

`FakeEngineServices.viewport()` returns a recording `FakeViewport`. Assert configure kinds, window
resize, and computed logical / render / present rect after a host resize. Pipeline
`RESIZE_RECREATE` dims are the **render** size under the active policy. See
`FakeViewportTest`, `GdxViewportResizeTest`, and `GdxEngineHostTest` resize cases.

## Out of this slice

| Topic | Notes |
| --- | --- |
| Camera / UiKit auto-track on resize | Author-owned (`setViewportSize` / `setViewport`) |
| `keep_width` / `keep_height` / integer scale | Not shipped |
| Portable back-buffer getters on Graphics | Not shipped |
| Editor FBO / second post stack | Tickets **13** / later |
| Engine Draw2D auto-ortho / dual-mode flag | Out of scope (author `setOrtho2D`; see 05h migrate) |
| FILL/STRETCH/EXTEND particle human AT table | Fake owns dims; checklist is FIT-focused |
