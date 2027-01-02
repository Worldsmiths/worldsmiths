# Physics

Bag-owned 2D physics facade via `EngineServices.physics()`. Package:
`io.github.worldsmiths.core.physics`. Authors create bodies bound to live `Transform2D`; the
engine fixed-steps the world once per `pipeline().runFrame` after `update` and before particles.
Game sources never import LibGDX or Box2D types.

Fake bags wire a hybrid `FakePhysics` (record + toy collide/rest). GDX bags wire classic
`gdx-box2d:1.14.2` via the internal adapter (desktop / Android / iOS natives). Web / TeaVM uses
`gdx-box2d-gwt` only (same `com.badlogic.gdx.physics.box2d` API on pure-Java JBox2D) — the JNI
`gdx-box2d` jar must stay off the TeaVM classpath (`BufferUtils.getUnsafeBufferAddress`). Box2D
v3 is out of scope (**06**). 3D bodies are backlog **06b** (still open — this guide and
[`samples/physics`](../../samples/physics/) cover **2D only**).

Proof sample: [`samples/physics`](../../samples/physics/) — retained STATIC floor + two DYNAMIC
crates; forces only in `update`; Fake `:game:test` collide-then-rest; desktop README M1 checklist.

## Frame contract

Each displayed frame (`GdxEngineHost` → `pipeline().runFrame`):

1. **update** — `game.update(delta)` (apply forces / impulses / spawn poses here)
2. **scene physics bind** — engine-owned ScenePhysicsBinder walks live roots and creates bodies (authors do not call)
3. **physics** — `physics().step(delta)` (engine-owned; authors do not call)
4. **scene physics writeback** — DYNAMIC composed poses uncompose onto local `Transform2D` seats
5. **animation** — `animation().tickAll(delta)` (engine-owned; see [Animation](animation.md))
6. **particle binder sync** — engine-owned SceneParticleBinder (after animation, before tick; authors do not call)
7. **particle tick** — `particles().tickAll(delta)`
8. **world** — `game.render()` / retained scene reads updated transforms
9. **post** / **overlay** — as usual

While the host is paused, `runFrame` is skipped — physics freezes with the frame. See
[Lifecycle](lifecycle.md) and [Pipeline](pipeline.md). Do **not** animate `DYNAMIC` body
transforms — physics owns those poses. Drive movers with `KINEMATIC` (author pose) or
`CharacterBody2D` (author velocity).

## Units and scale

Author space is **cell / transform units** (the same numbers on `Transform2D` and retained
draw). Internally both bags apply `Physics.DEFAULT_METERS_PER_CELL` (**1 cell = 1 m** by
default); override with `setMetersPerCell` when needed. GDX converts to Box2D meters; Fake
keeps author API in cells but applies the same scale to force/impulse response (effective mass
∝ `metersPerCell²`), so gravity rest stays matched and non-default scale changes force-driven
pose deltas the same way.

Gravity defaults to `(0, -20)` cell units / s² (`setGravity`). Forces, impulses, and linear
velocity on `Body2D` are also in author cell space.

`Transform2D.rotation` is **degrees**. GDX converts to Box2D radians at body create, STATIC /
KINEMATIC sync, and DYNAMIC writeback. Fake writes the same DYNAMIC rotation in degrees.

Body pose is the **shape center**. Scene bind uses the **composed** ancestor `Transform2D`
center (same compose as retained 2D / particle bind). `CollisionShape2D.offsetX/Y` is a local
offset that rotates and scales with that composed pose; body center = composed pose + offset.
DYNAMIC writeback subtracts the offset and stores the node's **local** `Transform2D` so
retained sprites still read local pose. STATIC / KINEMATIC author pose stays local; each bind
pushes the composed pose into the sim.
Sprite default origin stays the dest **bottom-left** (`originX/Y` 0). A sprite that must sit
on the body uses `originX/Y` at half its size (for a 1×1 sprite, `0.5`).

## Ownership (DYNAMIC vs STATIC vs KINEMATIC vs character vs area)

| Kind | Pose ownership |
| --- | --- |
| `DYNAMIC` | Service owns pose after each step. Fake and GDX write `Transform2D` x/y and **rotation in degrees**. |
| `STATIC` | Author owns pose — both Fake and GDX re-read the bound transform into the sim before each fixed step (floors / walls) |
| `KINEMATIC` | Author owns pose. The service re-reads the transform each step and the body can push `DYNAMIC` bodies. Writeback does not overwrite the transform. |
| `CharacterBody2D` | Author owns `velocityX` / `velocityY`. The engine applies gravity, slides against solids, writes pose, and sets `grounded`. Writing `Transform2D` teleports the character on the next bind. |
| `Area2D` | Author owns pose. The fixture is a sensor: it overlaps without pushing. Poll `overlapping` / `justEntered` / `justExited` after the step. Solid contact stays on `inContactWith`. |

Do **not** dual-write DYNAMIC or character transforms every frame. Apply forces / impulses / velocity in
`update` and let writeback move the node. Move a kinematic platform by writing its `Transform2D`.
Set character walk speed on `CharacterBody2D.velocityX` and jump on `velocityY`. A non-zero
`velocityY` replaces vertical velocity that bind frame; `velocityY == 0` keeps the current
vertical velocity so gravity can run. Jump is a one-frame write; clear `velocityY` on later
frames or the jump velocity is re-applied.

Fake character slide uses axis-aligned bounds (circles as their bounding square) and separates
on the smaller overlap axis. GDX uses Box2D contacts, fixed rotation, and the same author
velocity contract. Rest height and `grounded` match within the documented epsilon; slide
distance and corner response can differ.

## Create / forces / contacts / queries

Defaults: `layer` **0**, `mask` **all bits**. Legal `layer` is **0..15**. Out of range fails
closed (`EngineException`, no sticky body). `mask` is a bitmask. The collision bit for a body
is `1 << layer`. Collision uses Box2D-style filters: two bodies touch only when each layer bit
is set in the other's mask. Fake uses axis-aligned bounds, including circles as their bounding
square; GDX uses Box2D box and circle fixtures.

```java
Physics physics = services.physics();

Transform2D floorPose = floorNode.get(Transform2D.class);
physics.createBody2D(
    new Body2DConfig().mode(BodyMode.STATIC).box(20f, 1f).density(1f),
    floorPose);

Transform2D cratePose = crateNode.get(Transform2D.class);
Body2D crate = physics.createBody2D(
    new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f).layer(0),
    cratePose);

Transform2D coinPose = coinNode.get(Transform2D.class);
physics.createBody2D(
    new Body2DConfig().mode(BodyMode.STATIC).circle(0.25f).layer(2).mask(1),
    coinPose);

// in update:
crate.applyForce(0f, -5f);
crate.applyImpulse(2f, 0f);
crate.setLinearVelocity(0f, crate.linearVelocityY());

if (crate.inContactWith(other)) {
  // thin portable contact probe — no Box2D listener types on the public API
}

RayHit2D hit = physics.raycast(cratePose.x, cratePose.y, cratePose.x, cratePose.y - 2f, 1);
if (hit.hit) {
  // hit.body, hit.pointX/Y, hit.normalX/Y
}

List<Body2D> nearby = physics.overlapCircle(cratePose.x, cratePose.y, 1f, -1);
```

A ray miss or a length-0 ray returns `hit=false` and does not throw. An overlap miss or empty
world returns an empty list. Rays and `overlapCircle` skip sensors. `Physics.overlapping` reports
sensor overlap for area polls; `inContactWith` stays the solid-contact probe.

Null transform or invalid config (missing mode, non-positive box/circle/density, layer outside
**0..15**) → `EngineException` with no sticky body for that create.

## Scene bodies

Place a body in scene JSON (or Java) with `Transform2D`, a body component, and `CollisionShape2D`
on the same node:

- `StaticBody2D` — STATIC; author owns pose. Fields: `layer` (default 0), `mask` (default all bits).
- `RigidBody2D` — `mode` `DYNAMIC` or `KINEMATIC` (default DYNAMIC), plus `layer` / `mask`.
- `CharacterBody2D` — author velocity (`velocityX` / `velocityY`, default 0), `layer` / `mask`,
  engine-owned `grounded`. Slide/rest; pose writeback like DYNAMIC.
- `Area2D` — sensor; `layer` / `mask`. Does not push. After the step: `overlapping()`,
  `justEntered()`, `justExited()`, and the same methods with a `Body2D` argument.
- `CollisionShape2D` — `kind` `BOX` (default) with positive `width`/`height`, or `CIRCLE` with
  positive `radius`. Optional `offsetX` / `offsetY` shift the body center from the node seat.

The engine binds visible nodes once per node identity on the first frame after load, before
`physics.step`. A second frame reuses the same bodies. Hidden parents skip that subtree. A body
node with no `Transform2D` is skipped and logged once. A non-positive shape fails closed for that
node and does not leave a sticky body. Scenes with no body components bind 0 bodies. Scene replace
disposes binder-owned bodies; additive unload leaves bodies on remaining roots.

`createBody2D` stays valid for imperative bodies.

## Scene teardown and dispose

`scenes().switchTo` / path `load` replace / `unload` clear the physics world via the bag
teardown hook — abandoned transforms stop receiving writeback. `physics().clear()` is
idempotent. `Body2D.dispose()` is idempotent. Bag dispose releases the Box2D world.

## Tests

```java
FakeEngineServices services = new FakeEngineServices();
FakePhysics physics = services.physics();
// create STATIC floor + DYNAMIC bodies, then:
for (int i = 0; i < 120; i++) {
  services.pipeline().runFrame(game, 1f / 60f);
}
// assert collide-then-rest on Transform2D within epsilon
```

See `FakePhysicsTest` and `samples/physics` `:game:test`. Fake lifecycle ≠ visual AC; desktop
smoke is the sample README M1 checklist. GDX adapter unit tests inject Box2D stubs so default CI
never constructs or steps a real `World`.
