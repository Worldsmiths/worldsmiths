# Viewport (stub)

Bag seat: `services.viewport()` — scale modes, fixed logical/render resolution, present rect, and window↔content remap. Full guide page lands in ticket **05d** docs pass (T5).

## Resize (author-owned cameras / UI)

On `WorldsmithsGame.resize(w, h)`, update cameras and UiKit yourself — the engine does **not** auto-track:

```java
@Override
public void resize(int w, int h) {
  camera.setViewportSize(w, h);
  camera.update();
  services.uiKit().setViewport(w, h, Insets.ZERO, 1f);
}
```

For world hits under FIT letterboxing, prefer `viewport().windowToContent(mx, my, out)` first (gutter → miss). GDX `Camera.getPickRay` uses the same present/content rect; gutter throws `EngineException`.
