package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class NodeTest {

    @Test
    void addStoresComponentRetrievableByExactClass() {
        Node node = new Node();
        MarkerComponent marker = new MarkerComponent();

        Node returned = node.add(marker);

        assertSame(node, returned);
        assertSame(marker, node.get(MarkerComponent.class));
        assertNull(node.get(OtherComponent.class));
    }

    @Test
    void addChildAppendsChildAndReturnsThis() {
        Node parent = new Node("parent");
        Node child = new Node("child");

        Node returned = parent.addChild(child);

        assertSame(parent, returned);
        assertEquals(Arrays.asList(child), parent.children);
    }

    @Test
    void findMatchesSelfBeforeChildren() {
        Node player = new Node("player");

        assertSame(player, player.find("player"));
    }

    @Test
    void findWalksDescendantsAndReturnsNestedCoin() {
        Node hero = new Node("hero");
        Node coin = new Node("coin");
        hero.addChild(coin);

        assertSame(coin, hero.find("coin"));
        assertNull(hero.find("missing"));
    }

    @Test
    void findNullNameReturnsNull() {
        Node unnamed = new Node(null);

        assertNull(unnamed.find(null));
    }

    @Test
    void findUsesExactNameMatch() {
        Node player = new Node("player");

        assertNull(player.find("Player"));
    }

    @Test
    void findDuplicateNamesReturnsFirstWalkMatch() {
        Node parent = new Node("parent");
        Node first = new Node("crate");
        Node second = new Node("crate");
        parent.addChild(first).addChild(second);

        assertSame(first, parent.find("crate"));
    }

    private static final class MarkerComponent {}

    private static final class OtherComponent {}
}
