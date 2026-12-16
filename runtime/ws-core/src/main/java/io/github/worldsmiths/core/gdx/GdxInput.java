package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import io.github.worldsmiths.core.DeviceState;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.Key;

/**
 * GDX-backed {@link Input}. Keys read from the shared {@link DeviceState} filled each frame by
 * {@link GdxActionDevices#sync()} (same port as Actions). Pointer coords / touch edges stay on
 * {@code Gdx.input}. Frame edges (release, scroll, delta) publish via {@link #beginFrame()} from
 * {@link GdxEngineServices#pumpAssets}. Not part of the author-facing API — backends assemble this.
 */
final class GdxInput implements Input {
    private final DeviceState devices;
    private final PointerEdgeAccumulator edges;
    private final TextEdgeAccumulator textEdges;
    private final boolean textSinkPresent;
    private boolean prevPrimaryHeld;
    private boolean justReleased;
    private float scrollX;
    private float scrollY;
    private int deltaX;
    private int deltaY;
    private CharSequence frameChars = "";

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
        if (devices == null) {
            throw new IllegalArgumentException("DeviceState must not be null");
        }
        if (edges == null) {
            throw new IllegalArgumentException("PointerEdgeAccumulator must not be null");
        }
        if (textEdges == null) {
            throw new IllegalArgumentException("TextEdgeAccumulator must not be null");
        }
        this.devices = devices;
        this.edges = edges;
        this.textEdges = textEdges;
        this.textSinkPresent = textSinkPresent;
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
        edges.orPrimaryUp(pollFall);
        justReleased = edges.consumePrimaryUp();
        prevPrimaryHeld = primaryHeld;

        deltaX = frameDeltaX;
        deltaY = frameDeltaY;
        frameChars = textEdges.consume();
    }

    @Override
    public boolean isKeyDown(Key key) {
        return devices.isKeyDown(key);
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
    public void requestTextFocus() {
        if (!textSinkPresent) {
            throw new EngineException("Text input sink is not installed");
        }
    }

    @Override
    public void releaseTextFocus() {
        // Host OSK hide lands in a later task; seat is a no-op when sink is present.
    }
}
