# Worldsmiths author guide

How-to pages for engine facades. ADRs under [`../adr/`](../adr/) record decisions; this folder is the author-facing how-to.

## Pages

| Page | Status |
| --- | --- |
| [Quick start](quick-start.md) | Stub (fills as samples migrate) |
| [Services overview](services.md) | P1 bag + getters |
| [Input](input.md) | P1 + actions / remap |
| [Clock](clock.md) | P1 |
| [Graphics](graphics.md) | P1 |
| [Draw2D](draw2d.md) | D9a-S2 |
| [2D camera](camera.md) | Scene Camera2D, world projection, pointer unproject |
| [Files](files.md) | D9a-S3 |
| [D3](d3.md) | D9b + glTF bind / scene Camera3D / nested Transform3D |
| [Audio](audio.md) | One-shot Sound + async Music bind (`createMusicFromLoaded`) |
| [Ui](ui.md) | Jam facade (relay) |
| [Textures](textures.md) | Sync texture cache (textured sprites) |
| [Assets](assets.md) | Async packaged load (TEXTURE + MESH glTF + MUSIC) |
| [Log](log.md) | Portable debug / info / warn / error |
| [Scene flow](scene-flow.md) | Replace-only load / switchTo / unload / current |
| [Pipeline](pipeline.md) | Frame order, stock tint, stage hooks (05b) |
| [Particles](particles.md) | CPU emitters 2D / thin 3D; caps; world vs overlay (05c) |
| [Physics](physics.md) | 2D bodies + transform writeback; Fake hybrid; classic Box2D (**06**); sample `samples/physics`; 3D → **06b** |
| [Animation](animation.md) | Tween / keyed play on Transform2D / Sprite / Transform3D; physics → animation → particles (**08**); sample `samples/animation` |
| [Viewport](viewport.md) | Scale modes, fixed res, present/remap, resize hook (**05d**) |
| [Viewport human AT](viewport-human-at-checklist.md) | Manual checklist: modes + click (desktop; web if easy) |
| [Lifecycle](lifecycle.md) | OS/app pause/resume/dispose-once, asymmetries, Draw2D ownership (**05f** / **05j**) |
| [UiKit](uikit.md) | Retained VBox/HBox, key-bound refresh, UiActions, overlay draw (**11**); sample `samples/shell` |
| [Localization](localization.md) | CSV string tables, `tr`, locale switch, `refreshLocalized` path, sentinel (**09** / **11**) |
| [Save](save.md) | Preferences-shaped KV put/get + flush; pause seat; web/Android honesty (**10**) |
| [Net](net.md) | LAN listen-server host/join, int channels, pump + disconnect honesty (**12**) |

Each facade ships its guide page in the same change-set as the API. Cursor skills / agent knowledge later consume these pages (no second source of truth).
