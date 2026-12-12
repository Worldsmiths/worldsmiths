package io.github.worldsmiths.core;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Collects component identities under a leaving scene so physics/animation can dispose only
 * leaving-owned live resources without a full world clear.
 */
public final class SceneOwnedResources {

    private SceneOwnedResources() {}

    /**
     * Identity set of every {@link Transform2D}, {@link Transform3D}, and {@link Sprite} reachable
     * from {@code leaving}'s node tree. Null or empty scenes yield an empty set. Idempotent for
     * callers that pass a bad leaving identity.
     */
    public static Set<Object> collect(Scene leaving) {
        if (leaving == null) {
            return Collections.emptySet();
        }
        Set<Object> owned =
                Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        collectNodes(leaving.nodes, owned);
        return owned;
    }

    private static void collectNodes(Iterable<Node> nodes, Set<Object> owned) {
        for (Node node : nodes) {
            Transform2D t2 = node.get(Transform2D.class);
            if (t2 != null) {
                owned.add(t2);
            }
            Transform3D t3 = node.get(Transform3D.class);
            if (t3 != null) {
                owned.add(t3);
            }
            Sprite sprite = node.get(Sprite.class);
            if (sprite != null) {
                owned.add(sprite);
            }
            collectNodes(node.children, owned);
        }
    }
}
