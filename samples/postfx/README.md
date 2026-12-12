> **Sample status:** **Proof** · Not required for PR CI merge; run locally. See [samples/README.md](../README.md).

# Postfx sample

Stock **pipeline tint** proof for ticket 05b, a **viewport human-AT** vehicle for ticket **05d**,
a **cyan retained marker under FIT** for ticket **05g**, and **WORLD + OVERLAY 2D particle
emitters** at known logical/display positions for ticket **05h**: `create` enables cool-blue stock
tint, starts in **FIT** with logical 1280×720, draws a bright world panel + magenta corner markers
in **logical** space (receives tint / present scale), places one **cyan retained sprite** at known
logical cells (scene cells → pixels via `SceneWalk.CELL_SIZE`), emits WORLD sparks in logical space
and OVERLAY sparks in display space, and a sharp white HUD bar in `renderOverlay()` at **full
display** (stays untinted).

**Keys (desktop):**

| Key | Policy |
| --- | --- |
| `1` | FIT + logical 1280×720 (letterbox) |
| `2` | FILL (crop) |
| `3` | STRETCH (nonuniform) |
| `4` | EXTEND (grow logical) |
| `5` | FIT + fixed render 960×540 (upscale) |
| `T` | Toggle stock tint ↔ identity (`a=0`) for tint-off present check |
| Click | Green flash = content hit; red = letterbox gutter miss (`windowToContent`) |

Window title shows mode, tint, logical/render sizes.

**Migration note:** if an existing game enables stock tint and keeps HUD / UiKit in
`render()`, that UI will be graded with the world. Move sharp UI to `renderOverlay()`
(as this sample does). Under scale modes (**05g**), retained sprites ortho to logical/content
sizes — place them in logical coordinates, not full-window pixels. Under **05h**, WORLD 2D
particles also ortho to logical; OVERLAY particles stay display-sized — place emitters accordingly.
See [Pipeline](../../docs/guide/pipeline.md), [Viewport](../../docs/guide/viewport.md), and
[Particles](../../docs/guide/particles.md).

Desktop, browser (TeaVM / gdx-teavm), Android, and iOS share the same `:game` sources. Game
sources must not import `com.badlogic.gdx` — enforced by `PostfxGameNoGdxImportTest`.

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Browser run: a modern Chromium-based browser (Chrome recommended).

This sample is a nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003).

## Headless tests

```bash
./gradlew -p samples/postfx :game:test
```

Covers FakePipeline world → post → overlay order after tint configure, FIT viewport on create,
retained cyan marker node/sprite at logical cells, WORLD + OVERLAY particle emitters, Draw2D
world/overlay lastOrtho under FIT, and the no-GDX import gate.

## Manual validation (desktop + web)

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.
Run against the current sample tip that includes the retained FIT marker (05g), for example this
task branch or the integration tip that has merged it — not an old 05d-only worktree:

```bash
./gradlew.bat -p samples/postfx :desktop:run
```

### Desktop — postfx tint (05b)

1. Window opens (title includes `Viewport AT`).
2. Yellow/gold world panel shows **cool-blue stock tint**; magenta corners visible.
3. **Sharp white** HUD bar (top-left) stays **untinted**.

### Desktop — viewport modes (05d) + retained under FIT (05g) + world-pass (05h)

1. Start at FIT — resize to a tall/wide aspect → **letterbox bars**; magenta corners stay inside content.
2. Under FIT letterboxing, the **cyan retained marker** appears **inside the letterboxed world**
   with Draw2D content — not in the gutters.
3. Under FIT, **WORLD sparks** sit inside the letterboxed world with Draw2D + cyan retained (M1);
   **OVERLAY sparks** stay sharp at full display and may enter gutters (M2).
4. Press `2` FILL → content fills; edges **cropped** (corners may clip).
5. Press `3` STRETCH → content fills with **nonuniform** stretch.
6. Press `4` EXTEND → framing **grows** (more world); title logical size changes.
7. Press `5` → soft/upscaled world; white HUD + OVERLAY sparks stay sharp; WORLD sparks stay
   content-aligned (M3).
8. Press `T` → tint off; resize — world still letterboxed/presented (not ignored 1:1).
9. Under FIT, click **content centre** → **green** flash; click a **gutter bar** → **red** flash.
10. Sign [`docs/guide/viewport-human-at-checklist.md`](../../docs/guide/viewport-human-at-checklist.md)
    (includes Retained under FIT (05g) and world-pass M1–M3 / optional M4).

Compile-only: `./gradlew.bat -p samples/postfx :desktop:compileJava`

### Web (if easy)

```bash
./gradlew.bat -p samples/postfx :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew.bat -p samples/postfx :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints. Repeat FIT + fixed-res smoke if easy.

**CI compile/test ≠ play confirmation.**

## Build / compile (no window)

```bash
./gradlew.bat -p samples/postfx :desktop:compileJava :game:test
```
