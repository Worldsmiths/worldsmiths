# Services overview

Games receive a non-null `EngineServices` bag from the backend via `WorldsmithsGame.create(EngineServices)`. The first scene is established inside `create` via `services.scenes()` (`load` or `switchTo`) — there is no `createScene`. See [Scene flow](scene-flow.md).

Launchers stay `new Game()` — thin `*Backend.start` / `attach` shells construct one shared `GdxEngineHost` (`io.github.worldsmiths.core.gdx`) with a bag factory (JVM `GdxJvmEngineServices::create` on desktop/Android/iOS; cooperative-only on web). Headless tests pass `FakeEngineServices`.

Package: `io.github.worldsmiths.core`.

## Getters (shipped)

| Getter | Type | Role |
| --- | --- | --- |
| `input()` | [`Input`](input.md) | Poll keys (`Key` enum) + primary pointer |
| `actions()` | [`Actions`](input.md#actions-api) | Named digital binds / poll / remap (key, pad, pointer button) |
| `clock()` | [`Clock`](clock.md) | Frame `delta()` + `total()` |
| `graphics()` | [`Graphics`](graphics.md) | Size + best-effort `setTitle` |
| `draw2d()` | [`Draw2D`](draw2d.md) | Immediate-mode lines/rects; author `setOrtho2D` (no engine auto-ortho). `applyCamera2D()` applies the resolved 2D camera |
| `files()` | [`Files`](files.md) | Sync packaged internal text/bytes |
| `d3()` | [`D3`](d3.md) | Camera, lights, primitives + file mesh bind, batch, instance materials |
| `audio()` | [`Audio`](audio.md) | One-shot `Sound`; streaming `Music` after MUSIC `COMPLETE` (`createMusicFromLoaded`) |
| `ui()` | [`Ui`](ui.md) | Bitmap font load / draw / dispose |
| `textures()` | [`Textures`](textures.md) | Sync preload / resolve; engine-owned cache |
| `assets()` | [`Assets`](assets.md) | Async request → handle; TEXTURE merges into textures cache; MESH and MUSIC stay in private registries for D3 / Audio bind |
| `log()` | [`Log`](log.md) | Portable debug / info / warn / error |
| `uiKit()` | [`UiKit`](uikit.md) | Session widgets — VBox/HBox, key-bound refresh, focus + `UiActions`, overlay draw |
| `scenes()` | [`Scenes`](scene-flow.md) | Multi-root scene flow (`load` / `add` / `pack` / `instance` / `unload` / `roots` / `current`) |
| `pipeline()` | [`Pipeline`](pipeline.md) | Ordered frame driver (world → post → overlay); stock tint + stage hooks |
| `particles()` | [`Particles`](particles.md) | CPU particle emitters (2D / thin 3D billboard); engine ticks after physics then animation in the same frame; WORLD 2D ortho = logical / OVERLAY = display under scale modes (**05h**); GPU sim → **12b** |
| `physics()` | [`Physics`](physics.md) | 2D bodies bound to live `Transform2D` (`STATIC` / `DYNAMIC`); engine steps after `update` before animation then particles; scene replace/unload clears the world; author units = cell space with default **1 cell = 1 m**; Fake hybrid + GDX classic Box2D 1.14.2 (**06**); proof [`samples/physics`](../../samples/physics/); 3D → **06b** (open) |
| `viewport()` | [`Viewport`](viewport.md) | Scale modes, fixed logical/render res, present rect, window↔content remap (**05d**); retained ortho uses logical under scale modes (**05g**); world-pass particles (**05h**) |
| `localization()` | [`Localization`](localization.md) | Multi-locale CSV tables, `setLocale`, `tr` (missing key → `???key???` sentinel); key-bound UiKit → `refreshLocalized` after switch — **09** / **11**; proof [`samples/i18n`](../../samples/i18n/), shell [`samples/shell`](../../samples/shell/) |
| `animation()` | [`Animation`](animation.md) | Tween / keyed play over live `Transform2D` / `Sprite` / `Transform3D`; engine ticks after physics before particles; Dynamic bodies are not targets (kinematic → **06d**); proof [`samples/animation`](../../samples/animation/) — **08** |
| `save()` | [`Save`](save.md) | Preferences-shaped KV put/get + `flush`; missing keys → defaults; flush fail → `EngineException`; pause flush seat — **10** |
| `net()` | [`Net`](net.md) | Listen-server host/join + host-authoritative int channels; pump before `update` — **12**; sample [`samples/net`](../../samples/net/) |
| `isPaused()` | `boolean` | Host freeze active — OS/app pause (**05f**); see [Lifecycle](lifecycle.md) |
| `worldCamera()` | [`Camera`](d3.md) | Bag world perspective camera for retained 3D + particles active camera (**05o**); defaults on construct; a current scene `Camera3D` feeds this seat (**05q**) |
| `worldCamera2D()` | [`Camera2DView`](camera.md) | Resolved scene 2D camera snapshot (composed pose in cells, zoom, active). No current camera → identity / inactive. Read of the live scene, not a setter |
| `worldEnvironment()` | [`Environment`](d3.md) | Bag world lights/env for retained 3D (**05o**); defaults on construct; a visible scene `SceneEnvironment` replaces this instance each resolve (**05q**) |
| `extensions()` | `EngineServices.Extensions` | Empty stub; unused in D9 |

## Setters (shipped)

| Setter | Role |
| --- | --- |
| `setWorldCamera(Camera)` | Replace bag world camera; same instance is forwarded to `particles().setActiveCamera` (**05o**) |
| `setWorldEnvironment(Environment)` | Replace bag world environment for retained 3D (**05o**) |

Frame contract: before each frame the host calls `GdxEngineServices.pumpAssets` (assets + **net** inbound on JVM bags), then `pipeline().runFrame(game, delta, …)` — **update → physics → animation → particles → world (`render` + retained scene) → optional stock post → overlay (`renderOverlay`)**. Under scale modes, retained scene draw and WORLD-tagged 2D particles ortho to `viewport()` logical sizes; OVERLAY-tagged particles ortho to display/window. Author Draw2D stays author-owned (`setOrtho2D`: world → logical; overlay → graphics) so FIT world Draw2D shares that content space by habit — the bag does not inject Draw2D ortho. Raw 1:1 stays window-sized. **Footgun:** with stock tint on, UI in `render()` is tinted — sharp HUD / UiKit **must** use `renderOverlay()`. See [Pipeline](pipeline.md), [Viewport](viewport.md), [Physics](physics.md), [Animation](animation.md), [Particles](particles.md), [Draw2D](draw2d.md), and [`samples/postfx`](../../samples/postfx/). While paused, the host skips that path entirely (physics frozen with the frame) — see [Lifecycle](lifecycle.md).


## Honesty limits

- `graphics().setTitle(...)` is best-effort; Android may ignore it.
- Files on web = internal packaged only (see [Files](files.md)).
- Async assets: hybrid backends (AssetManager on desktop/Android/iOS; cooperative on web) — see [Assets](assets.md).
- Music binds after MUSIC `COMPLETE`. Web decodes the full file; keep Android playback to about one or two streams. Engine mute is backlog **07b**; positional audio is backlog **07c** — see [Audio](audio.md).
- Scene flow supports replace (cascade) plus additive / pack / instance; no fades, async-gated switch, process-global pack cache, or per-scene texture eviction — see [Scene flow](scene-flow.md).

## Tests

```java
FakeEngineServices services = new FakeEngineServices();
services.input().setKeyDown(Key.LEFT, true);
services.clock().setDelta(1f / 60f);
services.graphics().setSize(800, 480);
services.files().putInternal("levels/one.txt", "hello");
game.create(services);
game.render(); // asserts against services.draw2d() recordings
```
