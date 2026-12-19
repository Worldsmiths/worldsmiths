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
     * Sprite#width}/{@link Sprite#height} (0, omitted, or negative = one cell) times composed
     * transform scale. Rotation is composed {@link Transform2D#rotation} in degrees about {@link
     * Sprite#originX}/{@link Sprite#originY} (default bottom-left). Each command carries optional
     * {@link RectDraw#textureKey} and rgba tint. Child cells are parent-relative; dest pose uses
     * the composed ancestor TRS (translation, rotation degrees, scale). A missing parent {@link
     * Transform2D} is identity. A hidden {@link Transform2D} skips the node and its subtree. {@link
     * Sprite#visible} still skips only that sprite.
     */
    public static List<RectDraw> collectDrawCommands(Scene scene) {
        List<RectDraw> draws = new ArrayList<RectDraw>();
        if (scene == null) {
            return draws;
        }
        for (Node node : scene.nodes) {
            collectFromNode(node, Pose2D.IDENTITY, draws);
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

    /**
     * Composes {@code local} onto {@code parent}. A missing local transform leaves the parent pose
     * unchanged (identity contribution).
     */
    static Pose2D compose(Pose2D parent, Transform2D local) {
        if (local == null) {
            return parent;
        }
        float radians = (float) Math.toRadians(parent.rotation);
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        float scaledX = local.x * parent.scaleX;
        float scaledY = local.y * parent.scaleY;
        return new Pose2D(
                parent.x + scaledX * cos - scaledY * sin,
                parent.y + scaledX * sin + scaledY * cos,
                parent.rotation + local.rotation,
                parent.scaleX * local.scaleX,
                parent.scaleY * local.scaleY);
    }

    /** Non-blank texture keys are copied onto the draw command; null/blank become null. */
    private static String textureKeyOrNull(String texture) {
        if (texture == null || texture.trim().isEmpty()) {
            return null;
        }
        return texture;
    }

    private static void collectFromNode(Node node, Pose2D parent, List<RectDraw> draws) {
        Transform2D transform = node.get(Transform2D.class);
        if (transform != null && !transform.visible) {
            return;
        }
        Pose2D world = compose(parent, transform);
        Sprite sprite = node.get(Sprite.class);
        if (transform != null && sprite != null && sprite.visible) {
            String textureKey = textureKeyOrNull(sprite.texture);
            float cellWidth = cellSizeOrOne(sprite.width);
            float cellHeight = cellSizeOrOne(sprite.height);
            draws.add(
                    new RectDraw(
                            world.x * CELL_SIZE,
                            world.y * CELL_SIZE,
                            cellWidth * CELL_SIZE * world.scaleX,
                            cellHeight * CELL_SIZE * world.scaleY,
                            sprite.r,
                            sprite.g,
                            sprite.b,
                            sprite.a,
                            textureKey,
                            world.rotation,
                            sprite.originX * CELL_SIZE * world.scaleX,
                            sprite.originY * CELL_SIZE * world.scaleY,
                            sprite.layer));
        }
        for (Node child : node.children) {
            collectFromNode(child, world, draws);
        }
    }

    /** Composed 2D pose in cells / degrees / scale. Package-visible for the particle binder. */
    static final class Pose2D {
        static final Pose2D IDENTITY = new Pose2D(0f, 0f, 0f, 1f, 1f);

        final float x;
        final float y;
        final float rotation;
        final float scaleX;
        final float scaleY;

        Pose2D(float x, float y, float rotation, float scaleX, float scaleY) {
            this.x = x;
            this.y = y;
            this.rotation = rotation;
            this.scaleX = scaleX;
            this.scaleY = scaleY;
        }
    }
}
