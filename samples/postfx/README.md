# Postfx sample

Stock **pipeline tint** proof for ticket 05b, plus a **viewport human-AT** vehicle for ticket
**05d**: `create` enables cool-blue stock tint, starts in **FIT** with logical 1280×720, draws a
bright world panel + magenta corner markers in **logical** space (receives tint / present scale),
and a sharp white HUD bar in `renderOverlay()` at **full display** (stays untinted).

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
(as this sample does). See [Pipeline](../../docs/guide/pipeline.md) and
[Viewport](../../docs/guide/viewport.md).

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
Draw2D world/overlay draws, and the no-GDX import gate.

## Manual validation (desktop + web)

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`.
Prefer the T5 worktree tip when validating 05d:

```bash
cd .worktrees/viewport-resize-scale-t5
./gradlew.bat -p samples/postfx :desktop:run
```

### Desktop — postfx tint (05b)

1. Window opens (title includes `Viewport AT`).
2. Yellow/gold world panel shows **cool-blue stock tint**; magenta corners visible.
3. **Sharp white** HUD bar (top-left) stays **untinted**.

### Desktop — viewport modes (05d human AT)

1. Start at FIT — resize to a tall/wide aspect → **letterbox bars**; magenta corners stay inside content.
2. Press `2` FILL → content fills; edges **cropped** (corners may clip).
3. Press `3` STRETCH → content fills with **nonuniform** stretch.
4. Press `4` EXTEND → framing **grows** (more world); title logical size changes.
5. Press `5` → soft/upscaled world; white HUD stays sharp at full display.
6. Press `T` → tint off; resize — world still letterboxed/presented (not ignored 1:1).
7. Under FIT, click **content centre** → **green** flash; click a **gutter bar** → **red** flash.
8. Sign [`docs/guide/viewport-human-at-checklist.md`](../../docs/guide/viewport-human-at-checklist.md).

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
