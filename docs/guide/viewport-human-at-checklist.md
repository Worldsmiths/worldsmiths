# Human acceptance checklist — Viewport resize + scale modes (05d)

**Platforms:** Desktop required; web if easy.  
**Ticket:** `05d-viewport-resize-scale`  
**Guide:** [`viewport.md`](viewport.md)

**Prepared sample:** [`samples/postfx`](../../samples/postfx/README.md) — starts in FIT @
1280×720, keys `1`–`5` / `T`, click pick flash. From the T5 worktree:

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

## Tint off

- [ ] Disable stock tint, keep FIT or fixed-res, resize, and confirm world is still captured and presented into the present rect (no fullscreen 1:1 fallback that ignores policy).

## Web (optional)

- [ ] If easy: repeat FIT + fixed-res smoke in the web backend; note any HDPI / canvas quirks.

## Sign-off

| Role | Name | Date | Notes |
| --- | --- | --- | --- |
| Author | | | |
| Reviewer | | | |
