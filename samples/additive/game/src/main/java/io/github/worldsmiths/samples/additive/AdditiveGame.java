package io.github.worldsmiths.samples.additive;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.PackedScene;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneInstance;
import io.github.worldsmiths.core.WorldsmithsGame;

/**
 * Additive scenes sample: base → chunk → pack+instance ×2 → thin overlay → selective unload →
 * cascade replace. SPACE / ENTER / touch advances one hop per rising edge. Game sources stay free
 * of LibGDX types.
 */
public final class AdditiveGame implements WorldsmithsGame {

    static final String BASE_PATH = "scenes/base.json";
    static final String CHUNK_PATH = "scenes/chunk.json";
    static final String PREFAB_PATH = "scenes/prefab.json";
    static final String OVERLAY_PATH = "scenes/overlay.json";
    static final String NEXT_PATH = "scenes/next.json";

    private enum Hop {
        ADD_CHUNK,
        PACK_INSTANCE,
        ADD_OVERLAY,
        SELECTIVE_UNLOAD,
        CASCADE_REPLACE,
        DONE
    }

    private EngineServices services;
    private boolean advanceHeld;
    private Hop hop = Hop.ADD_CHUNK;

    private Scene base;
    private SceneInstance chunk;
    private SceneInstance instanceA;
    private SceneInstance instanceB;
    private SceneInstance overlay;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;
        services.scenes().load(BASE_PATH);
        base = services.scenes().current();
        services.graphics().setTitle("Additive");
        services.log().info("Additive: base (blue) — SPACE/ENTER add chunk");
    }

    @Override
    public void update(float delta) {
        if (services == null) {
            return;
        }
        boolean wantAdvance = wantsAdvance(services.input());
        if (wantAdvance && !advanceHeld) {
            hopForward();
        }
        advanceHeld = wantAdvance;
    }

    @Override
    public void render() {
        // Retained scene is drawn by the backend SceneShapeRenderer.
    }

    private void hopForward() {
        switch (hop) {
            case ADD_CHUNK:
                chunk = services.scenes().add(CHUNK_PATH);
                services.log().info("Additive: chunk (teal) — SPACE pack+instance");
                hop = Hop.PACK_INSTANCE;
                break;
            case PACK_INSTANCE:
                {
                    PackedScene packed = services.scenes().pack(PREFAB_PATH);
                    Node spawn = findNamed(base, "spawn");
                    if (spawn == null) {
                        services.log().warn("Additive", "missing spawn node on base");
                        hop = Hop.DONE;
                        break;
                    }
                    instanceA = services.scenes().instance(packed, spawn);
                    instanceB = services.scenes().instance(packed, spawn);
                    services.log().info("Additive: prefabs (magenta) — SPACE thin overlay");
                    hop = Hop.ADD_OVERLAY;
                    break;
                }
            case ADD_OVERLAY:
                overlay = services.scenes().add(OVERLAY_PATH);
                services.log().info("Additive: overlay (yellow) — SPACE selective unload");
                hop = Hop.SELECTIVE_UNLOAD;
                break;
            case SELECTIVE_UNLOAD:
                disposeQuiet(overlay);
                overlay = null;
                disposeQuiet(instanceA);
                instanceA = null;
                disposeQuiet(instanceB);
                instanceB = null;
                disposeQuiet(chunk);
                chunk = null;
                services.log().info("Additive: base alone again — SPACE cascade replace");
                hop = Hop.CASCADE_REPLACE;
                break;
            case CASCADE_REPLACE:
                services.scenes().load(NEXT_PATH);
                base = null;
                services.log().info("Additive: next (orange) — end of hops");
                hop = Hop.DONE;
                break;
            case DONE:
            default:
                break;
        }
    }

    private static void disposeQuiet(SceneInstance handle) {
        if (handle != null) {
            handle.dispose();
        }
    }

    private static Node findNamed(Scene scene, String name) {
        if (scene == null) {
            return null;
        }
        for (Node node : scene.nodes) {
            if (name.equals(node.name)) {
                return node;
            }
        }
        return null;
    }

    private static boolean wantsAdvance(Input input) {
        return input.isKeyDown(Key.SPACE)
                || input.isKeyDown(Key.ENTER)
                || input.justTouched();
    }
}
