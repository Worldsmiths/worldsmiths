# Scene flow

Replace-only scene load/switch/unload through `EngineServices.scenes()`. Package: `io.github.worldsmiths.core`. No LibGDX types in the contract.

Use this instead of a sticky `createScene` retain (removed). The first scene becomes current inside `create(EngineServices)` via `load` or `switchTo`. The shared `GdxEngineHost` draws and updates `scenes().current()` each frame (null-safe when unloaded).

Demos:

- [`samples/flow`](../../samples/flow/) — stub menu → gameplay → room_b via three packaged SceneCodec JSONs (`assets/scenes/menu.json`, `gameplay.json`, `room_b.json`). SPACE / ENTER / touch advances one hop per rising edge.
- [`samples/shell`](../../samples/shell/) — product-shell menu → gameplay via UiKit focus / activate (`ui_accept` or pointer) and `scenes().load`; clears UiKit on hop. See [UiKit](uikit.md) and [Input](input.md#uiactions).
- [`samples/mesh3d`](../../samples/mesh3d/) — SceneCodec **MeshInstance3D** (05k/05o): path `load` requests MESH; bag world camera/env + host retained 3D draw (empty author `render()`).
- [`samples/particles-scene`](../../samples/particles-scene/) — SceneCodec **Emitter2D** / **Emitter3D** (05l): path `load` preloads emitter textures; bag particle binder syncs after animation (empty author `render()`). Imperative bridge remains [`samples/particles`](../../samples/particles/).

## API

| Method | Meaning |
| --- | --- |
| `load(path)` | Sync path helper: read → SceneCodec decode → preload distinct Sprite / `MeshInstance3D.albedoMap` / `Emitter2D.texture` / `Emitter3D.texture` keys → request distinct `MeshInstance3D.mesh` keys as `AssetKind.MESH` → exit previous → enter new → set current |
| `switchTo(scene)` | Replace with an already-built `Scene` (no Files/Codec; **no** sync texture preload / MESH request — path `load` owns that warm-up) |
| `unload()` | Exit current (if any) and clear `current()` to null |
| `current()` | Active scene, or null before the first successful load/switch and after `unload` |
| `setRegistry(registry)` | Component registry for path `load` / SceneCodec; defaults to `ComponentRegistries.builtins()` |
| `addTeardownHook(hook)` | Register a `SceneTeardownHook` invoked when a scene exits (replace or unload). List starts empty — seam for ticket 14 (ECS bake) |

Paths are packaged **internal** asset paths (forward slashes; same ceiling as [Files](files.md)).

## Usage

```java
public void create(EngineServices services) {
  this.services = services;
  // Optional: custom registry before the first path load
  services.scenes().setRegistry(ComponentRegistries.builtins());
  services.scenes().load("scenes/menu.json");
}

public void update(float delta) {
  // Later hop (e.g. stub menu activate):
  services.scenes().load("scenes/gameplay.json");
  // Or adopt an in-memory tree (author preloads textures if needed):
  // services.scenes().switchTo(built);
}
```

Lifecycle on a successful replace: exit previous (if any) → run teardown hooks → set current → enter new. Enter completes before `load` / `switchTo` returns. Loading the same path again is a full replace (exit + enter), not a cached no-op.

After `unload()`, `current()` is null and retained SceneWalk / host draw yields no sprite commands.

## Fail keep previous

Missing file or undecodable JSON throws `EngineException` (message includes the path; cause may wrap codec/files failure). There is **no** exit/swap: `current()` stays the previous scene. Retry by calling `load` again.

```java
try {
  services.scenes().load("scenes/missing.json");
} catch (EngineException e) {
  // current() unchanged; log and retry or stay
  services.log().warn("Scenes", e.getMessage());
}
```

Texture preload failures during path `load` also fail closed (same throw; previous current kept) — see [Textures](textures.md).

## Sync preload and MESH request on path load

`load(path)` walks the decoded tree **before** the scene becomes current for:

- distinct non-blank `Sprite.texture`, `MeshInstance3D.albedoMap`, `Emitter2D.texture`, and `Emitter3D.texture` keys → `textures().preload`
- distinct non-blank `MeshInstance3D.mesh` keys → `assets().request(key, AssetKind.MESH)`

MESH stays async: load does not wait for `COMPLETE`. Binders / draw paths skip nodes until the handle reaches `COMPLETE` (no sync hitch on mesh decode). `switchTo` does not preload or request — warm keys yourself or use path `load`.

### Retained 3D mesh draw (05o)

The host retained world pass binds `Transform3D` + `MeshInstance3D` when MESH is `COMPLETE`, refreshes pose / flat material overrides, and draws with the bag [`worldCamera` / `worldEnvironment`](d3.md#retained-scene-meshes-05o) (defaults prevent black-by-omission). **Engine-owned Models** release on scene replace/unload — authors do not construct a sync helper or dispose those Models. Empty author `render()` still shows scene meshes. Scene Camera3D / Environment components are **05q**; Transform3D ancestor visibility is **05r**; author nested `Material` is **05p**.

```java
services.scenes().load("scenes/mesh3d.json");
// update: mutate MeshInstance3D.albedoMap etc.
// render: empty — host draws retained 3D then 2D
```

### Scene particles (05l)

Path `load` preloads `Emitter2D` / `Emitter3D` texture keys with Sprite / albedoMap. The bag
particle binder create-once / pose / emit after animation and before `particles().tickAll` —
authors do not call `createEmitter*` for placed FX. See [Particles](particles.md#scene-seat-05l).

```java
services.scenes().load("scenes/particles-scene.json");
// render: empty — binder syncs scene emitters; host ticks and draws
```

Textures stay in the engine-owned cache across hops; this slice does **not** evict per scene (see honesty).

## Enter / exit and teardown hooks

Fake and production impls run exit then enter around every successful replace. `addTeardownHook` registers callbacks that run on exit (replace or unload), after the exit lifecycle step and before current is cleared or replaced.

The bag registers physics clear, animation teardown, and **particle binder** release on this seam so
replace/unload drops live bodies, scene animations, and **binder-owned** emitters (imperative
`createEmitter*` handles survive until author dispose). Abandoned `Transform2D` stop receiving
writeback. Ticket 14 owns ECS bake through the same list — do not invent bake behaviour here.

```java
services.scenes().addTeardownHook(leaving -> {
  // ticket 14: bake / release scene-owned resources
});
```

Do not keep stale `Node` / component references across a replace — rebind from `current()` after a hop.

## Honesty limits

- **Replace only.** One `current()` scene. No additive / stack scenes; in-scene pause / Settings chrome uses [UiKit](uikit.md) `modalOverlay` (shell Settings), not a second Scenes current.
- **No visual transitions.** Instant swap — no fades or cross-dissolves.
- **No async-gated switch.** Path load is sync for JSON + texture preload (may hitch). MESH keys are only *requested* on load — completion is still async via [`assets()`](assets.md); skip draw/bind until `COMPLETE`.
- **No per-scene texture eviction.** Cache grows with distinct keys across hops until the host/bag tears down.
- **No ECS bake in this slice.** Teardown hooks are the empty seam; ticket 14 owns bake.
- **`createScene` is gone.** First scene loads in `create` via `scenes()`; the host never retains a create-time scene identity.

## Tests

`FakeEngineServices.scenes()` returns `FakeScenes`. Assert ordered `commands()` kinds (`LOAD`, `SWITCH`, `UNLOAD`, `EXIT`, `ENTER`, `FAIL_KEEP_PREVIOUS`) without a display. Seed scene JSON with `files().putInternal(...)`, texture keys with `textures().putTexture(...)`, then `load` / `switchTo` / `unload` and check `current()`. Call `clear()` between cases when reusing one fake.

See `samples/flow` (`FlowGameTest`) for menu → gameplay → room_b Fake hops (≥2 replaces after the initial load). See `samples/shell` (`ShellGameTest`) for UiKit-driven Play → gameplay EXIT/ENTER.
