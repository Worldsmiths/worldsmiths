package io.github.worldsmiths.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Author-facing root scene: a name plus an ordered list of top-level {@link Node}s.
 */
public final class Scene {

    public String name;
    public final List<Node> nodes = new ArrayList<Node>();

    public Scene() {}

    public Scene(String name) {
        this.name = name;
    }

    public Scene add(Node node) {
        nodes.add(node);
        return this;
    }

    /**
     * Finds the first node whose name equals {@code name}, walking top-level nodes then each node's
     * descendants in preorder. Hidden nodes still match. Returns {@code null} on a miss or when
     * {@code name} is {@code null}. Does not match {@link #name}.
     */
    public Node find(String name) {
        if (name == null) {
            return null;
        }
        for (Node node : nodes) {
            Node found = node.find(name);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
