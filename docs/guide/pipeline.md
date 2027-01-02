# Pipeline

Bag-owned ordered frame driver via `EngineServices.pipeline()`. Package:
`io.github.worldsmiths.core.pipeline`. Authors configure stock tint and stage hooks;
the shared `GdxEngineHost` calls `runFrame` / `onResize`. Game sources never see LibGDX
`FrameBuffer` or `ShaderProgram`.

Proof sample: [`samples/postfx`](../../samples/postfx/) — stock tint on world Draw2D,
sharp HUD in `renderOverlay()`.

## Frame contract

Each displayed frame (`GdxEngineHost` → `pipeline().runFrame(game, delta, worldPassExtra)`):

1. **update** — `game.update(delta)`
2. **scene physics bind** — engine binds scene bodies (after update, before physics step)
3. **physics** — engine steps [`physics()`](physics.md)
4. **scene physics writeback** — DYNAMIC poses uncompose onto local `Transform2D` (after the step, before animation)
5. **animation** — engine advances live [`animation()`](animation.md) plays (after physics, before particles)
6. **particle binder sync** — engine binds scene emitters (after animation, before particle tick)
7. **particle tick** — engine advances live [`particles()`](particles.md) emitters
8. **world** — `game.render()` then retained scene as `worldPassExtra`: **3D then 2D** (`core.gdx` `SceneMeshRenderer` then `SceneShapeRenderer`; GL state reset before ortho 2D), then world-tagged particle draw
9. **post** — optional stock fullscreen tint when enabled
10. **overlay** — `game.renderOverlay()` then overlay-tagged particle draw / `AFTER_POST` hooks

### HUD / sharp UI (do not miss)

With stock tint enabled, **everything drawn in `render()` is captured and tinted** —
including HUD, UiKit, and debug labels if you put them there. Sharp / untinted UI
**must** use `renderOverlay()` (after the post slot). Drawing UI only in `render()` is
the common footgun; migrate HUD there when enabling tint. For UiKit, call
`setViewport` with **graphics / window** width and height (not FIT logical),
`graphics.safeInsets()`, and `graphics.density()` as `uiScale` from
`renderOverlay` — see [UiKit](uikit.md), [Graphics](graphics.md), and [`samples/shell`](../../samples/shell/).
[`samples/net`](../../samples/net/) keeps documented `uiScale ≈ width/360`.
Also [`samples/postfx`](../../samples/postfx/).

Stretch / letterbox / fixed render resolution / present rect live on
[`viewport()`](viewport.md) (**05d**). Pipeline `onResize` takes **render-target** size under that
policy; present blit uses `viewport().presentRect()` when non-1:1 or fixed-res is active (including
with stock tint off). Overlay stays at full display after present.

## Stock tint

```java
services.pipeline().setStockTint(0.2f, 0.4f, 1.0f, 0.35f); // RGB target + A mix strength
```

- Repeated calls replace params.
- Fail-closed: when the adapter cannot build the effect, throws `EngineException` and
  enable does not stick (no sticky post on later frames).
- When post is disabled, the frame still runs world then overlay (no tint pass).

## Stage hooks

```java
services.pipeline().addHook(PipelineStage.AFTER_POST, ctx -> {
  // overlay-safe work after stock post; Fake records with PASS_OVERLAY stage
});
```

Multiple hooks at the same stage **append** in registration order.

## Resize

The shared host fans out window resize through the shared helper (see [Viewport](viewport.md)):
viewport policy first, then `pipeline().onResize(renderWidth, renderHeight)` with the **policy
render size** (window size under raw 1:1; fixed `setRenderResolution` when configured). The GDX
adapter recreates opaque offscreen targets; Fake records `RESIZE_RECREATE` without a GPU.

**Breaking (05d / migrate from 05b):** `Pipeline.onResize` / Fake `RESIZE_RECREATE` dimensions are
**render-target** size, not always the window. If you called `pipeline().onResize(windowW, windowH)`
or asserted recreate dims against the window under fixed render resolution / scale policy, switch to
`viewport().renderWidth()` / `renderHeight()` (or let the shared resize helper fan out).

## Tests

`FakeEngineServices.pipeline()` returns a recording `FakePipeline`. Assert command-index
order (`PASS_WORLD` → `POST_TINT` → `PASS_OVERLAY`) after `runFrame` with tint enabled —
see `samples/postfx` `:game:test` and `FakePipelineTest`.
