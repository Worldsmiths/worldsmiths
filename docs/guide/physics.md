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
2. **physics** — `physics().step(delta)` (engine-owned; authors do not call)
3. **animation** — `animation().tickAll(delta)` (engine-owned; see [Animation](animation.md))
4. **particle tick** — `particles().tickAll(delta)`
5. **world** — `game.render()` / retained scene reads updated transforms
6. **post** / **overlay** — as usual

While the host is paused, `runFrame` is skipped — physics freezes with the frame. See
[Lifecycle](lifecycle.md) and [Pipeline](pipeline.md). Do **not** animate `DYNAMIC` body
transforms — physics owns those poses (kinematic handoff → **06d**).

## Units and scale

Author space is **cell / transform units** (the same numbers on `Transform2D` and retained
draw). Internally both bags apply `Physics.DEFAULT_METERS_PER_CELL` (**1 cell = 1 m** by
default); override with `setMetersPerCell` when needed. GDX converts to Box2D meters; Fake
keeps author API in cells but applies the same scale to force/impulse response (effective mass
∝ `metersPerCell²`), so gravity rest stays matched and non-default scale changes force-driven
pose deltas the same way.

Gravity defaults to `(0, -20)` cell units / s² (`setGravity`). Forces, impulses, and linear
velocity on `Body2D` are also in author cell space.

`Transform2D.rotation` is **degrees**. GDX converts to Box2D radians at body create, STATIC
sync, and DYNAMIC writeback. Fake has no angular DOF and leaves rotation unchanged.

## Ownership (DYNAMIC vs STATIC)

| Mode | Pose ownership |
| --- | --- |
| `DYNAMIC` | Service owns pose after each step. **GDX** writes `Transform2D` x/y and **rotation in degrees**; **Fake** has no angular DOF and writes **x/y only**. |
| `STATIC` | Author owns pose — both Fake and GDX re-read the bound transform into the sim before each fixed step (floors / walls) |

Do **not** dual-write DYNAMIC transforms every frame. Apply forces / impulses / velocity in
`update` and let writeback move the node.

## Create / forces / contacts

```java
Physics physics = services.physics();

Transform2D floorPose = floorNode.get(Transform2D.class);
physics.createBody2D(
    new Body2DConfig().mode(BodyMode.STATIC).box(20f, 1f).density(1f),
    floorPose);

Transform2D cratePose = crateNode.get(Transform2D.class);
Body2D crate = physics.createBody2D(
    new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f),
    cratePose);

// in update:
crate.applyForce(0f, -5f);
crate.applyImpulse(2f, 0f);
crate.setLinearVelocity(0f, crate.linearVelocityY());

if (crate.inContactWith(other)) {
  // thin portable contact probe — no Box2D listener types on the public API
}
```

Null transform or invalid config (missing mode, non-positive box/density) → `EngineException`
with no sticky body for that create.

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
