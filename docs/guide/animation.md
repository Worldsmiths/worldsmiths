# Animation

Bag-owned tween / keyed-play facade via `EngineServices.animation()`. Package:
`io.github.worldsmiths.core.animation`. Authors bind live `Transform2D` / `Sprite` /
`Transform3D` fields; the engine advances live plays once per `pipeline().runFrame` after
physics and before particles. Game sources never import LibGDX tween / Scene2D Action types.

Fake bags wire `FakeAnimation` (record + field writeback). GDX bags wire `DefaultAnimation`
(Ease → LibGDX `Interpolation` behind the firewall).

Proof sample: [`samples/animation`](../../samples/animation/) — 2D position tween + keyed sprite
alpha, plus Transform3D tween with a sample `ModelInstance` bridge; Fake `:game:test` proves
fields move without sample-local lerp; desktop README M1 / M2 checklists.

## Frame contract

Each displayed frame (`GdxEngineHost` → `pipeline().runFrame`):

1. **update** — `game.update(delta)` (do **not** lerp animation-driven fields here)
2. **physics** — `physics().step(delta)` (engine-owned; authors do not call)
3. **animation** — `animation().tickAll(delta)` (engine-owned; authors do not call)
4. **particle tick** — `particles().tickAll(delta)`
5. **world** — `game.render()` / retained scene reads updated fields
6. **post** / **overlay** — as usual

While the host is paused, `runFrame` is skipped — animation freezes with the frame. See
[Lifecycle](lifecycle.md) and [Pipeline](pipeline.md).

## Ownership (physics vs animation)

Do **not** bind animation to a `DYNAMIC` physics body transform. Physics owns that pose after
each step; dual-write is an author error. Animate free transforms / sprites, or wait for
kinematic handoff (**06d**). See [Physics](physics.md).

## Tween / keyed API

```java
Animation anim = services.animation();

Transform2D pose = mover.get(Transform2D.class);
AnimationHandle handle = anim.tweenTransform2D(pose, 10f, 4f, 1f, Ease.SMOOTH);

Sprite sprite = node.get(Sprite.class);
anim.playSprite(
    sprite,
    SpriteChannel.A,
    KeyframeTrack.floats(0f, 1f, 0.5f, 0.25f, 1f, 1f));

Transform3D cube = cubeNode.get(Transform3D.class);
anim.tweenTransform3D(cube, 1.2f, 0.4f, 0f, 1f, Ease.LINEAR);

// Optional: stop leaves the mid-value; further ticks do not write. Idempotent.
handle.stop();
```

| Factory | Target |
| --- | --- |
| `tweenTransform2D` / `playTransform2D` | Live `Transform2D` (`Channel2D`: X, Y, ROTATION in degrees, SCALE_X, SCALE_Y) |
| `tweenSpriteAlpha` / `tweenSpriteTint` / `playSprite` | Live `Sprite` (`SpriteChannel`: R, G, B, A) |
| `tweenTransform3D` / `playTransform3D` | Live `Transform3D` (`Channel3D`: position / rotation / scale / tint) |

`Ease`: `LINEAR`, `SMOOTH`. `KeyframeTrack.floats(time, value, …)` — non-decreasing times;
empty / null track or null target / non-positive duration → `EngineException` (fail closed; no
live play).

Authors do **not** call `tickAll` — the shared pipeline does. `clear()` runs on scene
replace/unload (physics peer).

## Sample mesh bridge (3D)

Retained 2D reads `Transform2D` / `Sprite` automatically. For 3D, the sample (and typical
authors) copy `Transform3D` into a `ModelInstance` each `render` after animation writeback:

```java
instance.setTranslationAndScaling(tx.x, tx.y, tx.z, tx.scale, tx.scale, tx.scale);
```

## Retained 2D pose

Retained 2D draws composed `Transform2D` position, **rotation in degrees**, and scale, plus
`Sprite` width/height in cells (0, omitted, or negative = one cell), origin (default
bottom-left), and stable `layer` order. Child cells are parent-relative. Identity Snake scenes
with omitted size, origin 0, rotation 0, and scale 1 keep 32×32 unrotated cells. Human smoke of
a rotation or scale tween should show spin and dest size change.

## Visible UAT limits

Human smoke may still focus on **position and/or tint** for the animation sample. Rotation and
scale writebacks are visible on retained 2D after this increment.

## Backlog

| Ticket | Topic |
| --- | --- |
| **08b** | Sprite region / UV / flipbook |
| **08c** | SceneCodec animation components |
| **08e** | Path / spline / camera follow |
| **06d** | Kinematic physics handoff (safe animate ↔ physics) |

Out of this facade: skinned `AnimationController` clips, handle pause/seek, free-float tweens,
Mecanim/Sequencer/editor timeline, `AssetKind` animation clips.

## Tests

```java
FakeEngineServices services = new FakeEngineServices();
// create binds tween + keyed + Transform3D, then:
game.update(1f); // must not change driven fields
for (int i = 0; i < 60; i++) {
  services.pipeline().runFrame(game, 1f / 60f);
}
// assert Transform2D / Sprite / Transform3D within epsilon
```

See `FakeAnimationTest`, `DefaultAnimationTest`, `AnimationScheduleTest`, and
`samples/animation` `:game:test`. Fake lifecycle ≠ visual AC; desktop smoke is the sample
README M1 / M2 checklists.
