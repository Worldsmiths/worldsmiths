package io.github.worldsmiths.core;

/**
 * Mutable {@link Input} for headless tests. Starts with no keys down and pointer at origin.
 *
 * <p>One-frame bits ({@link #justTouched()}, {@link #justReleased()}, scroll, delta) clear on
 * {@link #beginFrame()}. Prefer {@link #tap}, {@link #release}, {@link #scroll}, and {@link
 * #moveBy} for seeding; sticky setters remain as an escape hatch (including Actions-only device
 * paths that must not dual-seed PRIMARY).
 */
public final class FakeInput implements Input {
    private final DeviceState devices;
    private boolean touched;
    private boolean justTouched;
    private boolean justReleased;
    private int x;
    private int y;
    private float scrollX;
    private float scrollY;
    private int deltaX;
    private int deltaY;

    public FakeInput() {
        this(new DeviceState());
    }

    public FakeInput(DeviceState devices) {
        if (devices == null) {
            throw new EngineException("DeviceState must not be null");
        }
        this.devices = devices;
    }

    @Override
    public boolean isKeyDown(Key key) {
        return devices.isKeyDown(key);
    }

    @Override
    public boolean isTouched() {
        return touched;
    }

    @Override
    public boolean justTouched() {
        return justTouched;
    }

    @Override
    public boolean justReleased() {
        return justReleased;
    }

    @Override
    public int getX() {
        return x;
    }

    @Override
    public int getY() {
        return y;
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

    /**
     * Clears one-frame edges and per-frame scroll/delta. Held touch and pointer position stay.
     * Call between author frames so Fake lifetime matches bag {@code beginFrame}.
     */
    public void beginFrame() {
        justTouched = false;
        justReleased = false;
        scrollX = 0f;
        scrollY = 0f;
        deltaX = 0;
        deltaY = 0;
    }

    /**
     * Seeds a primary press at {@code (x, y)} for this frame: held + {@code justTouched}, and
     * dual-seeds Actions {@link PointerButton#PRIMARY}.
     */
    public void tap(int x, int y) {
        tap(x, y, true);
    }

    /**
     * Like {@link #tap(int, int)} with an escape hatch: pass {@code false} to leave Actions PRIMARY
     * alone (Actions-only / independence tests).
     */
    public void tap(int x, int y, boolean seedPrimary) {
        this.x = x;
        this.y = y;
        touched = true;
        justTouched = true;
        justReleased = false;
        if (seedPrimary) {
            devices.setPointerButtonDown(PointerButton.PRIMARY, true);
        }
    }

    /**
     * Seeds a primary release for this frame: held off + {@code justReleased}, and dual-clears
     * Actions {@link PointerButton#PRIMARY}.
     */
    public void release() {
        release(true);
    }

    /**
     * Like {@link #release()} with an escape hatch: pass {@code false} to leave Actions PRIMARY
     * alone.
     */
    public void release(boolean seedPrimary) {
        touched = false;
        justTouched = false;
        justReleased = true;
        if (seedPrimary) {
            devices.setPointerButtonDown(PointerButton.PRIMARY, false);
        }
    }

    /** Seeds wheel scroll for this frame (cleared by the next {@link #beginFrame()}). */
    public void scroll(float amountX, float amountY) {
        scrollX = amountX;
        scrollY = amountY;
    }

    /**
     * Seeds pointer motion for this frame and advances {@link #getX()}/{@link #getY()} by the same
     * deltas. Cleared by the next {@link #beginFrame()}.
     */
    public void moveBy(int dx, int dy) {
        deltaX = dx;
        deltaY = dy;
        x += dx;
        y += dy;
    }

    public void setKeyDown(Key key, boolean isDown) {
        devices.setKeyDown(key, isDown);
    }

    public void setTouched(boolean touched) {
        this.touched = touched;
    }

    public void setJustTouched(boolean justTouched) {
        this.justTouched = justTouched;
    }

    public void setJustReleased(boolean justReleased) {
        this.justReleased = justReleased;
    }

    public void setPointer(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void setScroll(float scrollX, float scrollY) {
        this.scrollX = scrollX;
        this.scrollY = scrollY;
    }

    public void setDelta(int deltaX, int deltaY) {
        this.deltaX = deltaX;
        this.deltaY = deltaY;
    }
}
