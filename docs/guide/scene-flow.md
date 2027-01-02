# Scene flow

Scene load / add / pack / instance / unload through `EngineServices.scenes()`. Package: `io.github.worldsmiths.core`. No LibGDX types in the contract.

Use this instead of a sticky `createScene` retain (removed). The first scene becomes current inside `create(EngineServices)` via `load` or `switchTo`. The shared `GdxEngineHost` draws and updates **all** `scenes().roots()` each frame (insert order); `current()` is the settable **active** pointer among them (null-safe when unloaded).

Demos:

- [`samples/additive`](../../samples/additive/) — base → additive chunk → pack+instance ×2 → thin overlay → selective unload → cascade replace. SPACE / ENTER / touch advances one hop per rising edge. Five packaged SceneCodec JSONs under `assets/scenes/`.
- [`samples/flow`](../../samples/flow/) — replace-only regression: stub menu → gameplay → room_b via three packaged SceneCodec JSONs. SPACE / ENTER / touch advances one hop per rising edge.
- [`samples/shell`](../../samples/shell/) — product-shell menu → gameplay via UiKit focus / activate (`ui_accept` or pointer) and `scenes().load`; clears UiKit on hop. See [UiKit](uikit.md) and [Input](input.md#uiactions).
- [`samples/mesh3d`](../../samples/mesh3d/) — SceneCodec **MeshInstance3D** (05k/05o) plus scene **Camera3D** / **SceneEnvironment** (05q): path `load` requests MESH; host retained 3D draw (empty author `render()`).
- [`samples/particles-scene`](../../samples/particles-scene/) — SceneCodec **Emitter2D** / **Emitter3D** (05l): path `load` preloads emitter textures; bag particle binder syncs after animation (empty author `render()`). Imperative bridge remains [`samples/particles`](../../samples/particles/).
- [`samples/sprites`](../../samples/sprites/) — SceneCodec **Camera2D** + posed sprites; arrows pan, Q/E zoom, C toggles current. See [2D camera](camera.md).

## Five jobs

| Job | API | Meaning |
| --- | --- | --- |
| **Replace** | `load(path)` / `switchTo(scene)` | Decode or adopt next; **exit every live root**; enter next as sole active root |
| **Additive** | `add(path\|PackedScene\|Scene)` | Attach a sibling live root (in-memory/`PackedScene` forms clone like `instance`); prior roots stay; returns `SceneInstance` |
| **Instance** | `instance(path\|PackedScene\|Scene, parent?)` | Clone under optional parent (`null` → new live root; non-null → graft); returns `SceneInstance` |
| **Pack** | `pack(path)` | Decode + warm once into an author-held `PackedScene` (not live); spawn many via `instance` / `add` |
| **Active** | `setCurrent(scene)` / `current()` / `roots()` | Active pointer among live roots; host still draws all `roots()` |

Selective unload is `SceneInstance.dispose()` — exits or detaches **only that handle** (scoped teardown). No-arg `unload()` and replace **cascade** every live root.

```java
services.scenes().load("scenes/base.json");                    // replace
SceneInstance chunk = services.scenes().add("scenes/chunk.json"); // additive
PackedScene enemy = services.scenes().pack("scenes/enemy.json");  // pack
Node spawn = services.scenes().current().find("spawn");           // base tree
SceneInstance a = services.scenes().instance(enemy, spawn);       // instance ×N
SceneInstance b = services.scenes().instance(enemy, spawn);
services.scenes().setCurrent(chunk.scene());                      // active among many
a.dispose();                                                      // selective
services.scenes().load("scenes/next.json");                       // cascade replace
```

## Find by name

`Scene.find(name)` and `Node.find(name)` return the first node whose `name` equals the argument. Match is exact (case-sensitive). Hidden nodes still match — `Transform2D.visible = false` / a hidden `Transform3D` skip draw, not lookup. A miss and `find(null)` both return `null`.

- **`Node.find`** matches the receiver first, then descendants in preorder.
- **`Scene.find`** walks top-level `nodes` in list order, then each node's tree. It does not match `Scene.name`.
- Lookup stays on the receiver `Scene` or `Node`. Sibling live `scenes().roots()` are not searched — call `find` on the scene or subtree you mean.

```java
Scene base = services.scenes().current();
Node spawn = base.find("spawn");                 // top-level or nested under base
Node coin = spawn.find("coin");                  // spawn, then descendants
Node other = services.scenes().roots().get(1).find("spawn"); // other live root, if any
```

After a cascade replace, rebind with `find` on the new `current()` / live `roots()`. See `samples/additive` for graft-under-spawn (`instance(enemy, spawn)`).

## API

| Method | Meaning |
| --- | --- |
| `load(path)` | Sync path helper: read → SceneCodec decode → preload distinct Sprite / `MeshInstance3D.albedoMap` / `Emitter2D.texture` / `Emitter3D.texture` keys → request distinct `MeshInstance3D.mesh` keys as `AssetKind.MESH` → **cascade-exit every live root** → enter new as sole current |
| `switchTo(scene)` | Cascade-replace with an already-built `Scene` (no Files/Codec; **no** sync texture preload / MESH request — path `load` owns that warm-up) |
| `unload()` | Cascade-exit every live root and clear `roots()` / `current()` to empty / null |
| `add(path\|PackedScene\|Scene)` | Attach sibling live root without exiting others; path form warm-ups like `load`; `PackedScene`/`Scene` forms clone into the registry (author identity stays out) |
| `pack(path)` | Author-held packed prototype; does not register a live root; no process-global path cache |
| `instance(path\|PackedScene\|Scene, parent)` | Clone; `parent == null` → new live root; else graft under parent (must be under a live `roots()` tree; handle holds parent edge — no `Node.parent` field) |
| `current()` | Active scene among `roots()`, or null before the first successful load/switch and after `unload` |
| `roots()` | Live sibling roots in registry insert order (host draw order); unmodifiable snapshot |
| `setCurrent(scene)` | Set active among live roots; non-member throws `EngineException` (previous active unchanged) |
| `setRegistry(registry)` | Component registry for path `load` / SceneCodec; defaults to `ComponentRegistries.builtins()` |
| `addTeardownHook(hook)` | `SceneTeardownHook` on exit (replace, unload, or selective). Scope release to the leaving root/subtree |
| `addCascadeEndHook(hook)` | Fires after cascade replace / no-arg unload exits and clears `roots()` (hooks see empty live set); replace enters next only after; selective dispose does **not** fire cascade end |

Paths are packaged **internal** asset paths (forward slashes; same ceiling as [Files](files.md)).

## Active vs roots

- **`roots()`** — every live sibling scene the host draws/syncs (insert order).
- **`current()`** — the active pointer among those roots (settable via `setCurrent`). Authors who only need one scene can ignore multi-root and keep using `load` / `current()` as before; semantics of replace now cascade all roots.

After selective `dispose()`, the base (and any other non-disposed roots) remain in `roots()` with the same identity. After cascade replace / `unload()`, only the next scene (or none) remains.

## Cascade on replace

Successful `load` / `switchTo` / no-arg `unload()` exits **every** previously live root, then enters the next (or clears). Additive `add` and grafted `instance` do **not** cascade. Failed path pack/add/instance/load throw `EngineException` (path in message) and **keep** the prior live set — no partial attach.

## UiKit overlay and additive overlay

Both are valid:

- **UiKit** `modalOverlay` — in-tree chrome / Settings (see [UiKit](uikit.md); shell sample).
- **Additive overlay** — a thin sibling scene via `scenes().add(...)` (see [`samples/additive`](../../samples/additive/) overlay hop).

Product-default pause/Settings via additive overlay is deferred (**11h**); UiKit remains the shipped shell pattern.

## Usage

```java
public void create(EngineServices services) {
  this.services = services;
  // Optional: custom registry before the first path load
  services.scenes().setRegistry(ComponentRegistries.builtins());
  services.scenes().load("scenes/menu.json");
}

public void update(float delta) {
  // Replace hop:
  services.scenes().load("scenes/gameplay.json");
  // Or additive / instance (see Five jobs):
  // services.scenes().add("scenes/chunk.json");
}
```

Lifecycle on a successful replace: exit each live root (teardown hooks scoped to leaving) → clear `roots()` / `current()` → cascade-end hooks (empty live set) → set sole current → enter new. No-arg `unload()` uses the same exit → clear → cascade-end ordering. Outstanding `SceneInstance` handles are invalidated on cascade so later `dispose()` is a no-op. Enter completes before `load` / `switchTo` returns. Loading the same path again is a full cascade replace (exit + enter), not a cached no-op.

After `unload()`, `current()` is null, `roots()` is empty, and retained SceneWalk / host draw yields no sprite commands.

### Retained 2D parent pose

Child `Transform2D` cells are **parent-relative**. The walk composes ancestor translation, rotation (degrees), and scale. A parent with no `Transform2D` contributes identity. `Transform2D.visible` defaults **true**; a hidden transform skips that node and its subtree. `Sprite.visible = false` still skips only that sprite. Nested JSON that stored absolute child cells shifts — author those cells as local to the parent. Grafted `instance(..., spawn)` sits at the spawn pose plus the prefab's local cells (additive child-count checks stay the same; dest pixels follow the parent).

## Fail keep previous

Missing file or undecodable JSON throws `EngineException` (message includes the path; cause may wrap codec/files failure). There is **no** exit/swap: live roots stay as they were. Retry by calling again.

```java
try {
  services.scenes().add("scenes/missing.json");
} catch (EngineException e) {
  // roots() / current() unchanged; log and retry or stay
  services.log().warn("Scenes", e.getMessage());
}
```

Texture preload failures during path `load` / `add` / `pack` / `instance` also fail closed (same throw; prior live set kept) — see [Textures](textures.md).

## Sync preload and MESH request on path ops

Path `load` / `add` / `pack` / `instance(path, …)` walk the decoded tree **before** attach for:

- distinct non-blank `Sprite.texture`, `MeshInstance3D.albedoMap`, `Emitter2D.texture`, and `Emitter3D.texture` keys → `textures().preload`
- distinct non-blank `MeshInstance3D.mesh` keys → `assets().request(key, AssetKind.MESH)`

MESH stays async: ops do not wait for `COMPLETE`. Binders / draw paths skip nodes until the handle reaches `COMPLETE` (no sync hitch on mesh decode). `switchTo` / in-memory `add(Scene)` / `instance(Scene, …)` do not preload or request — warm keys yourself or use a path form.

### Retained 3D mesh draw (05o)

The host retained world pass binds `Transform3D` + `MeshInstance3D` when MESH is `COMPLETE`, refreshes composed pose / flat material overrides, and draws with the bag [`worldCamera` / `worldEnvironment`](d3.md#retained-scene-meshes-05o) (defaults prevent black-by-omission). Child `Transform3D` is parent-relative. A hidden `Transform3D` skips that node and its subtree. A missing parent transform is identity. **Engine-owned Models** release on cascade replace/unload, and scoped release on selective dispose — authors do not construct a sync helper or dispose those Models. Empty author `render()` still shows scene meshes. Scene `Camera3D` / `SceneEnvironment` feed the bag seats (**05q**); ancestor visibility ships with **05r**; author nested `Material` is **05p**.

```java
services.scenes().load("scenes/mesh3d.json");
// update: mutate MeshInstance3D.albedoMap etc.
// render: empty — host draws retained 3D then 2D
```

### Scene particles (05l)

Path ops preload `Emitter2D` / `Emitter3D` texture keys with Sprite / albedoMap. The bag
particle binder create-once / pose / emit after animation and before `particles().tickAll` —
authors do not call `createEmitter*` for placed FX. See [Particles](particles.md#scene-seat-05l).

```java
services.scenes().load("scenes/particles-scene.json");
// render: empty — binder syncs scene emitters; host ticks and draws
```

Textures stay in the engine-owned cache across hops; this slice does **not** evict per scene (see honesty).

## Enter / exit and teardown hooks

Fake and production impls run exit then enter around every successful replace. `addTeardownHook` registers callbacks that run on exit (replace, unload, or selective), after the exit lifecycle step. Hooks should **scope** release to the leaving root/subtree; full wipe belongs on `addCascadeEndHook`.

The bag registers scoped physics / animation / binder release on teardown, and full wipe on cascade end, so selective unload keeps base-owned resources live while cascade still disposes everything. Abandoned `Transform2D` stop receiving writeback. Ticket 14 owns ECS bake through the same list — do not invent bake behaviour here.

```java
services.scenes().addTeardownHook(leaving -> {
  // ticket 14: bake / release scene-owned resources for leaving
});
```

Do not keep stale `Node` / component references across a cascade replace — rebind from `current().find(...)` / `roots()` after a hop. Prefer `SceneInstance.dispose()` over raw `children` edits for grafted instances (handle-owned detach; dispose is idempotent).

## Honesty limits

- **No visual transitions.** Instant swap — no fades or cross-dissolves.
- **No async-gated switch.** Path ops are sync for JSON + texture preload (may hitch). MESH keys are only *requested* — completion is still async via [`assets()`](assets.md); skip draw/bind until `COMPLETE`. Async scene gate is deferred (**03c**).
- **No process-global pack cache.** `pack(path)` is author-held only; packing the same path twice yields two handles (**03d** deferred).
- **No per-scene texture eviction.** Cache grows with distinct keys across hops until the host/bag tears down.
- **No ECS bake in this slice.** Teardown hooks are the empty seam; ticket 14 owns bake.
- **No nested edit-prefab / packed inheritance.** Editor place-prefab and inheritance depth are out (ticket 13).
- **No product-default pause via additive overlay.** Thin overlay is demoed; UiKit modal remains valid; product default is **11h**.
- **Teardown event split / `current()` rename** deferred (**03e**, **03f**).
- **`createScene` is gone.** First scene loads in `create` via `scenes()`; the host never retains a create-time scene identity.

## Tests

`FakeEngineServices.scenes()` returns `FakeScenes`. Assert ordered `commands()` kinds (`LOAD`, `SWITCH`, `UNLOAD`, `EXIT`, `ENTER`, `FAIL_KEEP_PREVIOUS`, `PACK`, `ADD`, `INSTANCE`, `UNLOAD_INSTANCE`, `SET_CURRENT`) without a display. Seed scene JSON with `files().putInternal(...)`, texture keys with `textures().putTexture(...)`, then exercise the five jobs and check `current()` / `roots()`. Call `clear()` between cases when reusing one fake.

Find-by-name is covered by `SceneTest` / `NodeTest` (`Scene.find` / `Node.find`: self then preorder, first exact name, miss / `find(null)` → `null`, hidden still match).

See `samples/additive` (`AdditiveGameTest`) for the full hop matrix (base survival until cascade). See `samples/flow` (`FlowGameTest`) for replace-only menu → gameplay → room_b Fake hops. See `samples/shell` (`ShellGameTest`) for UiKit-driven Play → gameplay EXIT/ENTER.
