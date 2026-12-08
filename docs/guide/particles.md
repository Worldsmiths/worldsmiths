# Particles

Bag-owned CPU particle/emitter facade via `EngineServices.particles()`. Package:
`io.github.worldsmiths.core.particles`. Authors create 2D and thin 3D (billboard) emitters; the
engine ticks live emitters once per `pipeline().runFrame` after `update`, then auto-draws by pass
tag in the world and overlay slots. Game sources never import LibGDX particle types.

**05c is CPU-only.** This facade does **not** claim GPU/compute particle simulation. GPU sim is
ticket **12b** (or equivalent follow-on).

Proof sample: [`samples/particles`](../../samples/particles/) — world vs overlay 2D sparks under
stock tint, plus a thin 3D billboard emitter.

## Frame contract

Each displayed frame (`GdxEngineHost` → `pipeline().runFrame`):

1. **update** — `game.update(delta)`
2. **physics** — `physics().step(delta)` (engine-owned; authors do not call)
3. **animation** — `animation().tickAll(delta)` (engine-owned; see [Animation](animation.md))
4. **particle tick** — `particles().tickAll(delta)` (engine-owned; authors do not call)
5. **world** — `game.render()` / retained scene, then world-tagged particle draw
6. **post** — optional stock fullscreen tint
7. **overlay** — `game.renderOverlay()`, then overlay-tagged particle draw

With stock tint on, **world-tagged** particles are captured and graded with the world.
**Overlay-tagged** particles draw after post and stay sharp. See [Pipeline](pipeline.md) and
[`samples/postfx`](../../samples/postfx/).

## Create / emit

```java
Particles particles = services.particles();

Emitter2D sparks = particles.createEmitter2D(new Emitter2DConfig()
    .texture("textures/spark.png")
    .pass(ParticlePass.WORLD)
    .maxParticles(64));
sparks.setPosition(120f, 80f);
sparks.emit();

// Thin 3D billboard — bag worldCamera is already the particles active camera (05o).
// Override when needed (also drives retained 3D):
PerspectiveCamera cam = services.d3().createPerspectiveCamera(55f, w, h);
cam.setPosition(0f, 1.2f, 3.5f);
cam.lookAt(0f, 0.5f, 0f);
cam.update();
services.setWorldCamera(cam); // forwards into particles.setActiveCamera

Emitter3D smoke = particles.createEmitter3D(new Emitter3DConfig()
    .texture("textures/spark.png")
    .pass(ParticlePass.WORLD)
    .billboard()
    .maxParticles(64));
smoke.setPosition(0.6f, 0.4f, 0f);
smoke.emit();
```

No per-frame sprite or `ModelInstance` spam — the engine advances and draws inside `runFrame`.

## Emitter2D positions under scale modes

Place **WORLD**-tagged `Emitter2D` positions in **logical / content** pixels
(`viewport().logicalWidth()` / `logicalHeight()`) — the same space as world Draw2D and retained
under FIT and other opt-in scale modes. **OVERLAY**-tagged emitters stay in **display / window**
pixels (`graphics()` width/height). Raw 1:1 has logical = window, so existing window-pixel
placements keep working. Engine 2D particle draw is **pass-aware** (WORLD=logical,
OVERLAY=display); author Draw2D is **not** auto-orthoed — see [Draw2D](draw2d.md). See also
[Viewport](viewport.md). (`samples/particles` stays raw-only; scale-mode particle AT is in
[`samples/postfx`](../../samples/postfx/).)

**Breaking (05h / migrate):** Under opt-in scale modes, WORLD 2D particle ortho matches logical /
content (no longer full-window `graphics` for both passes). Relocate WORLD emitters into logical
pixels; leave OVERLAY emitters in display pixels. No dual-mode flag — raw 1:1 stays bit-stable.

## Caps

| Cap | Default | Behavior when exceeded |
| --- | --- | --- |
| Global live particles | `Particles.DEFAULT_MAX_PARTICLES` (1024) | Emit is best-effort (no throw) |
| Global live emitters | `Particles.DEFAULT_MAX_EMITTERS` (64) | Create fails closed (`EngineException`) |
| Per-emitter max | config (`Emitter2DConfig` / `Emitter3DConfig`, default 256) | Emit best-effort |

The global particle cap is a **worst-case reservation**, not a count of `emit()` calls. Each
successful `emit()` reserves that emitter’s `maxParticles` (or whatever remains in the global
pool) and clamps the underlying effect to that reservation; `stop()` / `dispose()` release it.
Raise with `particles.setMaxParticles(...)` / `setMaxEmitters(...)` and per-emitter
`maxParticles(...)` when you need more budget. Soft sample-scale defaults protect mobile/web.

## Fail-closed create

Missing or unloadable texture paths throw `EngineException` at create — no sticky half-built
emitter. Texture bind goes through [`textures()`](textures.md) / the engine cache only; particle
adapters never set LibGDX effect `ownsTexture`.

## Thin 3D camera

`particles().setActiveCamera(Camera)` is the bag-level active camera for billboard draw. Null skips
3D GPU submit. Prefer `services.setWorldCamera(...)` (05o) so retained 3D and particles share one
instance — avoid borrowing the last author `ModelBatch.begin` camera. Cameras come from
[`d3()`](d3.md) (`createPerspectiveCamera` / `createOrthographicCamera`). Bag construct installs a
default world camera; scene Camera3D components are **05q**.

## Dispose

`Emitter2D` / `Emitter3D` `dispose()` is idempotent. Call when done; bag teardown also releases
engine GPU pools.

## Out of this slice

| Topic | Ticket |
| --- | --- |
| Scene / `@WsComponent` emitters | **05l** |
| Packaged `.p` / `.pfx` AssetKind + atlas | **05m** |
| GPU / compute particle sim | **12b** |
| Custom GLSL particle shaders | **05e** |

## Tests

`FakeEngineServices.particles()` returns a recording `FakeParticles`. Assert CREATE / EMIT /
UPDATE / DRAW_WORLD / DRAW_OVERLAY / DRAW_3D / DIE / DISPOSE index order after `runFrame` — see
`FakeParticlesTest` and `samples/particles` `:game:test`. Fake lifecycle ≠ visual AC; desktop smoke
is the human checklist in the sample README.
