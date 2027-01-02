# UiKit

Session widget toolkit through `EngineServices.uiKit()`. Package: `io.github.worldsmiths.core.ui`. No LibGDX types in the contract.

Retained containers (`VBox` / `HBox` / `Grid` / `Panel` / `Scroll` / `Tabs`) and leaves (`Button` / `Label` / `Image` / `ColorRect` / `Toggle` / `CheckBox` / `Radio` / `Slider` / `ProgressBar` / `TextField` / `ModalOverlay` / `Dropdown` / `List`) under nestable `UiNode` / `Focusable`, logical top-left layout and hit, focus ring, and paint via existing [`Draw2D`](draw2d.md) / [`Font`](ui.md) facades — not Scene2D and not a new `GdxUiKit`. Production layout measures through a Font bound with `bindMeasure` (see [`Font.measure`](ui.md)). `Draw2D` exposes scissor push/pop, full and region `texturedRect`, and `nineSlice` (see [Draw2D](draw2d.md)). Root `dock` and box / Grid / Panel `align` / `expand` / `gap` / `pad` deepen layout without Scene2D.

Product-shell proof: [`samples/shell`](../../samples/shell/) — menu → Settings inside `settings-modal` (music/volume in a `Grid`, Toggle and Slider `labelledBy`, labeled CheckBox, difficulty Dropdown with ids `easy` / `hard`, locale control, Image + ColorRect + ProgressBar in a bottom-docked strip, padded HUD `Panel` with Theme nine-slice skin, Play as one icon Button) → menu, and Play → gameplay. Escape, Android Back, and pad B close an open dropdown first, then Settings. Overlay passes `graphics.safeInsets()` and `graphics.density()` as `uiScale`. TextField / `UiText.poll` gallery: [`samples/uikit-text`](../../samples/uikit-text/) (same insets + density). Locale demos: [`samples/i18n`](../../samples/i18n/), [`samples/save`](../../samples/save/); also [`samples/relay`](../../samples/relay/). [`samples/net`](../../samples/net/) passes `safeInsets()` and keeps documented `uiScale ≈ width/360`. See also [Localization](localization.md), [Input](input.md#uiactions), [Scene flow](scene-flow.md), [Pipeline](pipeline.md) (overlay draw).

## Ownership / session

`UiKit` from the bag is a **session factory**: one stable instance per bag lifetime (`assertSame` on repeated `uiKit()`). Authors build a tree per screen or mode, call `layout()`, then `hit` / `draw` each frame as needed.

**Bind before layout (production):** create a HUD `Font` via [`ui()`](ui.md), then `kit.bindMeasure(hudFont)` before the first `layout()`. Unbound production `layout()` throws `EngineException`. `clear()` drops the tree **and** the bound measure — rebind after rebuild. Rebind also invalidates prior layout. Fake kits may ignore `bindMeasure` and keep seed-based measure. The production bag auto-binds `Input` and `Clock` onto `uiKit()`; `bindMeasure` stays author-owned. Fake kits do not auto-bind: focusing a TextField without `bindInput` still throws.

Call `clear()` to drop all roots, reset focus, and record `DISPOSE` on Fake. Idempotent. Use `clear()` on scene hops. Container `remove(child)` unparents and disposes that subtree without tearing down the rest of the screen. `UiNode.visible(false)` hides a node without disposing it. Do **not** clear just to switch locale on key-bound leaves — use [`refreshLocalized`](#key-bound-leaves--locale).

Keep using [`ui()`](ui.md) for author-owned fonts (`createFont` / `font.dispose()`). Pass a loaded `Font` into `draw(draw2d, font)` alongside `services.draw2d()` (draw Font may be the same instance bound for measure).

## Out of scope

- IME composition preview / clipboard / keyboard insets
- CJK fonts and glyphs
- Mobile-web TextField typing (no canvas soft keyboard)
- Android on-screen keyboard Home/End/Delete (hardware keys map when the host delivers them)
- Multiline or rich text
- Pad on leaves (containers only: VBox/HBox/Grid/Panel)
- Nested dock (dock on non-root nodes)
- Free 2D Scroll (one axis per `Scroll`)
- Scene2D, Skin, or a separate `GdxUiKit`
- Per-leaf callbacks and `UiKit.tick`
- Semantic accessibility roles and OS accessibility bridges (TalkBack, ARIA, desktop AT). Nodes can publish an accessible name string for tests and a later bridge
- iOS as a required host
- Theme UI sounds and custom shaders
- Full engine parity
- `TraySlot` / `Swatch` — removed from the stock API

## Theme, Insets, scale

| Type | Role |
| --- | --- |
| `Theme` | Panel / button / focus / toggle / slider / progress / checkbox / scroll-track / TextField field / hover / pressed / selected RGBA plus `body` / `title` `TextStyle` sizes via `setTheme`; `Theme.defaults()` ships colors and typography. Existing constructors keep default hover `0.32/0.55/0.95` and pressed `0.18/0.35/0.75`, and default selected fill `0.18/0.62/0.48`. Authors set hover/pressed with `Theme.withHoverPressed(...)` or the full constructor. Optional Panel nine-slice via `Theme.withPanelNine(path, left, right, top, bottom)` — borders are **texels** on the source texture (see [Panel](#panel-pad--nine-slice-skin)). Named Button variations via `Theme.withButtonVariation(name, fillRGBA, selectedRGBA)` — see [Button variations](#button-variations-and-selected). Named Radio variations via `Theme.withRadioVariation(name, fillRGBA)` or `withRadioVariation(name, fillRGBA, selectedRGBA)`, and Label variations via `Theme.withLabelVariation` — see [RadioGroup / Radio](#radiogroup--radio) and [Label skins](#label-skins) |
| `TextStyle` | Absolute logical px size; factories `body()` (14) and `title()` (22); leaf `role(TITLE\|BODY)` (default body) |
| `Insets` | `top` / `left` / `bottom` / `right` logical px subtracted from the viewport. Pass [`Graphics.safeInsets()`](graphics.md); do not invent padding |
| `uiScale` | Multiplier on glyph `sizePx` (`role.size × uiScale`), chrome pads, gaps, and the 48 logical-px min-hit floor. The layout canvas stays the viewport size in graphics pixels so hits and Draw2D ortho match `Input` coords. Values `<= 0` clamp to `1`. Pass [`Graphics.density()`](graphics.md) for similar physical size across desktop and Android |

### Safe insets

Call `kit.setViewport(width, height, graphics.safeInsets(), uiScale)` from overlay layout. Pass `graphics.density()` as `uiScale`, except [`samples/net`](../../samples/net/), whose documented scale is `uiScale ≈ width/360`. Desktop is zero. Web may be non-zero when CSS `safe-area` is readable; unread CSS and itch iframes stay zero. Android can be non-zero when cutout drawing is on and the device reports a cutout. Samples must not substitute a height-based notch heuristic. Keyboard occlusion is not part of these insets.

| Platform | `Graphics.safeInsets()` |
| --- | --- |
| Desktop (LWJGL3) | `Insets.ZERO` |
| Web (TeaVM) | CSS `env(safe-area-inset-*)` in graphics pixels when the generated page reports them; otherwise `Insets.ZERO`. Itch iframe zeros are expected |
| Android | Host cutout insets when `AndroidConfig.renderUnderCutout` is on (generated default) and the platform reports a cutout. Off keeps host zeros. The facade does not add padding of its own |
| Fake | Whatever `FakeGraphics.setSafeInsets` seeded; default `Insets.ZERO` |

`Graphics.density()` is logical pixels relative to mdpi (`1` = 160 dpi). Pass it as `uiScale` so buttons, fields, and other leaves keep a similar physical size on high-dpi Android. Safe insets stay in the same graphics pixels as `getWidth()` / `getHeight()`.

## API

### Factory (`UiKit`)

| Method | Meaning |
| --- | --- |
| `setTheme(Theme theme)` | Replace color roles (null ignored) |
| `setViewport(width, height, insets, uiScale)` | Viewport + inset + scale; invalidates layout — pass **graphics / window** size for overlay UI |
| `bindMeasure(Font)` | Bind Font for production layout measure; required before `layout()`; cleared by `clear()`; Fake may no-op |
| `bindInput(Input)` | Bind bag Input for TextField OSK / `requestTextFocus`. Production bag auto-binds; Fake kits still require this before focusing a TextField — unbound focus throws `EngineException` mentioning `bindInput` |
| `update(Input, Actions)` | Optional per-frame poll of focus nav, pointer gestures, and focused TextField input. Does not tick Actions and does not activate ordinary buttons. Helpers remain. Same-frame `update` then `UiText.poll` throws `EngineException` |
| `clear()` | Remove all roots and focus; production also unbinds measure; idempotent |
| `button(id, label)` | Literal focusable action leaf |
| `buttonKey(id, key)` | Key-bound button — widget `id` ≠ opaque localization `key` |
| `label(id, text)` | Literal text leaf. `Label.text(String)` updates the string later |
| `labelKey(id, key)` | Key-bound label — widget `id` ≠ opaque localization `key` |
| `toggle(id)` | Focusable unlabeled on/off **switch** — `checked()` / `checked(boolean)`; `labelledBy(Label)` (`Labellable`) |
| `checkbox(id, label)` / `checkboxKey(id, key)` | Focusable **labeled** CheckBox leaf — separate type from Toggle |
| `radioGroup(id)` / `radio(id, label)` / `radioKey(id, key)` | Exclusive RadioGroup; Radios must be `group.add(radio)` (orphan fails closed) |
| `slider(id)` | Focusable range leaf — `min` / `max` / `step` / `value` (invalid range → `EngineException`); `labelledBy(Label)` (`Labellable`) |
| `textField(id)` / `textFieldKey(id, key)` | Focusable single-line TextField — `text` / `caret` / `placeholder` / `enabled`; `labelledBy(Label)` (`Labellable`); min-hit ≥ 48 |
| `progress(id)` | Non-focusable determinate ProgressBar — `min` / `max` / `value` (finite; min≤max) |
| `image(id, path)` | Textured icon — required `size(w, h)` logical px; path resolves through `Textures` |
| `panel(id)` | Nestable card / root HUD band; `add(UiNode)`, `remove(UiNode)`, `pad(float)`; `panel.label(childId, text)` or `panel.labelKey(childId, key)` for nested labels. A second root Panel throws `EngineException` |
| `vbox(id)` | Vertical stack — `add(UiNode)`, `gap(float)`, `pad(float)`, `align(Align)`, `expand(UiNode)` |
| `hbox(id)` | Horizontal row — `add(UiNode)`, `gap(float)`, `pad(float)`, `align(Align)`, `expand(UiNode)` |
| `grid(id)` | Fixed-column grid — `columns(n)`, `add(UiNode)`, `gap(float)`, `pad(float)`, optional `cellSize(float)` |
| `spacer(id)` | Empty main-axis child — required `size(logicalPx)` before layout; not focusable |
| `dock(node, Dock)` | Pin a **root** node to `Dock.TOP` / `BOTTOM` / `LEFT` / `RIGHT`; reserves space for flow in one `layout()`. A second root on the same edge throws |
| `scroll(id)` | Single-child viewport — `add(UiNode)`, `axis`, `offset`, `followFocus`, optional `viewportHeight` / `viewportWidth` |
| `modalOverlay(id)` | Content dialog — `add(UiNode)` hosts a body, optional `dismiss` / `dismissKey`, `dismissOnCancel` default true. Full-viewport scrim. A second Modal throws `EngineException`. Nested Modal throws |
| `dropdown(id)` / `dropdownKey(id, key)` | Closed field plus items. `item` / `itemKey`, `selected` / `selectedId` / `selected()`. Open pushes a light overlay on the same stack as the modal |
| `list(id)` | Vertical single-select list. `item` / `itemKey`, `selected` / `selectedId`, `followFocus` default true, optional `viewportHeight` |
| `tabs(id)` | Tab bar plus one visible page. `tab` / `tabKey`, `page(tabId, node)`, `selected` / `selectedId`. Inactive pages are `visible(false)`. Switching does not `clear()` the screen |
| `refreshLocalized(Localization)` | Re-resolve key-bound strings in place (no required clear). Literal setters stay |
| `focusScope()` | Focus ring — see [FocusScope](#focusscope--uiactions) |
| `layout()` | Assign `UiBounds` in logical space (records `LAYOUT` on Fake); production fails closed if measure unbound |
| `hit(x, y)` | Top-most target; interactive min touch ≥ 48 × uiScale logical px — records `HIT` on Fake; focuses edged focusables; Scroll clips hit to viewport |
| `draw(draw2d, font)` | `setOrtho2D` + single Y-flip into Draw2D space; Scroll paints under scissor; records draw leaf kinds on Fake |
| `find(id)` | Live widget by id, walking roots then nested children. Miss, `null`, or blank id returns `null`. Hidden widgets still match |
| `findButton(id)` / `findToggle(id)` / `findLabel(id)` / `findSlider(id)` / `findCheckBox(id)` / `findDropdown(id)` / `findPanel(id)` / `findVBox(id)` / `findHBox(id)` / `findGrid(id)` / `findModal(id)` / `findImage(id)` / `findColorRect(id)` / `findProgress(id)` / `findTextField(id)` / `findRadioGroup(id)` / `findRadio(id)` / `findScroll(id)` / `findList(id)` / `findTabs(id)` / `findSpacer(id)` | Typed lookup. Matching type on a hit; `null` on a miss or wrong type |
| `load(path)` | Read a packaged UI document and replace the live widget tree on success. Failed load keeps the previous tree. Does not unbind measure. A document that names `theme` applies that Theme asset |
| `add(path)` | Join a second packaged UI document onto the live tree and return a `UiInstance`. Document ids stay. Document `theme` is ignored. Failed add keeps the live tree. Missing path names the path |
| `pack(path)` | Decode a packaged UI document into an author-held `PackedUi`. Does not join the live tree. Packing the same path twice yields two handles. Missing path names the path. Document `theme` is ignored |
| `add(PackedUi)` | Join a packed prototype onto the live tree with document ids. Document `theme` is ignored. Failed add keeps the live tree |
| `instance(PackedUi, prefix, parent)` | Clone a pack with ids rewritten as `prefix + "/" + id`. Null parent joins extra roots. Non-null parent grafts a single-root document. Blank or null prefix fails closed |
| `instance(path, prefix, parent)` | Read `path` and instance it with the same prefix, parent, and rewrite rules |
| `loadTheme(path)` | Read a packaged Theme asset and replace the session Theme on success. Decode starts from `Theme.defaults()`. Failed load keeps the previous Theme |

### Find by id

`kit.find(id)` returns the live `UiNode` whose id matches, or `null` on a miss. Lookup walks nested children (a `play` Button under `shell-menu` is found from the kit). `find(null)`, `find("")`, and an id that is not on the tree return `null` and leave the tree unchanged. Hidden widgets still match. After `clear()`, later lookup of a previous id returns `null`.

Typed finders (`findButton`, `findToggle`, `findLabel`, and the rest of the factory catalog) return the matching type. A typed miss returns `null`: `findButton("play")` hits the Play Button, and `findButton("music-toggle")` returns `null` when that id is a Toggle.

Dropdown, list, and tab **item** ids return as `UiNode`. There is no public item type. `findButton` of an item id returns `null`.

`find` walks the live tree on each call. After a load or rebuild, cache the widget you bind rather than looking it up every frame.

### Load a UI document

`kit.load(path)` reads a packaged JSON document through the kit `Files` and instantiates the same factory catalog Java uses. Production bags pass bag `Files` into `DefaultUiKit`. Fake kits `bindFiles`. A load on a kit with no Files fails closed. Successful load **replaces** the previous widget tree. Reloading the same path yields new widget instances. `load` does **not** unbind measure — production `layout()` after load still uses the bound Font. `clear()` still drops measure.

Failed load throws `EngineException` that names the path (or the illegal type / id / nest / unknown key) and **keeps the previous tree**. Missing `ui/missing.json`, unknown widget `type`, duplicate id, nested Modal, and unknown document keys all fail closed. Decode builds a scratch tree and swaps only on success.

Document fields: `schemaVersion` `1`, optional `theme`, and `roots`. Widget `type` is the Java type name (`Button`, `ModalOverlay`, …). Property names follow the Java setters (`labelKey`, `textKey`, `variation`, `labelledBy`, `dock`, `expand`, `icon`, `pad`, `gap`, `columns`, …). Dropdown, List, and Tabs use `items` / `tabs` / `page`, not `children`. Nested Panels are legal in a document even when a root HUD Panel is also present.

A document that omits `theme` keeps the session Theme from `setTheme`, `loadTheme`, or `Theme.defaults()`. A document that names `theme` loads that Theme asset before replacing the tree. If that Theme path is missing or the Theme asset is invalid, load fails, the previous tree stays, and the previous Theme stays.

Key-bound labels stay empty until `refreshLocalized`, same as `buttonKey` / `labelKey`. After load, bind with `find` / typed finders. Java factories stay valid for games that never load a UI file. World scene JSON stays a world document.

```java
UiKit kit = services.uiKit();
kit.bindMeasure(hudFont);
kit.load("ui/menu.json");
kit.refreshLocalized(services.localization());
Button play = kit.findButton("play");
```

### Add a UI document

`kit.add(path)` reads a second packaged JSON document through the kit `Files` and **joins** its roots onto the live tree. Previous widgets stay, including object identity: after load of `ui/menu.json` and add of `ui/settings.json`, `find("play")` is the same live Button and `find("music-toggle")` hits. Document ids stay, so Settings can keep `music-toggle`. `add` returns a `UiInstance` handle. A kit with no Files fails closed.

Failed add throws `EngineException` and **keeps the live tree**. Missing `ui/missing.json` names that path. Unknown widget `type`, duplicate id against the live tree, a second Modal, a second root Panel, nested Modal, illegal dock, and unbound Files all fail closed. Decode builds a scratch tree first. A document that is legal alone still fails when joining would create a second live root Panel or Modal, or when an id already lives. No extra widget from the bad document attaches.

A document that names `theme` is ignored on `add`. The session Theme from `setTheme`, `loadTheme`, or `Theme.defaults()` stays. Opening Settings must not restyle the HUD. `load` still applies a named document Theme.

Key-bound labels on the attached tree stay empty until `refreshLocalized`, same as load.

`UiInstance.dispose()` drops only the widgets that handle attached. After Settings dispose, `find("play")` still hits and `find("music-toggle")` misses. Dispose is idempotent, including after `clear()` or replace-`load`. After those, the handle is spent and a later `dispose()` is a no-op. `load` still **replaces** the tree and drops attached ids.

```java
UiKit kit = services.uiKit();
kit.load("ui/menu.json");
UiInstance settings = kit.add("ui/settings.json");
Button play = kit.findButton("play");
Toggle music = kit.findToggle("music-toggle");
settings.dispose();
```

### Pack and instance a UI document

`kit.pack(path)` reads a packaged JSON document through the kit `Files`, validates it, and returns a `PackedUi` prototype. The live tree stays: after pack of `ui/row.json`, `find("play")` still hits and `find("title")` misses. Packing the same path twice yields two distinct handles. There is no process-global pack cache. A kit with no Files fails closed. Missing `ui/missing.json` throws `EngineException` that names the path and returns no prototype.

`add` keeps document ids. `instance` rewrites every id reference in the cloned copy as `prefix + "/" + id`: widget ids, `labelledBy`, `expand`, dropdown / list / tab item ids, Modal `dismissId`, and the matching `selected` ids. After `instance(pack, "row-a", null)`, kit `find("row-a/title")` hits and kit `find("title")` misses. Handle lookup stays local to that copy: `instance.find("title")` and `instance.findLabel("title")` return that copy’s Label.

`instance(packed, prefix, parent)` and `instance(path, prefix, parent)` both land. `parent == null` joins the copy as extra roots. A non-null parent grafts a single-root document: `row-a/row` becomes a child of `host`. A multi-root graft fails closed and leaves `host` unchanged. Blank or null prefix throws `EngineException` and keeps the live tree. A second instance with the same prefix fails closed and keeps the first copy.

`kit.add(packed)` joins with document ids, same as `add(path)`. Use `add` when Settings should keep `music-toggle`. Use `instance` when two copies of the same subtree must stay unique.

Failed pack or instance keeps the live tree. Duplicate prefixed ids, a second Modal, a second root Panel, nested Modal, illegal dock, and unbound Files fail closed. A packed or instanced document that names `theme` is ignored. The session Theme stays.

`UiInstance.dispose()` of one instance drops only that copy. After disposing `row-a`, `find("play")` and `find("row-b/title")` still hit and `find("row-a/title")` misses. Dispose after `clear()` or replace-`load` is a no-op.

```java
UiKit kit = services.uiKit();
kit.load("ui/menu.json");
PackedUi row = kit.pack("ui/row.json");
UiInstance a = kit.instance(row, "row-a", null);
UiInstance b = kit.instance(row, "row-b", null);
Label title = a.findLabel("title");
a.dispose();
Button play = kit.findButton("play");
```

### Load a Theme asset

`kit.loadTheme(path)` reads a packaged Theme JSON through the kit `Files` and replaces the session Theme on success. Decode starts from `Theme.defaults()`. Omitted roles keep those defaults. Java `setTheme` and the existing `Theme` constructors stay valid for games that never load a Theme file.

Failed Theme load throws `EngineException` that names the path and **keeps the previous Theme**. Missing `ui/missing-theme.json`, unknown Theme keys, and non-finite RGBA / sizes / borders fail closed. A Theme asset that names a missing Panel nine-slice texture still loads; layout or draw then fails closed and names that texture path, same as Java `withPanelNine`.

Theme fields: `schemaVersion` `1`, optional color roles as RGBA arrays (`panel`, `button`, `focus`, `toggleOn`, `toggleOff`, `sliderTrack`, `sliderFill`, `sliderThumb`, `scrollTrack`, `progressTrack`, `progressFill`, `checkboxBox`, `checkboxMark`, `fieldFill`, `fieldCaret`, `fieldPlaceholder`, `hover`, `pressed`, `selected`), optional `body` / `title` sizes, optional `panelNine` (`path`, `left`, `right`, `top`, `bottom` texels), and optional `buttonVariations` / `radioVariations` / `labelVariations`. Button variations author `fill` and `selected`. Radio variations author `fill` and optional `selected`. Label variations author `color` and `fill`.

```json
{
  "schemaVersion": 1,
  "panelNine": { "path": "ui/panel.png", "left": 8, "right": 8, "top": 8, "bottom": 8 },
  "buttonVariations": {
    "ghost": {
      "fill": [0.10, 0.12, 0.16, 0.45],
      "selected": [0.22, 0.55, 0.40, 1.0]
    }
  }
}
```

```java
UiKit kit = services.uiKit();
kit.loadTheme("ui/theme.json");
kit.load("ui/menu.json");
kit.add("ui/settings.json");
Button play = kit.findButton("play");
Toggle music = kit.findToggle("music-toggle");
```

### Leaves / containers (selected)

| Type | Key surface |
| --- | --- |
| `UiNode` | Nestable tree node — `id()`, `bounds()`, `visible(boolean)` / `visible()`, `tooltip(text)` / `tooltipKey(key)`, `accessibleName()` / `accessibleName(text)` / `accessibleNameKey(key)`; hidden nodes skip layout, hit, draw, and focus |
| `Focusable` | Focus-ring leaf — `id()`, `enabled()`; `Button` / `Toggle` / `CheckBox` / `Radio` / `Slider` / `TextField` implement (`ProgressBar` does **not**) |
| `Labellable` | `labelledBy(Label)` — shared by `Toggle`, `Slider`, and `TextField`; `clear()` drops links |
| `Button` | `id()`, `label()` / `label(String)` / `labelKey(String)`, `enabled(boolean)` / `enabled()`, `role(TextStyle.Role)`, `variation(String)` / `variation()`, `selected(boolean)` / `selected()`, `icon(path)`, `iconTint(r, g, b, a)`, `bounds()` |
| `Label` | `id()`, `text()` / `text(String)` / `textKey(String)`, `role(TextStyle.Role)`, `wrap(boolean)`, `variation(String)` / `variation()`, `color(r, g, b, a)`, `fill(r, g, b, a)`, `bounds()` |
| `Toggle` | Unlabeled switch — `id()`, `checked()` / `checked(boolean)`, `labelledBy(Label)`, `enabled`, `bounds()` — flips on accept, edged pointer hit, or a release on the linked label. The label is not focusable |
| `Image` | `kit.image(id, path).size(w, h).tint(r, g, b, a)` — textured icon, not focusable; default tint opaque white `1, 1, 1, 1`; bounds stay `size × uiScale` |
| `ColorRect` | `kit.colorRect(id).size(w, h).color(r, g, b, a)` — art-free fill, not focusable; default `RECT`, opt-in `CIRCLE`; bounds stay `size × uiScale` |
| `CheckBox` | Labeled checkbox — `id()`, `label()` / `label(String)` / `labelKey(String)`, `checked()` / `checked(boolean)`, `enabled`, `bounds()` — **not** a Toggle skin |
| `Radio` / `RadioGroup` | Exclusive set — `Radio.label()` / `label(String)` / `labelKey(String)`, `Radio.variation(String)` / `variation()`, `RadioGroup.add(Radio)`, `orientation(VERTICAL\|HORIZONTAL)`, `wrap(boolean)`, `selected(id)` / `selectedId()`; ≥1 selected after first select (empty clear refused). Default orientation `VERTICAL`, wrap `false` |
| `Slider` | `id()`, `value` / `min` / `max` / `step` (finite; min≤max or `EngineException`), `labelledBy(Label)`, `enabled`, `bounds()` — steps via `ui_left` / `ui_right`; drag via `UiPointers.poll`; label release focuses for drag and does **not** change value |
| `TextField` | Single-line field — `id()`, `text` / `caret` / `placeholder`, `labelledBy(Label)`, `enabled`, `bounds()` — see [TextField](#textfield); Fake records `Kind.TEXT` and `DRAW_TEXTFIELD` |
| `ProgressBar` | Determinate bar — `value` / `min` / `max` (finite; min≤max); not focusable; Fake records `DRAW_PROGRESS` (not `DRAW_BUTTON`) |
| `Panel` | `id()`, `add(UiNode)`, `pad(float)`, `label(labelId, text)`, `labelKey(labelId, key)`, `bounds()` — nestable padded card; a root undocked Panel keeps the HUD band; see [Panel pad + nine-slice skin](#panel-pad--nine-slice-skin) |
| `VBox` | `id()`, `add(UiNode)`, `remove(UiNode)`, `gap(float)`, `pad(float)`, `align(Align)`, `expand(UiNode)`, `bounds()` — children top→bottom |
| `HBox` | `id()`, `add(UiNode)`, `remove(UiNode)`, `gap(float)`, `pad(float)`, `align(Align)`, `expand(UiNode)`, `bounds()` — children left→right |
| `Grid` | `id()`, `columns(n)`, `add(UiNode)`, `remove(UiNode)`, `gap(float)`, `pad(float)`, optional `cellSize(float)`, `bounds()` — see [Grid](#grid) |
| `Spacer` | `kit.spacer(id).size(logicalPx)` — empty main-axis child; not focusable |
| `Align` | Cross-axis: `START` / `CENTER` / `END` / `STRETCH` (default `STRETCH`) |
| `Dock` | Root edge: `TOP` / `BOTTOM` / `LEFT` / `RIGHT`; undocked roots keep top-pack; a second root on the same edge throws |
| `Scroll` | `id()`, `add(UiNode)` (one child; re-adding the same child is idempotent; a second distinct child throws), `axis` (`VERTICAL` default), main-axis `offset` / `followFocus`, `viewportHeight` / `viewportWidth`, `bounds()` — see [Scroll honesty](#scroll-honesty) |
| `ModalOverlay` | `id()`, `add(UiNode)`, `remove(UiNode)`, `dismiss(dismissId, label)`, `dismissKey(dismissId, key)`, `dismissOnCancel(boolean)`, `bounds()` |
| `Dropdown` | `id()`, `item(itemId, label)`, `itemKey(itemId, key)`, `selected(id)`, `selectedId()`, `selected()`, `open()` / `open(boolean)`, `enabled`, `bounds()`. Closed field shows the selected label. Empty dropdown opens an empty popup |
| `List` | `id()`, `item(itemId, label)`, `itemKey(itemId, key)`, `selected(id)`, `selectedId()`, `followFocus` default true, `viewportHeight`, `bounds()`. Vertical, single-select |
| `Tabs` | `id()`, `tab(tabId, label)`, `tabKey(tabId, key)`, `page(tabId, node)`, `selected(id)`, `selectedId()`, `bounds()`. Tab bar plus one visible page |
| `FocusScope` | `add(Focusable)` optional reorder, `focus(id)` fails closed on unknown or hidden ids, `focusNext` / `focusPrev`, `focusUp` / `focusDown`, `focusLeft` / `focusRight`, `activateFocused` → `UiHit`, `focusedId()` — layout auto-collects the ring; next/prev/spatial skip `enabled == false`; left/right on a focused TextField move the caret (steal) |
| `UiActions` | Pure helper — `UiActions.poll(Actions, FocusScope)` maps focus edges (incl. left/right); does **not** activate or handle `ui_cancel` |
| `UiText` | Pure helper — `UiText.poll(Input, Actions, FocusScope)` **once per frame**; drains `chars()`, Space inserts (no activate), Enter commits, Backspace/Delete, Home/End, hold-repeat 400/50 ms — see [UiText](#uitext) |
| `UiPointers` | Thin helper — `UiPointers.poll(Input, UiKit)` → `UiHit` for Slider drag, Scroll pan, axis-matched wheel (`getScrollY` or `getScrollX` per `Scroll.axis()`), and same-target release activate (pan / drag-off cancel). Gesture state is per session |
| `UiHit` | `id()`, `activated()` — `UiHit.none()` when miss / empty focus |
| `UiBounds` | `x`, `y`, `width`, `height`, `centerX` / `centerY`, `contains` — logical top-left space |

### Layout measure (production)

`DefaultUiKit` lays out from a Font bound with `bindMeasure(font)` — advances and line height come from `Font.measure` at `theme.role.size × uiScale` (single glyph-scale owner; see [Ui / faceSize](ui.md)). Unbound `layout()` throws `EngineException`. Leaves default to body; call `label.role(TextStyle.Role.TITLE)` (or button) for title size. Labels size to metrics + pad only (no 48px floor); Buttons, dismiss controls, Toggle, CheckBox, Radio, Slider, and TextField keep the **≥48 × uiScale** min-hit floor. Fake `bindMeasure` installs that same font for strings without a seed. `seedMeasureAdvance` / `seedMeasureLineHeight` override the font (logical px, multiplied by `uiScale` once). Unbound and unseeded advances still fail closed.

### Single-line ellipsis

When a `VBox` (or nested VBox under Scroll) assigns a Label/Button width narrower than the full string advance + pad, the kit marks that leaf and paint truncates with an ellipsis so chrome does not overflow — unless the label opted into wrap. Prefer `…` (U+2026) when the face has that glyph; sample `fonts/hud.fnt` does **not**, so backends fall back to ASCII `"..."`. Leaf bounds never exceed the clamped width (Buttons may still floor at 48 for hit). **HBox rarely ellipsizes** — it sizes children to their natural advance and does not width-clamp leaves today. `label.wrap(true)` grows height by whole lines inside that clamp and does not ellipsize. Default wrap is off.

`vbox.gap(logicalPx)` / `hbox.gap(logicalPx)` set inter-child spacing (default 8 × `uiScale`). `0` packs flush. Negative or non-finite gap fails closed.

`vbox.pad(logicalPx)` / `hbox.pad(logicalPx)` inset **all sides** of the box content area (default `0`, × `uiScale` once at layout). Gap, `align`, and `expand` apply **inside** the padded area — children start `pad × uiScale` logical px inside the box content edge. Negative or non-finite pad fails closed like gap (`EngineException` at set time; no partial layout). **Not** the same as leaf **`BUTTON_PAD`** (16 logical px inside Button/Label measure and paint): box `pad` moves the whole child stack; `BUTTON_PAD` is per-leaf text chrome and still applies inside a padded box. `Panel.pad` and `Grid.pad` use the same contract (see below).

`kit.spacer(id).size(logicalPx)` is an empty, non-focusable child: height in a VBox, width in an HBox, cross-axis extent 0, and gap still applies around it. Size is required before layout.

```java
Font hud = services.ui().createFont("fonts/hud.fnt");
UiKit kit = services.uiKit();
kit.setTheme(
    Theme.defaults().withPanelNine("ui/panel.png", 8f, 8f, 8f, 8f)); // optional Panel skin
kit.bindMeasure(hud);
kit.setViewport(w, h, services.graphics().safeInsets(), services.graphics().density());
Panel chrome = kit.panel("hud").pad(8f);
chrome.labelKey("shell-title", "shell.title").role(TextStyle.Role.TITLE);
// build tree…
kit.layout();
kit.draw(services.draw2d(), hud); // draw uses the same role size × uiScale
```

### Containers and nested settings rows

Place multiple actions inside a `VBox`, `HBox`, `Grid`, or nested `Panel` — do **not** pile bare root buttons and expect a tray band. Nest freely: `VBox` → `Grid` / `HBox(Label, Toggle)` / `HBox(Label, Slider)` / labeled `CheckBox` / `RadioGroup` / nested `Panel` is the settings-row pattern. Shell Settings packs music/volume into a two-column `Grid`.

### Fail-closed authoring

Illegal trees throw `EngineException` at the authoring call and leave the tree unchanged:

- Reusing a session id (factory, `panel.label` / `labelKey`, or `modal.dismiss` / `dismissKey`)
- `add` of a node that does not belong to this kit session
- A second root `Panel` or a second `ModalOverlay`
- Nesting a `ModalOverlay`
- Docking two roots on the same edge
- A second distinct `Scroll` child (`add` of a different node; re-adding the same child stays)

Create a nested Panel, `add` it into a container, then create the root HUD Panel if the screen still needs the band.

- Two or more **bare root** `button()` leaves without a container **fail closed** at `layout()` (`EngineException` mentioning container).
- A `Button` whose `variation(name)` is not on the session Theme fails closed at `layout()` or `draw()` (`EngineException`); the kit does not silently paint the default fill for that unknown name. Blank or null `variation` clears back to the session `button*` fill.
- Interactive targets (Button / Toggle / CheckBox / Radio / Slider / TextField / dismiss) expand to at least **48×48 × uiScale** logical px; Labels, Images, ColorRects, and ProgressBar do not enter the focus ring.
- `focusUp` / `focusDown` walk sibling focusables in parent `VBox`, vertical `RadioGroup`, or `Grid` cell neighbors when applicable (walking through `Scroll`); otherwise FocusScope add-order. A wrapped horizontal `RadioGroup` walks up/down across rows.
- `focusLeft` / `focusRight` step a focused enabled `Slider` by `step`; otherwise move among `HBox` siblings, horizontal `RadioGroup` row neighbors, or `Grid` cell neighbors.

### Grid

`kit.grid(id).columns(n)` packs children **row-major** in add order. `columns` is required before `layout()` — unset or `n < 1` fails closed (`EngineException`). `gap` (default 8) and `pad` (default 0) are logical px × `uiScale` once, same honesty as VBox/HBox.

**Optional `cellSize(logicalPx)`:** when set, every cell is that equal width and height (× `uiScale`). When **unset**, each column width is the max natural width of children in that column and each row height is the max natural height in that row (ragged inventories). Negative or non-finite `cellSize` / `gap` / `pad` fail closed at set time.

Fake records `CREATE` with leaf type `GRID` (no `DRAW_GRID`). Spatial focus walks neighboring cells; a focused `Slider` still steals `ui_left` / `ui_right` for value steps. With non-zero `setViewport` insets, Grid content stays inside the inset content area.

```java
Grid inv = kit.grid("inv").columns(3).gap(8f).pad(4f);
// optional: inv.cellSize(48f); // equal cells; omit for max-natural tracks
inv.add(a).add(b).add(c).add(d).add(e).add(f);
```

### Panel pad + nine-slice skin

`panel(id)` is a nestable padded card. `panel.add(UiNode)` nests any child from this session. Nested labels via `label` / `labelKey` still work. A **root undocked** Panel keeps the top HUD band this slice so existing HUD titles do not jump. A nested Panel lays out, hits, and paints as a padded card; it is not a silent gap.

`panel.pad(logicalPx)` insets nested children from the Panel content edge on all sides (default `0`, × `uiScale` once). Negative or non-finite pad fails closed like VBox (`EngineException` at set). With non-zero viewport insets, padded Panel content stays inside the inset content area. One root Panel is allowed; a second root Panel throws.

**Theme Panel skin:** `Theme.withPanelNine(path, left, right, top, bottom)` sets an optional nine-slice frame. Border units are **texels** on the source texture (not logical UI px) — convert if your art is authored at a different density than the draw scale. When set, Panel draw keeps Fake `DRAW_PANEL` and paints via [`Draw2D.nineSlice`](draw2d.md) (region patches). When unset (null/blank path), procedural `UiGlyphs` chrome is unchanged. A missing or unloadable skin path fails closed (`EngineException`) — the kit does **not** stretch the full texture as a substitute nine-slice. Shell uses `ui/panel.png` with 8-texel borders.

### Button variations and selected

Unset Buttons keep today’s session `button*` fill (plus hover / pressed). `Theme.defaults()` does not change that paint. Authors add named looks with `Theme.withButtonVariation(name, fillR, fillG, fillB, fillA, selectedR, selectedG, selectedB, selectedA)`. Names are author-owned strings (`ghost` is a sample name, not a closed enum). `withPanelNine` and `withHoverPressed` copy the variation map.

`button.variation("ghost")` paints that Theme fill. `button.variation(null)` or `variation("")` clears the name. `Button.role` stays typography: `role(TITLE)` changes text size and does not pick a variation. `button.selected(true)` paints the selected chrome for that variation (or Theme `selected*` when the variation is unset). Selected chrome is distinct from the kit focus ring — the ring stays the kit-owned stroked rect in Theme `focus*`. Disabled Buttons still paint at **0.4** of the enabled fill alpha and do not activate.

An unknown variation name fails closed at `layout()` or `draw()` with `EngineException`. Fake still records `DRAW_BUTTON`.

`withPanelNine`, `withHoverPressed`, `withButtonVariation`, `withRadioVariation`, and `withLabelVariation` copy every authored variation map.

Shell authors a distinct ghost fill and shows Play as the default Button, Settings as ghost, and the locale control as selected.

### Button icon and icon tint

`Button.icon(path)` paints an optional texture left of the label inside the same Button. Hit stays one Button: a tap on the icon activates that Button, and Fake still records `DRAW_BUTTON`. `icon(null)` or `icon("")` clears the icon; the Button still activates. An empty label with an icon is allowed. A missing or unloadable icon path fails closed with `EngineException` at `layout()` or `draw()` — the kit does not paint a substitute icon or skip the missing path. Headless tests seed the icon path with `textures().putTexture` before layout.

`Button.iconTint(r, g, b, a)` recolors the icon blit. Unset icon tint is opaque white `1, 1, 1, 1`. Icon Buttons keep the **≥48 × uiScale** min-hit floor.

Shell shows Play as one icon Button using `ui/hud-icon.png`.

### Labellable (Toggle + Slider)

`Toggle` and `Slider` implement `Labellable`. `labelledBy(Label)` links a pointer release on that label to the control; the label stays out of the focus ring. `labelledBy(null)` clears the link. `clear()` drops all labelledBy links. A label that is not a leaf of this session fails closed.

- **Toggle** — label release flips `checked` (`VALUE` / `ACTIVATE` on the toggle id), same as accept / edged hit.
- **Slider** — label release **focuses** the Slider for drag and does **not** change `value` from that release alone.

### Toggle vs CheckBox

Use **`Toggle`** for an unlabeled switch next to a separate `Label` in an `HBox` or `Grid` (music / mute row). Prefer `toggle.labelledBy(label)` so a pointer release on the label flips the toggle. Use **`CheckBox`** when the control carries its own label text (or `checkboxKey`) as one focusable leaf. CheckBox is a distinct leaf type — not a Toggle skin — and Fake records `CREATE` / `DRAW_CHECKBOX` separately from `TOGGLE`.

### Image

`image(id, path).size(width, height)` paints `Draw2D.texturedRect` at that logical size, multiplied by `uiScale` once. Size is required before `layout()` and must be finite and `>= 0` (zero is allowed). A missing or unloadable path throws `EngineException` and does not count as a successful `DRAW_IMAGE`. The leaf is not focusable. `hit` returns the image id with `activated() == false`. Fake records `CREATE`, `LAYOUT`, and `DRAW_IMAGE`. Headless tests seed the path with `textures().putTexture` before layout.

`Image.tint(r, g, b, a)` recolors the blit (`Draw2D.texturedRect` already tints by the current draw color). Unset tint stays opaque white `1, 1, 1, 1`, so existing Image paint is unchanged. A missing path still fails closed after tint. Image stays non-focusable.

Shell docks `ui/hud-icon.png` at 32×32 beside a progress bar (`samples/shell` assets) and leaves that HUD Image on the default white tint.

### ColorRect

`colorRect(id).size(width, height)` paints an art-free fill at that logical size, multiplied by `uiScale` once. Size is required before `layout()` and must be finite and `>= 0` (zero is allowed). Unset size fails closed with `EngineException` and does not count as a successful `DRAW_COLOR_RECT`. Unset `color` is opaque white `1, 1, 1, 1`. `color(r, g, b, a)` is live: a later draw uses the new RGBA without rebuilding the tree. Non-finite RGBA fails closed at set time. Default shape is `ColorRect.Shape.RECT`. Opt in with `shape(ColorRect.Shape.CIRCLE)`; CIRCLE requires equal width and height and paints an internal disk (`Draw2D` has no public circle). The leaf is not focusable. `hit` returns the ColorRect id with `activated() == false`. Fake records `CREATE` with leaf type `COLOR_RECT`, plus `LAYOUT` and `DRAW_COLOR_RECT`.

Shell docks a ColorRect in the bottom HUD strip beside the existing HUD Image.

### ProgressBar

`progress(id).min(0).max(1).value(0.4f)` is determinate chrome only: layout + paint, no focus, no activate. Invalid / non-finite ranges throw `EngineException`. Fake records `DRAW_PROGRESS` (do not paint progress via `Font.drawString` or fall back to `DRAW_BUTTON`).

### RadioGroup / Radio

Build with `radioGroup` + `radio` / `radioKey`, then `group.add(radio)`. A Radio not under a RadioGroup fails closed (`EngineException`). Selecting one Radio clears siblings; Fake records `VALUE` 0/1 per leaf. After the first selection, clearing to empty is refused (group keeps ≥1 selected).

Default packing is `orientation(VERTICAL)` with `wrap(false)`: one Radio per row, ring plus label. `orientation(HORIZONTAL)` without wrap packs one row. `wrap(true)` is allowed only on horizontal groups and packs radios onto the next row when the row would exceed the layout width. Wrap on a vertical group fails closed at `layout()` with `EngineException`. Wrapped radios keep the **≥48 × uiScale** min-hit floor. Focus in a wrapped group walks left/right on the row and up/down across rows.

`Radio.variation("chip")` is opt-in. Authors add the name with `Theme.withRadioVariation(name, fillR, fillG, fillB, fillA)` or `Theme.withRadioVariation(name, fillRGBA, selectedRGBA)`. Names such as `chip` are author-owned strings, not a closed enum. A chip Radio paints a filled pill and keeps the label inside that fill. An unselected chip paints the Theme chip fill. A selected chip paints the authored selected fill, or Theme `selected*` when the 4-channel overload is used. Selected chrome is distinct from the kit focus ring. An unset Radio still paints the current ring and label. `Theme.defaults()` does not change that paint. Blank or null `variation` clears back to the ring. An unknown Radio variation name fails closed at `layout()` or `draw()`.

`samples/uikit-text` keeps Easy and Hard as stacked vertical ring radios.

### Label skins

Unset Label color stays white. Fake still records `DRAW_LABEL`. `Label.color(r, g, b, a)` sets the text color. `Label.fill(r, g, b, a)` paints a rectangle behind the text. The Label stays out of the focus ring.

`Label.variation(name)` uses a Theme look from `Theme.withLabelVariation(name, colorRGBA, fillRGBA)`. Names such as `caption`, `banner`, and `practice` are author-owned strings, not a closed enum. `Label.role` stays typography: `role(TITLE)` changes text size and does not pick a variation. Explicit `color` / `fill` override the variation channels they set. An unknown Label variation name fails closed at `layout()` or `draw()`. `withPanelNine` and `withHoverPressed` copy the Label variation map.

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

- `kit.dock(root, Dock.TOP|BOTTOM|LEFT|RIGHT)` pins a **session root** on an edge in one `layout()`. Only session roots may be docked; nested children cannot be docked.
- **Reserve-space (breaking vs overlay):** docked roots **subtract** a band from the content rect before undocked roots lay out. Flow and undocked roots pack only in the **remaining** rect — they do not extend under reserved chrome. (Earlier TOP/BOTTOM versions pinned chrome on the edge but still let flow use the full height; upgrade callers that relied on overlay overlap.)
- Reserve order when multiple edges are used: **TOP → BOTTOM → LEFT → RIGHT**. Corner cells at the intersection of TOP/BOTTOM with LEFT/RIGHT belong to the vertical (TOP/BOTTOM) docks.
- Undocked roots keep top-pack in the remaining rect.
- A second root docked to the same edge throws `EngineException`; the first dock stays.
- `VBox` / `HBox` `expand(child)` stretches leftover main-axis space; `align(Align)` sets cross-axis placement (`STRETCH` default).

### Scroll honesty

`Scroll` is a single-child viewport with one **axis** (`Scroll.axis(Scroll.Axis.VERTICAL|HORIZONTAL)`; default **VERTICAL**). `add` of a second distinct child throws `EngineException` and keeps the first child. Re-adding the same child is idempotent. Main-axis content uses `offset()`:

- **Vertical** — positive `offset` reveals **lower** content (same as before). Optional `viewportHeight` fixes the viewport height; unset roots use remaining content height.
- **Horizontal** — positive `offset` reveals content to the **right**. Set `viewportWidth` for a fixed width; unset roots use remaining content width. Pan and followFocus move on **X** including focus ring margin.

Honesty rules (both axes):

- **Hit** — child hit targets are clipped to the Scroll viewport (`hit ∩ clip`). A point outside the viewport does not activate a scrolled-away child even if that child's layout bounds still cover the point.
- **Focus** — with `followFocus(true)`, moving focus to an off-viewport focusable child adjusts `offset` so the focused leaf enters the viewport (Fake can observe `offset()`).
- **Paint** — draw pushes a Draw2D scissor around the viewport before painting content, then pops; Fake records scissor + `DRAW_SCROLL`.
- **Pan** — `UiPointers.poll` pans when the finger moves past `UiPointers.PAN_THRESHOLD` on a Scroll along the active axis; a pan past threshold suppresses child activate on release for that gesture. Gesture state is per kit session, not process-wide.
- **Wheel (axis-matched)** — while the pointer is over a Scroll, wheel deltas on the **active axis only** change `offset` by `delta * UiPointers.WHEEL_STEP` (48 logical px per unit). **Vertical** Scroll uses `Input.getScrollY()`; positive scrollY reveals lower content; **`getScrollX()` is ignored**. **Horizontal** Scroll uses `getScrollX()` only; positive scrollX reveals content to the right; **`getScrollY()` is ignored**. A wheel event outside the viewport does not move that Scroll. There is no shift-modifier horizontal wheel on a vertical Scroll.

### Key-bound leaves + locale

`buttonKey` / `labelKey` / `checkboxKey` / `radioKey` store opaque localization keys. After `localization().setLocale(...)`:

1. Call `kit.refreshLocalized(loc)` — re-resolves text in place; focus id stays stable; no required `DISPOSE` / `CREATE`.
2. Call `layout()` if bounds may change with string length — longer locales grow leaf bounds or ellipsize under the container clamp.
3. On Fake, seed advances for the newly resolved strings before `layout()` (unseeded text still fails closed).

Literal `button` / `label` / `checkbox` / `radio` are unchanged by `refreshLocalized`. A later `Label.text(String)`, `Button.label(String)`, `CheckBox.label(String)`, or `Radio.label(String)` writes a literal and **detaches** the localization key, so a later locale refresh does not restore the old key string. `textKey` / `labelKey` rebinds. `refreshLocalized` updates only key-bound strings, including dropdown item keys, list item keys, tab keys, tooltip keys, and accessible-name keys. Missing keys resolve to the existing `???key???` sentinel and still lay out. Key-bound text is empty until the first `refreshLocalized`. Widget **id** is what `UiHit` / Fake `ACTIVATE` report — never the localization key.

`clear()` + rebuild remains valid for **scene hops** and full tree swaps, but it is **not** the only (or preferred) locale path for UiKit leaves. Author-owned `Font.drawString` HUD still re-`tr`s manually — see [Localization](localization.md).

### TextField

Single-line focusable text leaf. Factory: `kit.textField(id)` or `kit.textFieldKey(id, key)` (key resolves the placeholder via `refreshLocalized`). Min interactive hit ≥ 48 logical px. Theme roles: `fieldFill*` / `fieldCaret*` / `fieldPlaceholder*` (via `Theme.defaults()`).

| Surface | Meaning |
| --- | --- |
| `text()` / `text(String)` | Value; Fake records `Kind.TEXT` (string payload — not float `VALUE`) |
| `caret()` / `caret(int)` | Caret index in `[0, text.length]` |
| `selectionAnchor()` / `selectionAnchor(int)` | Selection origin. Equals `caret()` when nothing is selected |
| `placeholder()` / `placeholder(String)` | Hint when empty |
| `enabled(boolean)` | Disabled fields stay in the ring but skip edit / activate |
| `labelledBy(Label)` | Label release focuses the field; label is not focusable |

Focusing a TextField **requires** bound Input. The production bag auto-binds `services.input()` onto `uiKit()`. Fake kits still need `kit.bindInput(services.input())` first — unbound focus throws `EngineException` mentioning `bindInput` (OSK / fail-closed must not silently no-op). With Input bound, focus calls `Input.requestTextFocus()`; leaving calls `releaseTextFocus()`. Platform OSK / chars matrix: [Input](input.md#platform-text-matrix). Composition preview is out of scope.

### UiText

`io.github.worldsmiths.core.ui.UiText` is a **pure helper** (no bag ownership). Call **once per frame** while an overlay with a TextField is active — a second poll in the same frame would double-apply `chars()` and Backspace. Fake authors must `kit.bindInput(services.input())` before any TextField can receive focus, or OSK / fail-closed never run. Do not call `kit.update` and `UiText.poll` in the same frame — the second call throws `EngineException` and characters apply once.

```java
kit.bindInput(services.input()); // Fake kits; production bag already bound Input
FocusScope focus = kit.focusScope();
UiActions.poll(services.actions(), focus);
UiPointers.poll(services.input(), kit);
UiText.poll(services.input(), services.actions(), focus); // once per frame
kit.layout();
kit.draw(services.draw2d(), hudFont);
```

When a TextField is focused:

- `Input.chars()` inserts at the caret (Unicode / BMP honesty — see [Input](input.md#platform-text-matrix)).
- Space inserts `" "` and does **not** ACTIVATE (sibling Buttons stay idle).
- Enter records ACTIVATE/commit, inserts no newline, and **keeps focus** by default (author may blur).
- Click / same-target release on the field places the caret. Shift+click extends the selection from the current anchor.
- Shift+Left / Shift+Right extend the selection. Unshifted arrows collapse it.
- `Home` / `End` move the caret to the start / end. Shift keeps the anchor.
- `Delete` removes the character after the caret, or the selection.
- Backspace deletes via `Input.isKeyJustPressed(Key.BACKSPACE)` on the first press (control char 8 is filtered from `chars()` so it does not dual-delete). Holding Backspace or Delete repeats after **400 ms**, then every **50 ms**. Web hosts still report Backspace and Delete held bits from processor `keyDown` / `keyUp` when TeaVM omits LibGDX pressed keys.
- Left/right caret motion is `UiActions` → `FocusScope` steal (focus id unchanged).
- A long focused value scrolls horizontally so the caret stays visible. An unfocused field may ellipsize.
- Android hardware Home maps `MOVE_HOME` **122**. Android OSK often cannot produce Home, End, or Delete — do not claim those OSK keys.

**Footgun:** skipping `UiText.poll` and bare-`activateFocused` on `ui_accept` dual-fires Space as accept. When the focused leaf is a TextField, let `UiText` own Enter/Space; only call `activateFocused` on `ui_accept` for non-text focusables (Buttons, Toggles, …).

### Optional update

`kit.update(input, actions)` is optional. It polls focus navigation, pointer gestures, and a focused TextField the same way the helpers do, then returns the pointer `UiHit`. It does **not** tick `Actions` and does **not** activate ordinary buttons — the author still calls `activateFocused` for those. `UiActions`, `UiPointers`, and `UiText` remain. Golden samples may keep helper loops.

Calling `kit.update` and `UiText.poll` in the same frame throws `EngineException`. Characters apply once.

```java
kit.layout();
UiHit pointer = kit.update(services.input(), services.actions());
if (services.actions().justPressed("ui_accept") && !nameId.equals(kit.focusScope().focusedId())) {
  handle(kit.focusScope().activateFocused());
}
handle(pointer);
```

### FocusScope + UiActions

Engine-seeded actions: `ui_focus_next` (TAB), `ui_focus_prev` (Shift+TAB), `ui_accept` (Enter / Space / pad A / `PadButton.A`), `ui_up` / `ui_down` (**DPAD + keyboard up/down**), `ui_left` / `ui_right` (**DPAD + keyboard left/right**), `ui_cancel` (**Escape, Android `Key.BACK`, and pad B / `PadButton.B`**). See [Input](input.md). Focus next/previous and spatial moves skip controls with `enabled == false`. Layout collects the focus ring from visible tree order; `FocusScope.add` is optional reorder. When a modal is open, Tab stays inside the dialog. `kit.update` consumes `ui_cancel` and dismisses the modal when `dismissOnCancel` is true (default). Authors using helper loops still poll `ui_cancel` if they do not call `update`.

```java
// Menu / Settings mode only — do not poll after hopping to gameplay.
FocusScope focus = kit.focusScope();
UiActions.poll(services.actions(), focus);
UiText.poll(services.input(), services.actions(), focus); // once per frame when TextField present
if (services.actions().justPressed("ui_accept") && !nameId.equals(focus.focusedId())) {
  // TextField focused: UiText already owns Enter (commit) and Space (insert).
  handle(focus.activateFocused());
}
UiHit pointer = UiPointers.poll(services.input(), kit);
handle(pointer);
if (services.actions().justPressed("ui_cancel")) {
  // Helper loops: hide or otherwise close the dialog. kit.update consumes this edge when dismissOnCancel is true.
}
```

- `UiActions.poll` never calls `activateFocused`, never handles `ui_cancel`, and never ticks Actions — authors own accept and dismiss (except TextField Enter via `UiText`).
- Kit `layout` / `draw` do **not** auto-poll Actions, pointers, or text.
- Disabled focused leaf → `UiHit(id, false)` and no Fake `ACTIVATE` / `VALUE`.
- Empty focus → `UiHit.none()`.
- Toggle accept / release-click flips `checked` and records Fake `ACTIVATE` + `VALUE`. Slider left/right / drag records `VALUE` within min/max. TextField left/right moves caret without leaving focus.

### Pointer activate (same-target release)

Stock menus poll `UiPointers.poll(input, kit)` each frame. The helper latches the spatial id on press (non-activating probe), runs Slider drag / Scroll pan while held, applies Scroll wheel from the axis-matched input delta when the pointer is over a Scroll, and activates only on `input.justReleased()` when the release is still on that same id and the gesture was not pan-suppressed. Drag-off (release on a different target) and pan past `UiPointers.PAN_THRESHOLD` cancel activate. Hover / held press without release never activates.

`hit(x, y)` remains the spatial primitive: top-most target, focuses focusables, and `activated()` is true for enabled activatable leaves under the point (useful for hover tests and focus accept). Prefer `UiPointers.poll` for pointer clicks so held touch does not multi-fire. Inside a Scroll, hit is clipped to the viewport (see [Scroll honesty](#scroll-honesty)).

Fake two-frame click ritual:

```java
input.tap(x, y);
game.update(dt);          // latch / pan start — no activate
input.beginFrame();
input.release();          // or move off then release to cancel
game.update(dt);          // same-target → activated UiHit
```

### Modal dialog

`modalOverlay(id).add(body)` hosts ordinary children inside the dialog. A full-viewport scrim covers the underlay. Hits stop at the dialog; underlay clicks do not activate menu controls. Tab stays inside. `dismissOnCancel` defaults to true: Escape, Android Back, and pad B dismiss. Authors may opt out with `dismissOnCancel(false)`. `kit.update` consumes `ui_cancel` for that dismiss and returns a hit for the modal id. `dismissKey(id, key)` still stores an opaque localization key; `refreshLocalized` updates the dismiss label in place. A second Modal throws. Nesting a Modal throws. Shell Settings lives inside `settings-modal`; locale is a body control, not the dismiss button — see [`samples/shell`](../../samples/shell/).

### Dropdown and List

`dropdown(id).item("easy", "Easy").item("hard", "Hard").selected("easy")` lays out a closed field that shows the selected label. Opening (pointer hit or accept on the focused field) pushes a light overlay on the same stack as the modal. Pick writes `selectedId` and closes the popup. An empty dropdown still lays out and opens an empty popup. Cancel or an outside click closes the popup; popup hits do not reach the underlay. A dropdown inside Settings nests: the first cancel pops only the popup, the second cancel pops the modal. Item ids join the session-wide unique id set; duplicates throw. Fake records `DRAW_DROPDOWN`.

`list(id)` is vertical and single-select. `followFocus` defaults to true: focusing an item below the fold scrolls it into the list viewport. Fake records `DRAW_LIST`.

### Tabs

`tabs(id).tab("audio", "Audio").page("audio", audioPage).tab("video", "Video").page("video", videoPage)` lays out a tab bar and one page. The first tab is selected. Inactive pages are `visible(false)`: they are not laid out, hit, drawn, or focused. Selecting another tab hides the previous page and shows the new one without `clear()`. Focus is not left on a control from the hidden page. Tab ids join the session-wide unique id set; duplicates throw. A foreign page node throws and leaves the tree unchanged. Tabs with one page still lay out. Fake records `DRAW_TABS`.

### Tooltip

Every `UiNode` can publish `tooltip(text)` or `tooltipKey(key)`. Literal `tooltip` detaches the key. `refreshLocalized` re-resolves key-bound tooltips in place.

On desktop and Chromium, resting the pointer on a control for **400 ms** shows the bubble. Hover tracking runs in `kit.update` and, when Input is bound, again at draw so helper loops still see hover. Focusing a control with a tooltip shows the same hint on every host, including Android. Android often has no pointer hover; the focused tooltip is the hint path.

The bubble is not a hit target. A pointer on the bubble still hits the control underneath or empty space, never a tooltip id activate. Fake records `DRAW_TOOLTIP` with the owning control id.

### Accessible names and mutable text

Every `UiNode` can publish `accessibleName(text)` or `accessibleNameKey(key)`. `accessibleName()` reads the published string. Empty or `null` override uses the derived default from visible text (label text, selected dropdown/tab/list item, or field value / placeholder). Literal `accessibleName` detaches the key. `refreshLocalized` re-resolves key-bound names in place. These strings exist for tests and a later host bridge. This slice does not ship an OS accessibility bridge.

`Label.text` / `textKey`, `Button.label` / `labelKey`, and the matching CheckBox and Radio setters change text without rebuilding the tree. `Panel.label` remains the factory for a nested HUD or card label. A root undocked Panel still keeps the HUD band.

### Overlay / viewport

Sharp shell UI draws from `WorldsmithsGame.renderOverlay()` with `setViewport(graphicsWidth, graphicsHeight, graphics.safeInsets(), graphics.density())` — **window / display size**, not FIT logical world size, host insets rather than a sample heuristic, and density as `uiScale`. [`samples/net`](../../samples/net/) keeps documented `uiScale ≈ width/360`. With stock tint on, UiKit in `render()` is tinted; use overlay. See [Pipeline](pipeline.md), [Graphics](graphics.md), and [Viewport](viewport.md).

## Coordinates: hit vs draw

- **Layout and `UiBounds`** — logical **top-left** origin, **Y down** (same as [`Input`](input.md) pointer: pass `input().getX()` / `getY()` directly to `hit`).
- **Draw** — one **Y-flip** inside the kit so `Draw2D` rects and `Font.drawString` land in backend ortho (typically bottom-left). Authors do not flip coordinates themselves.
- **Min hit** — interactive targets expand to at least **48×48 × uiScale** logical px before `contains` (Labels are not expanded).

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
      services.graphics().safeInsets(),
      services.graphics().density());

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
  kit.setViewport(w, h, services.graphics().safeInsets(), services.graphics().density());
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
kit.setViewport(w, h, services.graphics().safeInsets(), services.graphics().density());
VBox menu = kit.vbox("menu");
Button play = kit.button("play", "Play");
menu.add(play);
kit.focusScope().add(play);
ModalOverlay modal = kit.modalOverlay("settings");
VBox body = kit.vbox("settings-rows");
body.add(kit.toggle("music"));
modal.add(body);
kit.layout(); // collects the focus ring; Tab stays in the dialog
```

## Tests

`FakeEngineServices.uiKit()` returns a recording `FakeUiKit`. Inspect `commands()` for leaf `Kind` values:

`CREATE`, `LAYOUT`, `HIT`, `FOCUS`, `ACTIVATE`, `VALUE`, `DISPOSE`, and draw markers `DRAW_BUTTON`, `DRAW_LABEL`, `DRAW_PANEL`, `DRAW_MODAL`, `DRAW_TOGGLE`, `DRAW_SLIDER`, `DRAW_PROGRESS`, `DRAW_IMAGE`, `DRAW_COLOR_RECT`, `DRAW_CHECKBOX`, `DRAW_RADIO`, `DRAW_SCROLL`, `DRAW_DROPDOWN`, `DRAW_LIST`, `DRAW_TABS`, `DRAW_TOOLTIP` (each carries `id` and, on `CREATE`, `leafType` including `VBOX` / `HBOX` / `GRID` / `PANEL` / `IMAGE` / `COLOR_RECT` / `SPACER` / `TOGGLE` / `SLIDER` / `PROGRESS` / `CHECKBOX` / `RADIO` / `RADIO_GROUP` / `SCROLL` / `DROPDOWN` / `LIST` / `TABS`). Existing Fake kinds stay frozen; new leaves add new `DRAW_*` values. ProgressBar / CheckBox / Radio / Image / ColorRect must not rely on a `DRAW_BUTTON` fallback. Seed Image, Button icon, and Panel skin paths with `textures().putTexture` (include width/height when proving nine-slice) before `layout()` / `draw()`. Dual-depth Panel skin: assert `DRAW_PANEL` on FakeUiKit and `TEXTURED_REGION` patches on FakeDraw2D.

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

Composition E2E: `./gradlew -p samples/shell :game:test`. TextField gallery: `./gradlew -p samples/uikit-text :game:test`.
