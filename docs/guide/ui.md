# Ui

Bitmap font load, draw, and measure through `EngineServices.ui()`. Package: `io.github.worldsmiths.core`. No LibGDX types in the contract. Widgets are out of scope.

Loads use packaged **internal** asset paths only (same ceiling as [Files](files.md)).

## Ownership / dispose

`Ui` from the bag is a **factory**, not a disposable resource. Authors own dispose of every `Font` they create (`font.dispose()` when finished). Safe to call more than once.

## API

| Type / method | Meaning |
| --- | --- |
| `createFont(internalPath)` | Load a bitmap font; returns an author-owned `Font` |
| `Font.setColor(r, g, b, a)` | Tint for subsequent `drawString` calls (best-effort; default white). Overlay Font stays display-ortho and does not pan with a 2D camera |
| `Font.drawString(text, x, y)` | Draw text at default face scale (best-effort; must not fail the game) |
| `Font.drawString(text, x, y, sizePx)` | Draw at absolute logical size (best-effort; Gdx maps `sizePx / faceSize` with scale save/restore) |
| `Font.drawString(text, x, y, sizePx, maxWidth)` | Sized draw truncated to `maxWidth` with ellipsis (best-effort; prefers `…`, falls back to `"..."` when the face lacks U+2026 — sample `hud.fnt` uses ASCII) |
| `Font.measure(text, sizePx)` | Measure text at absolute logical size → `TextMetrics` (fail-closed) |
| `Font.dispose()` | Release native resources when finished |

Missing or unloadable paths throw unchecked `EngineException` with a message that includes the path. Do not call `drawString` or `measure` on a failed create. SpriteBatch is not part of this API.

Consecutive `drawString` calls on the same Font may share one GPU submit. The host flushes that Font batch at overlay pass end. Authors must not assume one submit per string. Disposed `drawString` stays best-effort and must not throw to fail the game.

## Usage

```java
private Font hud;

public void create(EngineServices services) {
  hud = services.ui().createFont("fonts/hud.fnt");
}

public void renderOverlay() {
  // Overlay Font stays display-ortho. Inset HUD text by graphics.safeInsets().
  // sizePx is absolute logical px (Theme body/title), not BMFont face units.
  // Gdx backends scale glyphs as sizePx / faceSize (faceSize from .fnt `info size=`).
  TextMetrics m = hud.measure("Score: 0", 18f);
  Insets insets = services.graphics().safeInsets();
  hud.setColor(1f, 1f, 1f, 1f);
  hud.drawString("Score: 0", insets.left + 8f, services.graphics().getHeight() - insets.top - 24f, 18f);
}

public void dispose() {
  if (hud != null) {
    hud.dispose();
    hud = null;
  }
}
```

## Honesty limits

- **Draw is best-effort.** Device or GPU glitches must not throw out of the facade to fail the game. Disposed `drawString` is the same: swallow, do not fail the game.
- **Font batching.** Consecutive overlay strings share one Font submit until the overlay pass ends. Fake still records one `DRAW_STRING` per call.
- **Measure is fail-closed.** Disposed or unusable fonts throw `EngineException` from `measure` — never soft-return dishonest advances. Unlike draw, measure failures are not swallowed.
- **Absolute `sizePx` vs faceSize.** Authors and UiKit pass absolute logical px (Theme `body`/`title`). Packaged `.fnt` `info size=` is the faceSize used only inside the Gdx seam as `scale = sizePx / faceSize` for measure and sized draw (save/restore). UiKit applies `uiScale` once when forming `sizePx` — do not multiply advances again in chrome layout.
- **Internal paths only.** Same packaging rules as Files — classpath / assetsDir; no external disk paths through this facade.
- Coordinate system / ortho are backend-defined (typically screen pixels with origin at bottom-left). Overlay Font stays **display-ortho** (`Gdx.graphics` width/height) and does not follow a world camera.
- `Font.setColor` is best-effort like draw. Fake records `SET_COLOR`. Disposed `setColor` must not fail the game.
- No widgets / layout API in this slice.

## Miss behaviour

```java
// throws EngineException — message contains the path
services.ui().createFont("does-not-exist.fnt");

Font font = services.ui().createFont("fonts/hud.fnt");
font.dispose();
font.measure("Play", 14f); // throws EngineException — disposed
```

## Tests

`FakeEngineServices.ui()` returns `FakeUi`. Seed with `putFont(path)`, then assert command kinds (`CREATE_FONT`, `SET_COLOR`, `DRAW_STRING`, `DISPOSE`) via `commands()` without a display. `FakeUi` `Font.measure` is available for HUD unit tests (fail-closed after dispose).
