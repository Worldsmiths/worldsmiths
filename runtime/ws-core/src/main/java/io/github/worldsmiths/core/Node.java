package io.github.worldsmiths.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Author-facing scene graph node: named container for components and child nodes.
 */
public final class Node {

    public String name;
    public final List<Object> components = new ArrayList<Object>();
    public final List<Node> children = new ArrayList<Node>();

    public Node() {}

    public Node(String name) {
        this.name = name;
    }

    public Node add(Object component) {
        components.add(component);
        return this;
    }

    public Node addChild(Node child) {
        children.add(child);
        return this;
    }

    /**
     * Finds the first node whose name equals {@code name}, matching this node before descendants in
     * preorder. Hidden nodes still match. Returns {@code null} on a miss or when {@code name} is
     * {@code null}.
     */
    public Node find(String name) {
        if (name == null) {
            return null;
        }
        if (name.equals(this.name)) {
            return this;
        }
        for (Node child : children) {
            Node found = child.find(name);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Class<T> type) {
        for (Object component : components) {
            if (component.getClass() == type) {
                return (T) component;
            }
        }
        return null;
    }
}
