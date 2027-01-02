package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class SceneTest {

    @Test
    void namedSceneHoldsAddedNodesInOrder() {
        Scene scene = new Scene("root");
        Node a = new Node("a");
        Node b = new Node("b");

        Scene returned = scene.add(a).add(b);

        assertSame(scene, returned);
        assertEquals("root", scene.name);
        assertEquals(Arrays.asList(a, b), scene.nodes);
    }

    @Test
    void findPlayerReturnsTheNamedNode() {
        Scene scene = new Scene("root");
        Node player = new Node("player");
        scene.add(player);

        assertSame(player, scene.find("player"));
    }

    @Test
    void findMissingNameReturnsNull() {
        Scene scene = new Scene("root");
        scene.add(new Node("player"));

        assertNull(scene.find("missing"));
    }

    @Test
    void findWalksChildrenAndReturnsNestedCoin() {
        Scene scene = new Scene("root");
        Node hero = new Node("hero");
        Node coin = new Node("coin");
        hero.addChild(coin);
        scene.add(hero);

        assertSame(coin, scene.find("coin"));
    }

    @Test
    void findDuplicateCrateReturnsFirstWalkMatch() {
        Scene scene = new Scene("root");
        Node first = new Node("crate");
        Node second = new Node("crate");
        scene.add(first).add(second);

        assertSame(first, scene.find("crate"));
    }

    @Test
    void findNullNameReturnsNull() {
        Scene scene = new Scene("root");
        scene.add(new Node(null));

        assertNull(scene.find(null));
    }

    @Test
    void findStillMatchesHiddenNodes() {
        Scene scene = new Scene("root");
        Node crate = new Node("crate");
        Transform2D pose = new Transform2D();
        pose.visible = false;
        crate.add(pose);
        scene.add(crate);

        assertSame(crate, scene.find("crate"));
    }

    @Test
    void findStillMatchesNodesUnderAHiddenParent() {
        Scene scene = new Scene("root");
        Node hero = new Node("hero");
        Transform2D pose = new Transform2D();
        pose.visible = false;
        hero.add(pose);
        Node coin = new Node("coin");
        hero.addChild(coin);
        scene.add(hero);

        assertSame(coin, scene.find("coin"));
    }
}
