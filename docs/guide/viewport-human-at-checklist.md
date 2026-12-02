# Human acceptance checklist — Viewport resize + scale modes (05d / 05g / 05h)

**Platforms:** Desktop required; web if easy.  
**Tickets:** `05d-viewport-resize-scale`, retained under FIT (`05g`), world-pass ortho (`05h`)  
**Guide:** [`viewport.md`](viewport.md)

**Prepared sample:** [`samples/postfx`](../../samples/postfx/README.md) — starts in FIT @
1280×720, keys `1`–`5` / `T`, click pick flash; WORLD + OVERLAY 2D particle emitters at known
logical/display positions (05h). Vehicle:

```bash
./gradlew.bat -p samples/postfx :desktop:run
```

Stock tint may be on or off (`T`) — non-1:1 present must still work with tint off.

## Setup

- [ ] Run postfx desktop (`:desktop:run` from `samples/postfx` on the 05d tip).
- [ ] Window title shows `Viewport AT`; window can be freely resized.

## Visible scale modes

For each mode below: configure the mode, resize the window to a **non-matching aspect**, and confirm the documented framing.

| Mode | Configure | Expected visible result | Pass |
| --- | --- | --- | --- |
| Raw 1:1 (default) | No `setScaleMode` / no fixed res | World fills the window; no letterbox bars | [ ] |
| FIT | `setScaleMode(FIT)` + logical or design size with different aspect | Letterbox (or pillarbox) bars; content aspect preserved | [ ] |
| FILL | `setScaleMode(FILL)` + non-matching aspect | Content fills window; edges cropped (no empty bars) | [ ] |
| STRETCH | `setScaleMode(STRETCH)` + non-matching aspect | Content fills window; nonuniform stretch (aspect not preserved) | [ ] |
| EXTEND | `setScaleMode(EXTEND)` + non-matching aspect | Framing grows (more world visible) rather than crop/letterbox | [ ] |
| Fixed-res upscale | `setRenderResolution(960, 540)` (optional + FIT) | Soft/upscaled world into present rect; UI/overlay stays sharp at full display | [ ] |

## Overlay / UI

- [ ] With fixed-res or FIT active, overlay / UiKit drawn in `renderOverlay` remains at **full display** resolution (not locked to the world RT size).

## Click / pick on letterboxed content (FIT)

- [ ] With FIT letterboxing visible, click near the **centre of the content** — hit / pick matches the content under the cursor.
- [ ] Click in a **letterbox gutter** (bar outside the present rect) — miss / no world hit (`windowToContent` → false; GDX `getPickRay` → `EngineException`).

## Retained under FIT (05g)

- [ ] With FIT letterboxing visible, the cyan retained marker appears **inside the letterboxed world** alongside Draw2D content — not in the gutters.

## World-pass particles under scale (05h)

Desktop eye checks for pass-aware particle ortho. Keys `1` (FIT) and `5` (FIT + fixed-res).
Resize so letterbox / upscale is obvious. Sign when exercised (not a CI gate).

| # | Scenario | Configure | Expected | Pass |
| --- | --- | --- | --- | --- |
| M1 | WORLD sparks under FIT | Key `1`, letterbox visible | WORLD emitter sits **inside** the letterboxed world with Draw2D + cyan retained — **not** in gutters | [ ] |
| M2 | OVERLAY sparks under FIT | Key `1`, letterbox visible | OVERLAY emitter stays **sharp at full display** (may draw into gutters); not locked to letterbox / world RT | [ ] |
| M3 | FIT + fixed-res | Key `5`, resize | WORLD sparks still content-aligned with Draw2D/retained; OVERLAY still sharp at full display; world may look soft/upscaled | [ ] |
| M4 | Raw 1:1 smoke (optional) | No scale mode / leave raw | WORLD and OVERLAY sparks look as today; world fills window; no letterbox | [ ] |

## Tint off

- [ ] Disable stock tint, keep FIT or fixed-res, resize, and confirm world is still captured and presented into the present rect (no fullscreen 1:1 fallback that ignores policy).

## Web (optional)

- [ ] If easy: repeat FIT + fixed-res smoke in the web backend; note any HDPI / canvas quirks.

## Sign-off

| Role | Name | Date | Notes |
| --- | --- | --- | --- |
| Author | | | |
| Reviewer | | | |
