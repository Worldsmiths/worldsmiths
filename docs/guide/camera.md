# 2D camera

Scene `@WsComponent` [`Camera2D`](../../runtime/ws-core/src/main/java/io/github/worldsmiths/core/Camera2D.java) pans and zooms retained 2D and WORLD 2D particles together. Pose lives on a sibling [`Transform2D`](scene-flow.md) and is the **view center in cells**. Game sources stay GDX-free.

No current camera keeps today’s bottom-left identity ortho covering logical size (Snake’s path). An authored identity camera that must match that frame sits at the logical-view center: for a 640×480 view, pose `(10, 7.5)` at zoom 1.

## Fields

| Field | Default | Meaning |
| --- | --- | --- |
| `zoom` | `1` | Magnification. Zoom 1 → one cell is 32 logical pixels; zoom 2 → 64. Values `<= 0` count as 1. |
| `current` | `false` | Candidate for the world 2D camera. |
| `visible` | `true` | Hidden cameras do not win. |

A camera needs a sibling `Transform2D`. Hidden `Camera2D`, hidden sibling transform, or hidden ancestor transform does not win. Missing parent transform is identity. Nested cameras use the composed parent pose.

**Winner:** first current visible camera across live [`scenes().roots()`](scene-flow.md) in walk / insert order.

```json
{
  "name": "cam",
  "components": [
    { "type": "Transform2D", "x": 10.0, "y": 7.5, "rotation": 0.0, "scaleX": 1.0, "scaleY": 1.0, "visible": true },
    { "type": "Camera2D", "zoom": 1.0, "current": true, "visible": true }
  ]
}
```

## Bag read

`EngineServices.worldCamera2D()` returns a GDX-free [`Camera2DView`](../../runtime/ws-core/src/main/java/io/github/worldsmiths/core/Camera2DView.java): composed pose in cells, zoom, and whether a current camera is active. No current camera → identity / inactive. This is a read of the live scene, not an author setter.

The host applies that world projection to retained 2D and WORLD 2D particles. Overlay Font, overlay Draw2D, and OVERLAY particles stay display-sized and do not pan.

## Draw2D helper

World Draw2D stays author-owned. Call `draw2d().applyCamera2D()` to use the same projection as retained / WORLD particles. Authors who skip it keep `setOrtho2D`. Snake stays on identity `setOrtho2D`. See [Draw2D](draw2d.md).

## Pointer

`viewport().windowToWorld2D(windowX, windowY, outXy)` maps window → content → Y-flip → camera and writes world pixels (Y-up). Returns `false` on letterbox miss. D3 `getPickRay` stays Input-space Y-down — do not flip Y for 3D pick. See [Viewport](viewport.md) and [D3](d3.md).

## Sample

[`samples/sprites`](../../samples/sprites/) authors a current camera at the 640×480 identity center, a WORLD emitter, and overlay HUD. Arrows pan one cell; `Q`/`E` zoom; `C` toggles current; `F` enables FIT.
