# UiKit

Session widget toolkit through `EngineServices.uiKit()`. Package: `io.github.worldsmiths.core.ui`. No LibGDX types in the contract.

Retained containers (`VBox` / `HBox` / `Panel` / `Scroll`) and leaves (`Button` / `Label` / `Toggle` / `CheckBox` / `Radio` / `Slider` / `ProgressBar` / `ModalOverlay`) under nestable `UiNode` / `Focusable`, logical top-left layout and hit, focus ring, and paint via existing [`Draw2D`](draw2d.md) / [`Font`](ui.md) facades — not Scene2D and not a new `GdxUiKit`. Production layout measures through a Font bound with `bindMeasure` (see [`Font.measure`](ui.md)). `Draw2D` exposes scissor push/pop for Scroll paint honesty (see [Draw2D](draw2d.md)). Root `dock` and box `align` / `expand` deepen layout without Scene2D.

Product-shell proof: [`samples/shell`](../../samples/shell/) — menu → Settings (Toggle/Slider rows, labeled CheckBox, two-option RadioGroup, ProgressBar in a bottom-docked strip + locale dismiss) → Play → gameplay. Locale demos: [`samples/i18n`](../../samples/i18n/), [`samples/save`](../../samples/save/). See also [Localization](localization.md), [Input](input.md#uiactions), [Scene flow](scene-flow.md), [Pipeline](pipeline.md) (overlay draw).

## Ownership / session

`UiKit` from the bag is a **session factory**: one stable instance per bag lifetime (`assertSame` on repeated `uiKit()`). Authors build a tree per screen or mode, call `layout()`, then `hit` / `draw` each frame as needed.

**Bind before layout (production):** create a HUD `Font` via [`ui()`](ui.md), then `kit.bindMeasure(hudFont)` before the first `layout()`. Unbound production `layout()` throws `EngineException`. `clear()` drops the tree **and** the bound measure — rebind after rebuild. Rebind also invalidates prior layout. Fake kits may ignore `bindMeasure` and keep seed-based measure.

Call `clear()` to drop all roots, reset focus, and record `DISPOSE` on Fake. Idempotent. Authors do **not** dispose individual leaves. Use `clear()` on scene hops (or mode teardown); do **not** clear just to switch locale on key-bound leaves — use [`refreshLocalized`](#key-bound-leaves--locale).

Keep using [`ui()`](ui.md) for author-owned fonts (`createFont` / `font.dispose()`). Pass a loaded `Font` into `draw(draw2d, font)` alongside `services.draw2d()` (draw Font may be the same instance bound for measure).

## Out of scope (this slice)

- Scene2D, Skin, or `GdxUiKit`
- Safe-area values on `Insets` (API present; platforms still pass zero)
- Extra `Draw2D` author APIs beyond existing scissor
- Multi-line wrap (ticket `11f`)
- Text field / editable input
- Dropdown / popup menu
- Theme UI sounds, custom shaders
- Jam `traySlot` / `swatch` factories — **removed** from stock UiKit (do not author menus with tray)
- Prismatrix bottom chrome may still use an inset double-layout hack until migrated onto `kit.dock`

## Theme, Insets, scale

| Type | Role |
| --- | --- |
| `Theme` | Panel / button / focus / toggle / slider / progress / checkbox / scroll-track RGBA plus `body` / `title` `TextStyle` sizes via `setTheme`; `Theme.defaults()` ships colors and typography |
| `TextStyle` | Absolute logical px size; factories `body()` (14) and `title()` (22); leaf `role(TITLE\|BODY)` (default body) |
| `Insets` | `top` / `left` / `bottom` / `right` logical px subtracted from viewport; `Insets.ZERO` until a backend feeds safe area |
| `uiScale` | Multiplier on content width/height inside insets and on glyph `sizePx` (`role.size × uiScale`) once — chrome pads also scale; values `<= 0` clamp to `1` |

## API

### Factory (`UiKit`)

| Method | Meaning |
| --- | --- |
| `setTheme(Theme theme)` | Replace color roles (null ignored) |
| `setViewport(width, height, insets, uiScale)` | Viewport + inset + scale; invalidates layout — pass **graphics / window** size for overlay UI |
| `bindMeasure(Font)` | Bind Font for production layout measure; required before `layout()`; cleared by `clear()`; Fake may no-op |
| `clear()` | Remove all roots and focus; production also unbinds measure; idempotent |
| `button(id, label)` | Literal focusable action leaf |
| `buttonKey(id, key)` | Key-bound button — widget `id` ≠ opaque localization `key` |
| `label(id, text)` | Literal read-only text leaf |
| `labelKey(id, key)` | Key-bound label — widget `id` ≠ opaque localization `key` |
| `toggle(id)` | Focusable unlabeled on/off **switch** — `checked()` / `checked(boolean)` |
| `checkbox(id, label)` / `checkboxKey(id, key)` | Focusable **labeled** CheckBox leaf — separate type from Toggle |
| `radioGroup(id)` / `radio(id, label)` / `radioKey(id, key)` | Exclusive RadioGroup; Radios must be `group.add(radio)` (orphan fails closed) |
| `slider(id)` | Focusable range leaf — `min` / `max` / `step` / `value` (invalid range → `EngineException`) |
| `progress(id)` | Non-focusable determinate ProgressBar — `min` / `max` / `value` (finite; min≤max) |
| `panel(id)` | HUD region; `panel.label(childId, text)` for nested labels |
| `vbox(id)` | Vertical stack — `add(UiNode)`, `align(Align)`, `expand(UiNode)` |
| `hbox(id)` | Horizontal row — `add(UiNode)`, `align(Align)`, `expand(UiNode)` |
| `dock(node, Dock)` | Pin a **root** node to `Dock.TOP` or `Dock.BOTTOM` of the content area in one `layout()` |
| `scroll(id)` | Single-child viewport — `add(UiNode)`, `offset`, `followFocus`, optional `viewportHeight` |
| `modalOverlay(id)` | Modal shell — `dismiss(dismissId, label)` for dismiss / primary control |
| `refreshLocalized(Localization)` | Re-resolve key-bound leaf text in place (no required clear) |
| `focusScope()` | Focus ring — see [FocusScope](#focusscope--uiactions) |
| `layout()` | Assign `UiBounds` in logical space (records `LAYOUT` on Fake); production fails closed if measure unbound |
| `hit(x, y)` | Top-most target; interactive min touch ≥ 48 logical px — records `HIT` on Fake; focuses edged focusables; Scroll clips hit to viewport |
| `draw(draw2d, font)` | `setOrtho2D` + single Y-flip into Draw2D space; Scroll paints under scissor; records draw leaf kinds on Fake |

### Leaves / containers (selected)

| Type | Key surface |
| --- | --- |
| `UiNode` | Nestable tree node — `id()`, `bounds()`; all containers/leaves implement this |
| `Focusable` | Focus-ring leaf — `id()`, `enabled()`; `Button` / `Toggle` / `CheckBox` / `Radio` / `Slider` implement (`ProgressBar` does **not**) |
| `Button` | `id()`, `label()`, `enabled(boolean)` / `enabled()`, `role(TextStyle.Role)`, `bounds()` |
| `Label` | `id()`, `text()`, `role(TextStyle.Role)`, `wrap(boolean)`, `bounds()` |
| `Toggle` | Unlabeled switch — `id()`, `checked()` / `checked(boolean)`, `enabled`, `bounds()` — flips on accept or edged pointer hit |
| `CheckBox` | Labeled checkbox — `id()`, `label()`, `checked()` / `checked(boolean)`, `enabled`, `bounds()` — **not** a Toggle skin |
| `Radio` / `RadioGroup` | Exclusive set — `RadioGroup.add(Radio)`, `selected(id)` / `selectedId()`; ≥1 selected after first select (empty clear refused) |
| `Slider` | `id()`, `value` / `min` / `max` / `step` (finite; min≤max or `EngineException`), `enabled`, `bounds()` — steps via `ui_left` / `ui_right`; drag via `UiPointers.poll` |
| `ProgressBar` | Determinate bar — `value` / `min` / `max` (finite; min≤max); not focusable; Fake records `DRAW_PROGRESS` (not `DRAW_BUTTON`) |
| `Panel` | `id()`, `label(labelId, text)`, `bounds()` |
| `VBox` | `id()`, `add(UiNode)`, `gap(float)`, `align(Align)`, `expand(UiNode)`, `bounds()` — children top→bottom |
| `HBox` | `id()`, `add(UiNode)`, `gap(float)`, `align(Align)`, `expand(UiNode)`, `bounds()` — children left→right |
| `Spacer` | `kit.spacer(id).size(logicalPx)` — empty main-axis child; not focusable |
| `Align` | Cross-axis: `START` / `CENTER` / `END` / `STRETCH` (default `STRETCH`) |
| `Dock` | Root edge: `TOP` / `BOTTOM`; undocked roots keep top-pack |
| `Scroll` | `id()`, `add(UiNode)` (one child), `offset` / `followFocus` / `viewportHeight`, `bounds()` — see [Scroll honesty](#scroll-honesty) |
| `ModalOverlay` | `id()`, `dismiss(dismissId, label)`, `bounds()` |
| `FocusScope` | `add(Focusable)`, `focusNext` / `focusPrev`, `focusUp` / `focusDown`, `focusLeft` / `focusRight`, `activateFocused` → `UiHit`, `focusedId()` — next/prev/spatial skip `enabled == false` |
| `UiActions` | Pure helper — `UiActions.poll(Actions, FocusScope)` maps focus edges (incl. left/right); does **not** activate or handle `ui_cancel` |
| `UiPointers` | Thin helper — `UiPointers.poll(Input, UiKit)` → `UiHit` for Slider drag, Scroll pan, wheel (`getScrollY` over a Scroll), and same-target release activate (pan / drag-off cancel). Gesture state is per session |
| `UiHit` | `id()`, `activated()` — `UiHit.none()` when miss / empty focus |
| `UiBounds` | `x`, `y`, `width`, `height`, `centerX` / `centerY`, `contains` — logical top-left space |

### Layout measure (production)

`DefaultUiKit` lays out from a Font bound with `bindMeasure(font)` — advances and line height come from `Font.measure` at `theme.role.size × uiScale` (single glyph-scale owner; see [Ui / faceSize](ui.md)). Unbound `layout()` throws `EngineException`. Leaves default to body; call `label.role(TextStyle.Role.TITLE)` (or button) for title size. Labels size to metrics + pad only (no 48px floor); Buttons, dismiss controls, Toggle, CheckBox, Radio, and Slider keep the **≥48** min-hit floor. Fake `bindMeasure` installs that same font for strings without a seed. `seedMeasureAdvance` / `seedMeasureLineHeight` override the font (logical px, multiplied by `uiScale` once). Unbound and unseeded advances still fail closed.

### Single-line ellipsis

When a `VBox` (or nested VBox under Scroll) assigns a Label/Button width narrower than the full string advance + pad, the kit marks that leaf and paint truncates with an ellipsis so chrome does not overflow — unless the label opted into wrap. Prefer `…` (U+2026) when the face has that glyph; sample `fonts/hud.fnt` does **not**, so backends fall back to ASCII `"..."`. Leaf bounds never exceed the clamped width (Buttons may still floor at 48 for hit). **HBox rarely ellipsizes** — it sizes children to their natural advance and does not width-clamp leaves today. `label.wrap(true)` grows height by whole lines inside that clamp and does not ellipsize. Default wrap is off.

`vbox.gap(logicalPx)` / `hbox.gap(logicalPx)` set inter-child spacing (default 8 × `uiScale`). `0` packs flush. Negative or non-finite gap fails closed. `kit.spacer(id).size(logicalPx)` is an empty, non-focusable child: height in a VBox, width in an HBox, cross-axis extent 0, and gap still applies around it. Size is required before layout.

```java
Font hud = services.ui().createFont("fonts/hud.fnt");
UiKit kit = services.uiKit();
kit.setTheme(Theme.defaults()); // body 14 / title 22 absolute logical px
kit.bindMeasure(hud);
kit.setViewport(w, h, Insets.ZERO, 1f);
Label title = kit.labelKey("shell-title", "shell.title").role(TextStyle.Role.TITLE);
// build tree…
kit.layout();
kit.draw(services.draw2d(), hud); // draw uses the same role size × uiScale
```

### Containers and nested settings rows

Place multiple actions inside a `VBox` (or `HBox`) — do **not** pile bare root buttons and expect a tray or last-wins band. Nest freely: `VBox` → `HBox(Label, Toggle)` / `HBox(Label, Slider)` / labeled `CheckBox` / `RadioGroup` is the settings-row pattern.

- Two or more **bare root** `button()` leaves without a container **fail closed** at `layout()` (`EngineException` mentioning container).
- Interactive targets (Button / Toggle / CheckBox / Radio / Slider / dismiss) expand to at least **48×48** logical px; Labels and ProgressBar do not enter the focus ring.
- `focusUp` / `focusDown` walk sibling focusables in parent `VBox` or `RadioGroup` child order when applicable (walking through `Scroll`); otherwise FocusScope add-order.
- `focusLeft` / `focusRight` step a focused enabled `Slider` by `step`; otherwise move among `HBox` focusable siblings.

### Toggle vs CheckBox

Use **`Toggle`** for an unlabeled switch next to a separate `Label` in an `HBox` (music / mute row). Use **`CheckBox`** when the control carries its own label text (or `checkboxKey`) as one focusable leaf. CheckBox is a distinct leaf type — not a Toggle skin — and Fake records `CREATE` / `DRAW_CHECKBOX` separately from `TOGGLE`.

### ProgressBar

`progress(id).min(0).max(1).value(0.4f)` is determinate chrome only: layout + paint, no focus, no activate. Invalid / non-finite ranges throw `EngineException`. Fake records `DRAW_PROGRESS` (do not paint progress via `Font.drawString` or fall back to `DRAW_BUTTON`).

### RadioGroup / Radio

Build with `radioGroup` + `radio` / `radioKey`, then `group.add(radio)`. A Radio not under a RadioGroup fails closed (`EngineException`). Selecting one Radio clears siblings; Fake records `VALUE` 0/1 per leaf. After the first selection, clearing to empty is refused (group keeps ≥1 selected).

### Dock, align, expand

```java
HBox chrome = kit.hbox("chrome");
chrome.add(kit.label("load-label", "Load"));
ProgressBar bar = kit.progress("load").min(0f).max(1f).value(0.4f);
chrome.expand(bar);
chrome.add(bar);
kit.dock(chrome, Dock.BOTTOM); // single layout(); no inset double-layout hack
kit.layout();
```

- `kit.dock(root, Dock.BOTTOM|TOP)` pins a **session root** against the content edge in one `layout()`. Nested children cannot be docked.
- Undocked roots keep top-pack.
- Multi-root same-edge dock is **last-wins**: earlier same-edge docks fall back to top-pack.
- `VBox` / `HBox` `expand(child)` stretches leftover main-axis space; `align(Align)` sets cross-axis placement (`STRETCH` default).

### Scroll honesty

`Scroll` is a single-child viewport with a vertical `offset`:

- **Hit** — child hit targets are clipped to the Scroll viewport (`hit ∩ clip`). A point outside the viewport does not activate a scrolled-away child even if that child's layout bounds still cover the point.
- **Focus** — with `followFocus(true)`, moving focus to an off-viewport focusable child adjusts `offset` so the focused leaf enters the viewport (Fake can observe `offset()`).
- **Paint** — draw pushes a Draw2D scissor around the viewport before painting content, then pops; Fake records scissor + `DRAW_SCROLL`.
- **Pan** — `UiPointers.poll` pans when the finger moves past `UiPointers.PAN_THRESHOLD` on a Scroll; a pan past threshold suppresses child activate on release for that gesture. Gesture state is per kit session, not process-wide.
- **Wheel** — while the pointer is over a Scroll, `Input.getScrollY()` changes `offset` by `scrollY * UiPointers.WHEEL_STEP` (48 logical px per unit). Positive scroll reveals lower content. A wheel event outside the viewport does not move that Scroll. Horizontal `getScrollX()` is ignored.

### Key-bound leaves + locale

`buttonKey` / `labelKey` / `checkboxKey` / `radioKey` store opaque localization keys. After `localization().setLocale(...)`:

1. Call `kit.refreshLocalized(loc)` — re-resolves text in place; focus id stays stable; no required `DISPOSE` / `CREATE`.
2. Call `layout()` if bounds may change with string length — longer locales grow leaf bounds or ellipsize under the container clamp.
3. On Fake, seed advances for the newly resolved strings before `layout()` (unseeded text still fails closed).

Literal `button` / `label` / `checkbox` / `radio` are unchanged by `refreshLocalized`. Missing keys resolve to the existing `???key???` sentinel and still lay out. Key-bound text is empty until the first `refreshLocalized`. Widget **id** is what `UiHit` / Fake `ACTIVATE` report — never the localization key.

`clear()` + rebuild remains valid for **scene hops** and full tree swaps, but it is **not** the only (or preferred) locale path for UiKit leaves. Author-owned `Font.drawString` HUD still re-`tr`s manually — see [Localization](localization.md).

### FocusScope + UiActions

Engine-seeded actions: `ui_focus_next` (TAB), `ui_focus_prev` (Shift+TAB), `ui_accept` (Enter / Space), `ui_up` / `ui_down` (**DPAD + keyboard up/down**), `ui_left` / `ui_right` (**DPAD + keyboard left/right**), `ui_cancel` (**Escape and Android `Key.BACK`**). See [Input](input.md). Focus next/previous and spatial moves skip controls with `enabled == false`. `ui_cancel` does not dismiss; the author wires that.

```java
// Menu / Settings mode only — do not poll after hopping to gameplay.
UiActions.poll(services.actions(), kit.focusScope());
if (services.actions().justPressed("ui_accept")) {
  UiHit hit = kit.focusScope().activateFocused();
  handle(hit);
}
// Slider drag / Scroll pan / wheel / same-target release activate
UiHit pointer = UiPointers.poll(services.input(), kit);
handle(pointer);
if (services.actions().justPressed("ui_cancel")) {
  // Author dismiss. The kit does not close the modal for you.
}
```

- `UiActions.poll` never calls `activateFocused`, never handles `ui_cancel`, and never ticks Actions — authors own accept and dismiss.
- Kit `layout` / `draw` do **not** auto-poll Actions or pointers.
- Disabled focused leaf → `UiHit(id, false)` and no Fake `ACTIVATE` / `VALUE`.
- Empty focus → `UiHit.none()`.
- Toggle accept / release-click flips `checked` and records Fake `ACTIVATE` + `VALUE`. Slider left/right / drag records `VALUE` within min/max.

### Pointer activate (same-target release)

Stock menus poll `UiPointers.poll(input, kit)` each frame. The helper latches the spatial id on press (non-activating probe), runs Slider drag / Scroll pan while held, applies Scroll wheel from `getScrollY` when the pointer is over a Scroll, and activates only on `input.justReleased()` when the release is still on that same id and the gesture was not pan-suppressed. Drag-off (release on a different target) and pan past `UiPointers.PAN_THRESHOLD` cancel activate. Hover / held press without release never activates.

`hit(x, y)` remains the spatial primitive: top-most target, focuses focusables, and `activated()` is true for enabled activatable leaves under the point (useful for hover tests and focus accept). Prefer `UiPointers.poll` for pointer clicks so held touch does not multi-fire. Inside a Scroll, hit is clipped to the viewport (see [Scroll honesty](#scroll-honesty)).

Fake two-frame click ritual:

```java
input.tap(x, y);
game.update(dt);          // latch / pan start — no activate
input.beginFrame();
input.release();          // or move off then release to cancel
game.update(dt);          // same-target → activated UiHit
```

### Modal hit-stack

While a `modalOverlay` is in the tree, hit testing prefers the modal shell and its dismiss control over underlying menu buttons. Clicks on the modal panel (non-activatable shell) do not activate Play underneath. Shell Settings uses the modal `dismiss` control as the locale toggle (one activation toggles locale, saves, refreshes, and closes) — see [`samples/shell`](../../samples/shell/).

### Overlay / viewport

Sharp shell UI draws from `WorldsmithsGame.renderOverlay()` with `setViewport(graphicsWidth, graphicsHeight, …)` — **window / display size**, not FIT logical world size. With stock tint on, UiKit in `render()` is tinted; use overlay. See [Pipeline](pipeline.md) and [Viewport](viewport.md).

## Coordinates: hit vs draw

- **Layout and `UiBounds`** — logical **top-left** origin, **Y down** (same as [`Input`](input.md) pointer: pass `input().getX()` / `getY()` directly to `hit`).
- **Draw** — one **Y-flip** inside the kit so `Draw2D` rects and `Font.drawString` land in backend ortho (typically bottom-left). Authors do not flip coordinates themselves.
- **Min hit** — interactive targets expand to at least **48×48** logical px before `contains` (Labels are not expanded).

`hit` auto-runs `layout()` if needed. Disabled buttons still report `id` from `hit` but `activated()` is false.

## Null draw arguments

`draw(draw2d, font)` throws `NullPointerException` when `draw2d` or `font` is null (fail-closed, same policy as other engine facades). Load a font via `ui().createFont(...)` and obtain `Draw2D` from `services.draw2d()` before calling `draw`.

## Usage

```java
private EngineServices services;
private Font hudFont;

public void create(EngineServices services) {
  this.services = services;
  Localization loc = services.localization();
  loc.load("i18n/strings.csv");
  loc.setLocale(services.save().getString("locale", "en"));
  hudFont = services.ui().createFont("fonts/hud.fnt");

  UiKit kit = services.uiKit();
  kit.setTheme(Theme.defaults());
  kit.bindMeasure(hudFont);
  // Prefer graphics size when drawing from renderOverlay.
  kit.setViewport(
      services.graphics().getWidth(),
      services.graphics().getHeight(),
      Insets.ZERO,
      1f);

  VBox menu = kit.vbox("menu");
  Button play = kit.buttonKey("play", "shell.play");
  Button settings = kit.buttonKey("settings", "shell.settings");
  menu.add(play);
  menu.add(settings);
  kit.focusScope().add(play);
  kit.focusScope().add(settings);
  kit.refreshLocalized(loc);
  kit.layout();
}

public void update(float delta) {
  UiKit kit = services.uiKit();
  UiActions.poll(services.actions(), kit.focusScope());
  if (services.actions().justPressed("ui_accept")) {
    handle(kit.focusScope().activateFocused());
  }
  // Same-target release activate (Slider drag / Scroll pan included)
  handle(UiPointers.poll(services.input(), kit));
}

public void renderOverlay() {
  UiKit kit = services.uiKit();
  int w = services.graphics().getWidth();
  int h = services.graphics().getHeight();
  kit.setViewport(w, h, Insets.ZERO, 1f);
  kit.layout();
  kit.draw(services.draw2d(), hudFont);
}

void handle(UiHit hit) {
  if (!hit.activated()) {
    return;
  }
  if ("play".equals(hit.id())) {
    services.uiKit().clear();
    services.scenes().load("scenes/gameplay.json");
  }
}

public void dispose() {
  if (hudFont != null) {
    hudFont.dispose();
    hudFont = null;
  }
}
```

Hold leaves for the session they belong to; call `kit.clear()` when tearing down a screen tree or hopping scenes (Fake records `DISPOSE`). Re-create leaves after `clear()` if the screen returns. For locale-only updates on key-bound leaves, prefer `refreshLocalized` over clear+rebuild.

### Modal (shape)

```java
UiKit kit = services.uiKit();
kit.setViewport(w, h, Insets.ZERO, 1f);
VBox menu = kit.vbox("menu");
Button play = kit.button("play", "Play");
menu.add(play);
kit.focusScope().add(play);
ModalOverlay modal = kit.modalOverlay("settings");
Button dismiss = modal.dismiss("ok", "OK");
kit.focusScope().add(dismiss);
kit.layout();
```

## Tests

`FakeEngineServices.uiKit()` returns a recording `FakeUiKit`. Inspect `commands()` for leaf `Kind` values:

`CREATE`, `LAYOUT`, `HIT`, `FOCUS`, `ACTIVATE`, `VALUE`, `DISPOSE`, and draw markers `DRAW_BUTTON`, `DRAW_LABEL`, `DRAW_PANEL`, `DRAW_MODAL`, `DRAW_TOGGLE`, `DRAW_SLIDER`, `DRAW_PROGRESS`, `DRAW_CHECKBOX`, `DRAW_RADIO`, `DRAW_SCROLL` (each carries `id` and, on `CREATE`, `leafType` including `VBOX` / `HBOX` / `TOGGLE` / `SLIDER` / `PROGRESS` / `CHECKBOX` / `RADIO` / `RADIO_GROUP` / `SCROLL`). ProgressBar / CheckBox / Radio must not rely on a `DRAW_BUTTON` fallback.

**Measure seed (Fake-only):** before `layout()` on Fake, call `seedMeasureAdvance(text, advance)` for every distinct label string the tree measures. Unseeded text throws `EngineException` on layout (fail-closed). Re-seeding the same `text` throws `EngineException`. Optionally call `seedMeasureLineHeight(height)` once when a proof needs a non-default Fake line height (default is 16 logical px); re-seeding line height also throws. Do **not** rely on hidden advance-map keys for line height. After `refreshLocalized`, seed the newly resolved strings if tests lay out both locales — use unequal / non-`length×8` advances when proving locale growth honesty.

**`clear()` vs `clearCommands()`:** `clear()` resets the widget session and appends `DISPOSE` commands. `clearCommands()` wipes the interaction log only — use between test phases without destroying leaves.

**Dual depth on draw:** after `draw(fakeDraw2d, fakeFont)`, assert both `FakeUiKit` draw kinds and sparse paint on `FakeDraw2D` / `FakeUi` (`DRAW_STRING` on the font path). Deeper matrices live in `UiKitTest` / `UiActionsTest`.

```java
FakeEngineServices services = new FakeEngineServices();
FakeUiKit kit = services.uiKit();
services.graphics().setSize(800, 600);
kit.setViewport(800, 600, Insets.ZERO, 1f);
kit.seedMeasureAdvance("Play", 48f);
kit.seedMeasureAdvance("Settings", 64f);
kit.seedMeasureLineHeight(16f); // optional; omit to keep the Fake default
VBox menu = kit.vbox("menu");
Button play = kit.button("play", "Play");
Button settings = kit.button("settings", "Settings");
menu.add(play);
menu.add(settings);
kit.focusScope().add(play);
kit.focusScope().add(settings);
kit.layout();
kit.clearCommands();
// ... hit / focus / UiActions.poll / activateFocused assertions on kit.commands()
```

Composition E2E: `./gradlew -p samples/shell :game:test`.
