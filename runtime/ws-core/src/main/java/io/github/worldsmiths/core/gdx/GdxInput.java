package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Application.ApplicationType;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import io.github.worldsmiths.core.DeviceState;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.Key;

/**
 * GDX-backed {@link Input}. Keys read from the shared {@link DeviceState} filled each frame by
 * {@link GdxActionDevices#sync()} (same port as Actions). Pointer coords / touch edges stay on
 * {@code Gdx.input}. Frame edges (release, scroll, delta, chars, BACKSPACE just-pressed from the
 * text sink) publish via {@link #beginFrame()} from {@link GdxEngineServices#pumpAssets}.
 * {@link #isKeyJustPressed(Key)} ORs the sink BACKSPACE edge so TeaVM still reports the key when
 * it fires {@code keyDown} without LibGDX {@code justPressedKeys}. Not part of the author-facing
 * API — backends assemble this.
 */
final class GdxInput implements Input {
    private final DeviceState devices;
    private final PointerEdgeAccumulator edges;
    private final TextEdgeAccumulator textEdges;
    private final boolean textSinkPresent;
    private final OnscreenKeyboard onscreenKeyboard;
    private boolean prevPrimaryHeld;
    private boolean justReleased;
    private float scrollX;
    private float scrollY;
    private int deltaX;
    private int deltaY;
    private CharSequence frameChars = "";
    private boolean frameBackspaceJustPressed;
    private boolean frameDeleteJustPressed;
    private boolean frameBackspaceHeld;
    private boolean frameDeleteHeld;
    private long frameSequence;

    /** Headless / host soft-keyboard seam (Android OSK; no-op elsewhere). */
    @FunctionalInterface
    interface OnscreenKeyboard {
        void setVisible(boolean visible);
    }

    /**
     * Production host keyboard: {@code setOnscreenKeyboardVisible} on Android only; no-op when
     * {@code Gdx.app}/{@code Gdx.input} absent or not Android (desktop/web stubs).
     */
    static OnscreenKeyboard androidOnscreenKeyboard() {
        return visible -> {
            if (Gdx.app != null
                    && Gdx.app.getType() == ApplicationType.Android
                    && Gdx.input != null) {
                Gdx.input.setOnscreenKeyboardVisible(visible);
            }
        };
    }

    GdxInput(DeviceState devices) {
        this(devices, new PointerEdgeAccumulator(), new TextEdgeAccumulator(), false);
    }

    GdxInput(DeviceState devices, PointerEdgeAccumulator edges) {
        this(devices, edges, new TextEdgeAccumulator(), false);
    }

    GdxInput(
            DeviceState devices,
            PointerEdgeAccumulator edges,
            TextEdgeAccumulator textEdges,
            boolean textSinkPresent) {
        this(devices, edges, textEdges, textSinkPresent, androidOnscreenKeyboard());
    }

    GdxInput(
            DeviceState devices,
            PointerEdgeAccumulator edges,
            TextEdgeAccumulator textEdges,
            boolean textSinkPresent,
            OnscreenKeyboard onscreenKeyboard) {
        if (devices == null) {
            throw new IllegalArgumentException("DeviceState must not be null");
        }
        if (edges == null) {
            throw new IllegalArgumentException("PointerEdgeAccumulator must not be null");
        }
        if (textEdges == null) {
            throw new IllegalArgumentException("TextEdgeAccumulator must not be null");
        }
        if (onscreenKeyboard == null) {
            throw new IllegalArgumentException("OnscreenKeyboard must not be null");
        }
        this.devices = devices;
        this.edges = edges;
        this.textEdges = textEdges;
        this.textSinkPresent = textSinkPresent;
        this.onscreenKeyboard = onscreenKeyboard;
    }

    /**
     * Publishes one author frame of release / scroll / delta / chars from the accumulators and GDX
     * polls. Call once per bag frame before {@code game.update}. Missing pointer sink → Acc empty
     * → soft-zero scroll; LEFT poll fall may still set {@link #justReleased()} for mouse. Missing
     * text sink → empty {@link #chars()}; {@link #requestTextFocus()} fails closed instead.
     */
    void beginFrame() {
        beginFrame(
                Gdx.input.isButtonPressed(Buttons.LEFT),
                Gdx.input.getDeltaX(),
                Gdx.input.getDeltaY());
    }

    /**
     * Headless {@link #beginFrame()} seam: inject LEFT held + deltas without {@code Gdx.input}.
     * Production bag path samples those from GDX and delegates here.
     */
    void beginFrame(boolean primaryHeld, int frameDeltaX, int frameDeltaY) {
        scrollX = edges.consumeScrollX();
        scrollY = edges.consumeScrollY();

        boolean pollFall = prevPrimaryHeld && !primaryHeld;
        boolean primaryRise = primaryHeld && !prevPrimaryHeld;
        edges.orPrimaryUp(pollFall);
        justReleased = edges.consumePrimaryUp();
        prevPrimaryHeld = primaryHeld;

        deltaX = frameDeltaX;
        deltaY = frameDeltaY;
        frameChars = textEdges.consume();
        frameBackspaceJustPressed = textEdges.consumeBackspaceJustPressed();
        frameDeleteJustPressed = textEdges.consumeDeleteJustPressed();
        frameBackspaceHeld = textEdges.backspaceHeld();
        frameDeleteHeld = textEdges.deleteHeld();
        frameSequence++;
        if (primaryRise) {
            // TeaVM click-away can drop BACKSPACE/DELETE keyUp (pressedKeys stay unset / blur keyUp).
            textEdges.clearBackspaceHold();
            frameBackspaceHeld = false;
            frameDeleteHeld = false;
        }
    }

    /**
     * Clears a stuck BACKSPACE hold after host pause/resume. TeaVM window hide does not synthesize
     * {@code keyUp} for DEL, so a later press would otherwise never re-arm just-pressed.
     */
    void releaseBackspaceHold() {
        textEdges.clearBackspaceHold();
    }

    @Override
    public boolean isKeyDown(Key key) {
        if (key == Key.BACKSPACE && frameBackspaceHeld) {
            return true;
        }
        if (key == Key.DELETE && frameDeleteHeld) {
            return true;
        }
        if (key == Key.HOME && Gdx.input != null && Gdx.input.isKeyPressed(KeysHome.SYSTEM_HOME)) {
            return true;
        }
        return devices.isKeyDown(key);
    }

    @Override
    public boolean isKeyJustPressed(Key key) {
        if (key == Key.BACKSPACE && frameBackspaceJustPressed) {
            return true;
        }
        if (key == Key.DELETE && frameDeleteJustPressed) {
            return true;
        }
        if (key == Key.HOME
                && Gdx.input != null
                && Gdx.input.isKeyJustPressed(KeysHome.SYSTEM_HOME)) {
            return true;
        }
        int code = GdxKeys.code(key);
        return code >= 0 && Gdx.input != null && Gdx.input.isKeyJustPressed(code);
    }

    @Override
    public boolean isTouched() {
        return Gdx.input.isTouched();
    }

    @Override
    public boolean justTouched() {
        return Gdx.input.justTouched();
    }

    @Override
    public boolean justReleased() {
        return justReleased;
    }

    @Override
    public int getX() {
        return Gdx.input.getX();
    }

    @Override
    public int getY() {
        return Gdx.input.getY();
    }

    @Override
    public float getScrollX() {
        return scrollX;
    }

    @Override
    public float getScrollY() {
        return scrollY;
    }

    @Override
    public int getDeltaX() {
        return deltaX;
    }

    @Override
    public int getDeltaY() {
        return deltaY;
    }

    @Override
    public CharSequence chars() {
        return frameChars;
    }

    @Override
    public long frameSequence() {
        return frameSequence;
    }

    @Override
    public void requestTextFocus() {
        if (!textSinkPresent) {
            throw new EngineException("Text input sink is not installed");
        }
        onscreenKeyboard.setVisible(true);
    }

    @Override
    public void releaseTextFocus() {
        if (!textSinkPresent) {
            return;
        }
        onscreenKeyboard.setVisible(false);
    }
}
