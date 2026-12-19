# Input

Poll keyboard and the primary pointer through `EngineServices.input()`, and named digital actions through `EngineServices.actions()`. Package: `io.github.worldsmiths.core`. No LibGDX types in the contract.

## Raw input API

| Method | Meaning |
| --- | --- |
| `isKeyDown(Key key)` | Key currently held |
| `isKeyJustPressed(Key key)` | Key went down this frame (edge; clears next `beginFrame`, like `justTouched`) |
| `isTouched()` | Primary pointer currently down |
| `justTouched()` | Primary pointer went down this frame |
| `justReleased()` | Primary pointer (left / finger) went up this frame |
| `getX()` / `getY()` | Primary pointer in screen pixels (origin top-left) |
| `getScrollX()` / `getScrollY()` | Wheel / scroll delta for this frame (backend units; `0` when soft-absent or no events) |
| `getDeltaX()` / `getDeltaY()` | Primary pointer motion since the previous frame (screen pixels) |
| `chars()` | Committed characters typed this frame (stable whole frame; empty next `beginFrame`) |
| `requestTextFocus()` / `releaseTextFocus()` | Host text focus: Android OSK show/hide; desktop/web no-op for OSK; missing sink fails closed |

Keys are the engine `Key` enum (`LEFT`/`RIGHT`/`UP`/`DOWN`, letters, digits, `SPACE`, `ENTER`, `BACKSPACE`, `DELETE`, `HOME`, `END`, `PAGE_UP`, `PAGE_DOWN`, modifiers, …). Backends map these to platform codes; games never import GDX input constants. Android hardware Home maps `MOVE_HOME` 122. Desktop and web Home still follow the host Home key.

One-frame edges and per-frame scroll / delta / chars stay readable for the whole author frame and clear on the next bag/`FakeInput` `beginFrame` (not clear-on-read). Soft-absent or empty scroll polls return `0` with no throw. ISO control characters from `keyTyped` (notably char 8 / backspace) are filtered from `chars()` so they do not dual-delete with `Key.BACKSPACE`.

Raw `input()` stays available forever for pointer coords and author-owned gestures (Snake swipe helpers still use `getX`/`getY` / touch). Stock menus prefer [`UiPointers.poll`](uikit.md) for same-target release activate rather than raw `justTouched` → `hit`.

### Platform wheel matrix

| Platform | Scroll X | Scroll Y | Notes |
| --- | --- | --- | --- |
| Desktop (LWJGL3) | float (sign-flipped GLFW) | float | Requires bag sink; units are backend floats |
| Web (TeaVM) | often `0` | ±1 notches | Vertical notches; page `deltaMode` may yield `0` |
| Android | ±1 if pointer scroll | ±1 if pointer scroll | Touch-only / no pointer → soft-absent `0` |
| Fake | seeded | seeded | Cleared on `beginFrame` |

Actions stays digital-only: no wheel bind and no `Actions.justReleased`.

### Platform text matrix

| Platform | Committed chars (`chars()`) | Soft keyboard (OSK) | Composition preview | Notes |
| --- | --- | --- | --- | --- |
| Desktop (LWJGL3 / GLFW) | Yes — via LibGDX `keyTyped` | OSK N/A | N/A (out of scope) | Hardware keyboard; BMP `char` stream only |
| Web (TeaVM) | When the canvas has keyboard focus | OSK N/A | N/A (out of scope) | Click/focus the canvas before typing; no soft-keyboard bridge (gdx-teavm stubs OSK) |
| Android | Yes — via `keyTyped` when OSK/hardware delivers | Show on `requestTextFocus`; hide on `releaseTextFocus` | N/A (out of scope) | Generated launcher does not force `SOFT_INPUT_STATE_ALWAYS_HIDDEN` |
| Fake | Seeded via `type` / `typeChar` | Recorded focus request only | N/A | Cleared on `beginFrame` |

Ceiling: the seat is a Java `char` / BMP stream. Do **not** claim emoji, supplementary-plane input, clipboard, IME preview, or CJK as Done — surrogate pairs and composition previews are out of scope. Mobile-web canvas typing has no soft keyboard. Backspace deletes on the first `isKeyJustPressed(Key.BACKSPACE)` (not filtered control char 8 in `chars()`). Holding Backspace or Delete repeats in the kit after 400 ms, then every 50 ms, using `isKeyDown`. On web, TeaVM delivers Backspace and Delete as processor `keyDown` without setting LibGDX `isKeyJustPressed` or pressed keys; the bag still reports those just-pressed edges and held bits from the text sink so HTML TextFields can delete and hold-repeat. Web and desktop list **OSK N/A** (documented), not soft-absent chars — characters still flow when the host keyboard delivers them. Android OSK often cannot produce Home, End, or Delete.

Wire typed text into a focused UiKit [`TextField`](uikit.md#textfield) with [`UiText.poll`](uikit.md#uitext) — call it **once per frame** (a second poll in the same frame would double-apply). Optional [`UiKit.update`](uikit.md#optional-update) also drains those chars. Calling `kit.update` and `UiText.poll` in the same frame throws `EngineException`; characters apply once. Gallery proof: [`samples/uikit-text`](../../samples/uikit-text/).

## Actions API

| Method | Meaning |
| --- | --- |
| `bind(action, Control…)` | Replace-all bindings for the name |
| `isDown(action)` | Any bound control currently held (soft-false if unknown) |
| `justPressed(action)` | Transitioned up→down on the most recent `tick()` |
| `tick()` | Advance one frame of justPressed edges (harness / bag only — see below) |
| `load(Files, path)` | Replace-listed-only bindings from a packaged table |

Controls are built with `Controls.key(Key)`, `Controls.gamepadButton(PadButton)`, and `Controls.pointerButton(PointerButton)`. Multi-bind is OR; a later `bind` for the same name drops the previous list (remap).

Engine-seeded UI names:

| Action | Default binds |
| --- | --- |
| `ui_focus_next` | TAB |
| `ui_focus_prev` | Shift+TAB |
| `ui_accept` | Enter / Space / `PadButton.A` |
| `ui_up` | DPAD_UP **and** keyboard `UP` (no stick) |
| `ui_down` | DPAD_DOWN **and** keyboard `DOWN` (no stick) |
| `ui_left` | DPAD_LEFT **and** keyboard `LEFT` |
| `ui_right` | DPAD_RIGHT **and** keyboard `RIGHT` |
| `ui_cancel` | keyboard `ESCAPE` **and** `BACK` (Android back; desktop/web do not report `BACK`) **and** `PadButton.B` |

Wire focus edges into UiKit with [`UiActions.poll`](#uiactions) or optional [`UiKit.update`](uikit.md#optional-update) — see [UiKit](uikit.md). Keyboard arrows seed `ui_up` / `ui_down` as well as the pad DPAD, so a vertical menu moves without a gamepad. `ui_left` / `ui_right` stay on the horizontal arrows so a focused [`Slider`](uikit.md) can step. Pad A raises `ui_accept`; pad B raises `ui_cancel`, the same edges as Enter/Space and Escape/Android Back. `kit.update` consumes `ui_cancel` and dismisses an open modal when `dismissOnCancel` is true (default). Helper loops may still poll `justPressed("ui_cancel")`. Modal dismiss copy is [`ModalOverlay.dismissKey`](uikit.md); that key updates the label via `refreshLocalized`. A label that flips a toggle is [`Toggle.labelledBy`](uikit.md) on pointer release, not an action binding. Wheel over a Scroll is [`UiPointers`](uikit.md) reading `getScrollY` (48 logical px per unit), not an Actions bind.

```java
public void create(EngineServices services) {
  Actions a = services.actions();
  a.bind("move_up", Controls.key(Key.UP), Controls.key(Key.W),
      Controls.gamepadButton(PadButton.DPAD_UP));
  a.bind("restart", Controls.key(Key.R), Controls.key(Key.SPACE),
      Controls.gamepadButton(PadButton.START));
}

public void update(float delta) {
  Actions a = services.actions();
  // restart is edge-triggered: justPressed, not isDown (held R while dying does not auto-restart)
  if (a.justPressed("restart") && dead) { restart(); }
  else if (a.isDown("move_left")) { turn(LEFT); }
  // gestures still use raw pointer:
  Input in = services.input();
  int x = in.getX();
  int y = in.getY();
}
```

Remap is replace-bind again: `a.bind("move_up", Controls.key(Key.I))` — old UP/W/pad silent; I fires.

### UiActions

`io.github.worldsmiths.core.ui.UiActions` is a **pure helper** (no bag ownership). Call it from menu / modal update only:

```java
import io.github.worldsmiths.core.ui.UiActions;

public void update(float delta) {
  // Skip once gameplay is current — shell stops polling after Play.
  UiActions.poll(services.actions(), services.uiKit().focusScope());
  if (services.actions().justPressed("ui_accept")) {
    UiHit hit = services.uiKit().focusScope().activateFocused();
    // handle hit.id() when hit.activated()
  }
}
```

When the overlay includes a [`TextField`](uikit.md#textfield), also call [`UiText.poll`](uikit.md#uitext) **once per frame** and do **not** bare-`activateFocused` on `ui_accept` while that field is focused — Space would dual-fire as accept. `UiText` inserts Space, commits on Enter, and drains `chars()`. Optional `kit.update` drains the same chars; do not call both in one frame. See the author loop on [UiKit](uikit.md#uitext).

- Maps `ui_focus_next` / `ui_focus_prev` / `ui_up` / `ui_down` / `ui_left` / `ui_right` `justPressed` → `FocusScope` moves (`focusLeft` / `focusRight` step a focused Slider or move a TextField caret, else move among HBox focusable siblings). Next, previous, and spatial moves skip `enabled == false`.
- Does **not** call `activateFocused`, does **not** consume `ui_cancel`, and does **not** `tick()` Actions.
- When Shift+TAB edges both `ui_focus_prev` and `ui_focus_next` in the same tick, poll prefers **prev**.
- Kit `layout` / `draw` never auto-poll — forgetting `UiActions.poll` leaves focus unchanged when edges fire.

Full menu → gameplay composition: [`samples/shell`](../../samples/shell/).

### `tick()` ownership

- **GDX bags** sync devices and call `actions().tick()` once per frame inside `GdxEngineServices.pumpAssets` (before `game.update`).
- **Fake tests** must call `actions().tick()` themselves after setting device state and before asserting `justPressed`.
- **Games must not call `tick()`** — a second tick in `update` clears the bag's `justPressed` edges for that frame.

### Packaged `load`

`actions().load(files, path)` reads a UTF-8 packaged internal file. Line format: `action kind TOKEN` where `kind` is `key`, `pad`, or `pointer`, and `TOKEN` is a `Key` / `PadButton` / `PointerButton` enum name. Blank lines and `#` comments are ignored. Multiple lines for the same action OR together; **only listed actions are replaced** — names omitted from the file stay as-is. Missing path (or null/blank args / malformed lines) throws `EngineException` before mutating the map.

```text
# example bindings.txt
move_up key W
move_up pad DPAD_UP
restart key R
```

## Controllers / platforms

| Platform | Gamepad |
| --- | --- |
| Desktop | Controllers wired — digital buttons via `PadButton` |
| Web (TeaVM) | Controllers wired; pads may appear only after the **first press** (browser discovery) |
| Android | Controllers wired |
| iOS | Soft-absent — `EmptyGamepadSource` (bind OK; every pad poll false). No hardware pad AC in ticket 04 |

Missing or soft-absent pads never throw on bind; polls stay false until a pad is present (Fake) or Controllers reports one (GDX).

## Tests (Fake device path)

`FakeEngineServices` shares one `DeviceState` between `input()` and `actions()`:

- `input().setKeyDown(Key, boolean)` and `actions().setKeyDown(Key, boolean)` both drive key Controls
- `actions().setPadButtonDown(PadButton, boolean)` / `setPointerButtonDown(PointerButton, boolean)` for other device classes
- Dual-device and remap proofs must actuate bound Controls this way — not only `actions().setActionActive` (that shortcut is for logic-only tests)

### Fake `beginFrame` / helpers (beside Actions `tick`)

GDX bags call `GdxInput.beginFrame` once per frame inside `pumpAssets` (before `game.update`), the same ownership pattern as `actions().tick()`. On Fake:

- Call `input().beginFrame()` between author frames to clear `justTouched` / `justReleased` / scroll / delta / chars (held touch and pointer position stay).
- Prefer helpers: `tap(x, y)`, `release()`, `scroll(amountX, amountY)`, `moveBy(dx, dy)`, `type(text)`, `typeChar(c)`. `tap` / `release` dual-seed Actions `PRIMARY` by default; pass `false` as the escape hatch when an Actions-only path must not dual-seed.
- Sticky setters (`setJustTouched`, `setScroll`, …) remain for escape-hatch harnesses.
- **Games must not call `beginFrame()`** — the bag owns it on device; Fake tests own it between frames.

```java
FakeEngineServices services = new FakeEngineServices();
game.create(services);
FakeInput input = services.input();

input.tap(playX, playY);
game.update(dt);                 // press frame — latch / no release activate
input.beginFrame();              // clear one-frame bits (like Actions tick ownership)
input.release();
game.update(dt);                 // justReleased true this frame

input.beginFrame();
input.scroll(0f, -1f);           // wheel for one Fake frame
float wheel = input.getScrollY();
input.beginFrame();              // scroll reads 0 again
```

Actions edges still need an explicit `tick()` on Fake (do not also tick from game code):

```java
services.input().setKeyDown(Key.UP, true);           // key alone through bindings
services.actions().setPadButtonDown(PadButton.DPAD_UP, true); // pad alone
services.actions().bind("move_up", Controls.key(Key.I));      // remap
services.actions().tick(); // required for justPressed on Fake
```
