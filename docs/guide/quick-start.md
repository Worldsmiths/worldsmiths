# Quick start

Minimal lifecycle with portable services. Snake and rollball are GDX-free (input / graphics / Draw2D / D3 via the bag). Multi-scene hops: see [Scene flow](scene-flow.md) and the [`samples/flow`](../../samples/flow/) demo. Stock tint + sharp HUD: see [Pipeline](pipeline.md) and [`samples/postfx`](../../samples/postfx/). OS/app pause and resume (host freeze, platform asymmetries): see [Lifecycle](lifecycle.md).

1. Implement `WorldsmithsGame` with a no-arg constructor (launchers keep `new Game()`).
2. In `create(EngineServices)`, establish the first scene via `services.scenes().load(...)` or `switchTo(...)` — there is no `createScene`.
3. Receive portable services in `create(EngineServices)` — store the bag; use `input()` / `clock()` / `graphics()` / `draw2d()` / `files()` / `d3()` / `audio()` / `ui()` / `textures()` / `assets()` / `log()` / `scenes()` / `pipeline()`.
4. Prefer engine facades over `com.badlogic.gdx` in game sources.
5. Frame contract (shared `GdxEngineHost` calls `pipeline().runFrame`): **update → physics → animation → particles → world (`render` + retained scene) → optional stock post → overlay (`renderOverlay` + AFTER_POST hooks)**. **Footgun:** with stock tint on, UI drawn in `render()` is tinted — sharp HUD / UiKit **must** use `renderOverlay()`. World Draw2D orthos to `viewport().logicalWidth/Height` under scale modes; overlay uses graphics width/height (opt-out: keep window `setOrtho2D` in world). Optional: `pipeline().setStockTint(r, g, b, a)` in `create`.

```java
public final class MyGame implements WorldsmithsGame {
  private EngineServices services;

  @Override
  public void create(EngineServices services) {
    this.services = services;
    services.scenes().load("scenes/menu.json"); // or switchTo(new Scene())
    services.graphics().setTitle("My game"); // best-effort; Android may ignore
    services.pipeline().setStockTint(0.2f, 0.4f, 1.0f, 0.35f); // optional world grade
  }

  @Override
  public void update(float delta) {
    if (services.input().isKeyDown(Key.LEFT)) { /* … */ }
    // Later: services.scenes().load("scenes/room_b.json");
  }

  @Override
  public void render() {
    // World pass (receives stock post when enabled) — logical/content under scale modes
    float w = services.viewport().logicalWidth();
    float h = services.viewport().logicalHeight();
    if (w <= 0f) {
      w = services.graphics().getWidth();
    }
    if (h <= 0f) {
      h = services.graphics().getHeight();
    }
    Draw2D g = services.draw2d();
    g.setOrtho2D(0f, 0f, w, h);
    g.begin(DrawMode.LINE);
    g.setColor(1f, 1f, 1f, 1f);
    g.line(0f, 0f, 100f, 0f);
    g.end();
  }

  @Override
  public void renderOverlay() {
    // HUD / UiKit after post — stays untinted; ortho to graphics width/height
    Draw2D g = services.draw2d();
    g.setOrtho2D(0f, 0f, services.graphics().getWidth(), services.graphics().getHeight());
  }

  @Override
  public void dispose() {
    // Author-owned resources only — host frees bag Draw2D after this returns.
  }
}
```

Headless tests: pass `new FakeEngineServices()` into `create`. See [Services](services.md), [Lifecycle](lifecycle.md), [Pipeline](pipeline.md), [Scene flow](scene-flow.md), [Input](input.md), [Clock](clock.md), [Graphics](graphics.md), [Draw2D](draw2d.md), [Files](files.md), [D3](d3.md), [Audio](audio.md), [Ui](ui.md), [Textures](textures.md), [Assets](assets.md), [Log](log.md).
