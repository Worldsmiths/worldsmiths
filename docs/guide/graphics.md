# Graphics

Logical client size and a best-effort window title via `EngineServices.graphics()`. Package: `io.github.worldsmiths.core`. This is meta only — not a draw API (see [Draw2D](draw2d.md)).

## API

| Method | Meaning |
| --- | --- |
| `getWidth()` / `getHeight()` | Logical client size in the same pixels as `safeInsets()` |
| `setTitle(String title)` | Best-effort window title |
| `safeInsets()` | Safe-area insets in the same logical pixels as `getWidth()` / `getHeight()`. Always non-null. Leave them unscaled by backbuffer size or `density()`. Does not invent padding |
| `density()` | Logical pixel density relative to mdpi (`1` = 160 dpi). Pass as UiKit `uiScale` so overlay leaves keep a similar physical size; safe insets stay in graphics pixels |

Physical backbuffer size is not this facade. LibGDX `Graphics.getBackBufferWidth()` / `getBackBufferHeight()` report it. Draw2D converts a logical scissor through `HdpiUtils` when that scale is not 1 (see [Draw2D](draw2d.md)).

## Safe insets

Pass `graphics.safeInsets()` into [`UiKit.setViewport`](uikit.md). Do not replace them with a height-based notch or status-bar heuristic. [`samples/shell`](../../samples/shell/), [`samples/i18n`](../../samples/i18n/), [`samples/save`](../../samples/save/), [`samples/net`](../../samples/net/), [`samples/relay`](../../samples/relay/), and [`samples/uikit-text`](../../samples/uikit-text/) all do this. Those samples pass [`density()`](#api) as `uiScale`, except [`samples/net`](../../samples/net/), whose documented scale is `uiScale ≈ width/360`.

Generated web `index.html` includes `viewport-fit=cover` so a notched browser can report CSS safe-area. Web `safeInsets()` reads `env(safe-area-inset-*)` in the same logical pixels as `getWidth()` / `getHeight()`. If that CSS read fails or returns nothing, insets stay `Insets.ZERO` and overlay layout still succeeds.

| Platform | `safeInsets()` |
| --- | --- |
| Desktop (LWJGL3) | `Insets.ZERO` |
| Web (TeaVM) | CSS `env(safe-area-inset-*)` when the page reports them; otherwise `Insets.ZERO`. Itch iframe zeros are expected: the iframe often cannot see the device cutout |
| Android | Host cutout insets when generated `AndroidConfig.renderUnderCutout` is on (the default) and the device reports a cutout. Turning cutout drawing off keeps host zeros. This facade adds no padding of its own |
| Fake | `FakeGraphics.setSafeInsets`; default `Insets.ZERO` |

Keyboard occlusion stays off `safeInsets()`. When the on-screen keyboard opens, these insets do not grow.

## Honesty

`setTitle` may be applied on desktop/web and **ignored on Android** (and other platforms without a window title). It never throws for an unsupported platform — treat it as fire-and-forget UI chrome, not a required side effect.

Ship samples keep publishing the title so Playwright and title tests stay green. Draw the score as overlay text in `renderOverlay`, inset by `safeInsets()`, so Android still shows the HUD when the title is ignored. Overlay Font stays display-ortho.

## Usage

```java
public void create(EngineServices services) {
  this.services = services;
  Graphics g = services.graphics();
  g.setTitle("My game");
}

public void update(float delta) {
  Graphics g = services.graphics();
  int w = g.getWidth();
  int h = g.getHeight();
  g.setTitle("Score: " + score); // best-effort; Android may ignore
}

public void renderOverlay() {
  // hud is the Font created from services.ui(); overlay stays display-ortho.
  Insets insets = services.graphics().safeInsets();
  hud.setColor(1f, 1f, 1f, 1f);
  hud.drawString("Score: " + score, insets.left + 8f, services.graphics().getHeight() - insets.top - 24f, 18f);
}
```

## Tests

`FakeEngineServices.graphics()` returns a mutable `FakeGraphics`: `setSize`, `setSafeInsets`, `setDensity`, plus `lastTitle()` for the most recent `setTitle` argument.
