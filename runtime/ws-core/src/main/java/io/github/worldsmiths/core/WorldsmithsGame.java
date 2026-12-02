package io.github.worldsmiths.core;

/**
 * Public contract for a Worldsmiths {@code gameClass}. Game modules implement this interface;
 * backends drive the lifecycle without exposing platform types to game code.
 *
 * <p>Games receive {@link #create(EngineServices)} / {@link #update(float)} / {@link #render()} /
 * {@link #renderOverlay()} for setup and per-frame logic. The first scene is established inside
 * {@link #create(EngineServices)} via {@link EngineServices#scenes()} ({@code load} or {@code
 * switchTo}).
 *
 * <p>Frame contract (bag {@code pipeline().runFrame}): update → physics → particles → world ({@link
 * #render()} + retained scene) → optional stock post → overlay ({@link #renderOverlay()} +
 * AFTER_POST hooks). Footgun: with stock tint enabled, UI drawn in {@link #render()} is tinted —
 * sharp HUD / UiKit must use {@link #renderOverlay()}.
 */
public interface WorldsmithsGame {

    /**
     * Called once when the application is ready. Games load or switch to their first scene through
     * {@code services.scenes()} during this call.
     *
     * @param services non-null engine services bag (backends assemble real impls; tests pass
     *     {@link FakeEngineServices})
     */
    void create(EngineServices services);

    /**
     * Called each frame before {@link #render()}.
     *
     * @param delta time since the previous update, in seconds
     */
    void update(float delta);

    /**
     * World pass: author-owned draw that should receive stock post (3D / Draw2D world content).
     * Retained scene is drawn by the engine after this during the same world pass. Overlays / HUD
     * belong in {@link #renderOverlay()}.
     */
    void render();

    /**
     * Overlay pass after stock post (HUD / UiKit / sharp UI). Default no-op. Invoked by {@code
     * pipeline().runFrame} after the post slot.
     */
    default void renderOverlay() {}

    /**
     * Window size change after the host applied viewport policy. {@code width}/{@code height} are
     * the <strong>window</strong> dimensions (same ints the platform resize delivered), not the
     * EXTEND-grown world size — read {@code services.viewport().logicalWidth()}/{@code
     * logicalHeight()} when updating cameras under EXTEND. Default no-op. Backends invoke this via
     * the shared resize helper with positive width/height only; authors typically update cameras /
     * UiKit here.
     */
    default void resize(int width, int height) {}

    /**
     * Releases <strong>author-owned</strong> GPU / native resources (Models, ModelBatch, emitters,
     * etc.). The host calls this at most once per host lifetime on shutdown; write normal teardown
     * (null-out hygiene), not required idempotency.
     *
     * <p>Do <strong>not</strong> call {@code services.draw2d().dispose()} for the bag instance — the
     * host frees bag {@link Draw2D} after this returns. Default is empty; samples that allocate
     * Models / emitters override and free them here.
     */
    default void dispose() {}

    /**
     * Called once when the host enters the OS-paused state. Default no-op. Override to react
     * (e.g. stop sounds); the host freezes the frame path regardless.
     */
    default void pause() {}

    /**
     * Called once when the host leaves the OS-paused state. Default no-op. Override to restore
     * author-side state after pause.
     */
    default void resume() {}
}
