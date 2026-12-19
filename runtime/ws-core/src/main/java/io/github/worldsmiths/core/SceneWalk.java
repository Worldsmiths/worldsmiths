package io.github.worldsmiths.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * GDX-free 2D scene walk: collects draw commands from visible {@link Sprite}s with {@link
 * Transform2D} cell coordinates. Non-blank {@link Sprite#texture} keys are copied onto each {@link
 * RectDraw#textureKey}; null/blank texture yields a colored-rect command ({@code textureKey}
 * null).
 */
public final class SceneWalk {

    /** Pixel size of one scene cell ({@link Transform2D} units map 1:1 to cells). */
    public static final float CELL_SIZE = 32f;

    private SceneWalk() {}

    /**
     * Collects draw commands for all visible sprites in {@code scene}. Empty or null scene yields
     * an empty list. Commands are stable-sorted by {@link Sprite#layer} then tree order. Invisible
     * sprites and nodes missing transform or sprite are skipped. Dest size honors {@link
     * Sprite#width}/{@link Sprite#height} (0, omitted, or negative = one cell) times transform
     * scale. Rotation is {@link Transform2D#rotation} in degrees about {@link Sprite#originX}/
     * {@link Sprite#originY} (default bottom-left). Each command carries optional {@link
     * RectDraw#textureKey} and rgba tint. Dest pose uses each node's local cells.
     */
    public static List<RectDraw> collectDrawCommands(Scene scene) {
        List<RectDraw> draws = new ArrayList<RectDraw>();
        if (scene == null) {
            return draws;
        }
        for (Node node : scene.nodes) {
            collectFromNode(node, draws);
        }
        sortByLayerStable(draws);
        return draws;
    }

    /**
     * Stable sort by {@link RectDraw#layer} then prior collection order. Used after concatenating
     * live roots so overlay layers win across scenes.
     */
    public static void sortByLayerStable(List<RectDraw> draws) {
        if (draws == null || draws.size() < 2) {
            return;
        }
        Collections.sort(
                draws,
                new Comparator<RectDraw>() {
                    @Override
                    public int compare(RectDraw a, RectDraw b) {
                        return Integer.compare(a.layer, b.layer);
                    }
                });
    }

    /** {@code 0}, omitted, or negative size is one cell. */
    static float cellSizeOrOne(float cells) {
        if (cells <= 0f) {
            return 1f;
        }
        return cells;
    }

    /** Non-blank texture keys are copied onto the draw command; null/blank become null. */
    private static String textureKeyOrNull(String texture) {
        if (texture == null || texture.trim().isEmpty()) {
            return null;
        }
        return texture;
    }

    private static void collectFromNode(Node node, List<RectDraw> draws) {
        Transform2D transform = node.get(Transform2D.class);
        Sprite sprite = node.get(Sprite.class);
        if (transform != null && sprite != null && sprite.visible) {
            String textureKey = textureKeyOrNull(sprite.texture);
            float cellWidth = cellSizeOrOne(sprite.width);
            float cellHeight = cellSizeOrOne(sprite.height);
            draws.add(
                    new RectDraw(
                            transform.x * CELL_SIZE,
                            transform.y * CELL_SIZE,
                            cellWidth * CELL_SIZE * transform.scaleX,
                            cellHeight * CELL_SIZE * transform.scaleY,
                            sprite.r,
                            sprite.g,
                            sprite.b,
                            sprite.a,
                            textureKey,
                            transform.rotation,
                            sprite.originX * CELL_SIZE * transform.scaleX,
                            sprite.originY * CELL_SIZE * transform.scaleY,
                            sprite.layer));
        }
        for (Node child : node.children) {
            collectFromNode(child, draws);
        }
    }
}
