package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

class SceneWalkTest {

    @Test
    void texturedSpriteYieldsCommandWithTextureKeyAndTint() {
        Sprite sprite = new Sprite("hero.png");
        sprite.r = 0.2f;
        sprite.g = 0.4f;
        sprite.b = 0.6f;
        sprite.a = 0.8f;

        Scene scene = new Scene("test");
        scene.add(new Node("head").add(new Transform2D(3f, 5f)).add(sprite));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        RectDraw draw = draws.get(0);
        assertEquals("hero.png", draw.textureKey);
        assertEquals(3f * SceneWalk.CELL_SIZE, draw.x, 0.001f);
        assertEquals(5f * SceneWalk.CELL_SIZE, draw.y, 0.001f);
        assertEquals(SceneWalk.CELL_SIZE, draw.width, 0.001f);
        assertEquals(SceneWalk.CELL_SIZE, draw.height, 0.001f);
        assertEquals(0.2f, draw.r, 0.001f);
        assertEquals(0.4f, draw.g, 0.001f);
        assertEquals(0.6f, draw.b, 0.001f);
        assertEquals(0.8f, draw.a, 0.001f);
    }

    @Test
    void nullTextureYieldsNullKeyAndRgbaRect() {
        Sprite sprite = new Sprite(null);
        sprite.r = 0.1f;
        sprite.g = 0.3f;
        sprite.b = 0.5f;
        sprite.a = 0.7f;

        Scene scene = new Scene("test");
        scene.add(new Node("plain").add(new Transform2D(1f, 2f)).add(sprite));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        RectDraw draw = draws.get(0);
        assertNull(draw.textureKey);
        assertEquals(1f * SceneWalk.CELL_SIZE, draw.x, 0.001f);
        assertEquals(2f * SceneWalk.CELL_SIZE, draw.y, 0.001f);
        assertEquals(0.1f, draw.r, 0.001f);
        assertEquals(0.3f, draw.g, 0.001f);
        assertEquals(0.5f, draw.b, 0.001f);
        assertEquals(0.7f, draw.a, 0.001f);
    }

    @Test
    void blankTextureYieldsNullKey() {
        Sprite empty = new Sprite("");
        Sprite whitespace = new Sprite("   ");

        Scene scene = new Scene("test");
        scene.add(new Node("empty").add(new Transform2D(0f, 0f)).add(empty));
        scene.add(new Node("ws").add(new Transform2D(1f, 0f)).add(whitespace));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(2, draws.size());
        assertNull(draws.get(0).textureKey);
        assertNull(draws.get(1).textureKey);
    }

    @Test
    void skipsInvisibleSprites() {
        Sprite hidden = new Sprite("hidden.png");
        hidden.visible = false;

        Scene scene = new Scene("test");
        scene.add(new Node("ghost").add(new Transform2D(1f, 1f)).add(hidden));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(0, draws.size());
    }

    @Test
    void hiddenParentTransformEmitsNoChildDraws() {
        Transform2D parentTx = new Transform2D(1f, 0f);
        parentTx.visible = false;
        Sprite parentSprite = new Sprite("parent.png");
        Sprite childSprite = new Sprite("child.png");

        Node root =
                new Node("root")
                        .add(parentTx)
                        .add(parentSprite)
                        .addChild(new Node("child").add(new Transform2D(2f, 0f)).add(childSprite));
        Scene scene = new Scene("test").add(root);

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(0, draws.size());
    }

    @Test
    void spriteHideSkipsOnlyThatSprite() {
        Sprite parentSprite = new Sprite("parent.png");
        parentSprite.visible = false;
        Sprite childSprite = new Sprite("child.png");

        Node root =
                new Node("root")
                        .add(new Transform2D(1f, 0f))
                        .add(parentSprite)
                        .addChild(new Node("child").add(new Transform2D(2f, 0f)).add(childSprite));
        Scene scene = new Scene("test").add(root);

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        assertEquals("child.png", draws.get(0).textureKey);
        assertEquals(96f, draws.get(0).x, 0.001f);
    }

    @Test
    void missingParentTransformIsIdentity() {
        Sprite childSprite = new Sprite("child.png");
        Node root =
                new Node("root")
                        .addChild(new Node("child").add(new Transform2D(2f, 0f)).add(childSprite));
        Scene scene = new Scene("test").add(root);

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        assertEquals(2f * SceneWalk.CELL_SIZE, draws.get(0).x, 0.001f);
        assertEquals(0f, draws.get(0).y, 0.001f);
    }

    @Test
    void parentRotationNinetyComposesChildWorldPose() {
        Transform2D parentTx = new Transform2D(0f, 0f);
        parentTx.rotation = 90f;
        Sprite childSprite = new Sprite("child.png");
        Transform2D childTx = new Transform2D(2f, 0f);

        Node root =
                new Node("root")
                        .add(parentTx)
                        .addChild(new Node("child").add(childTx).add(childSprite));
        Scene scene = new Scene("test").add(root);

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        assertEquals(0f, draws.get(0).x, 0.001f);
        assertEquals(2f * SceneWalk.CELL_SIZE, draws.get(0).y, 0.001f);
        assertEquals(90f, draws.get(0).rotation, 0.001f);
    }

    @Test
    void parentScaleTwoComposesChildWorldPoseAndDest() {
        Transform2D parentTx = new Transform2D(0f, 0f);
        parentTx.scaleX = 2f;
        parentTx.scaleY = 2f;
        Sprite childSprite = new Sprite("child.png");
        Transform2D childTx = new Transform2D(1f, 0f);

        Node root =
                new Node("root")
                        .add(parentTx)
                        .addChild(new Node("child").add(childTx).add(childSprite));
        Scene scene = new Scene("test").add(root);

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        assertEquals(2f * SceneWalk.CELL_SIZE, draws.get(0).x, 0.001f);
        assertEquals(2f * SceneWalk.CELL_SIZE, draws.get(0).width, 0.001f);
        assertEquals(2f * SceneWalk.CELL_SIZE, draws.get(0).height, 0.001f);
    }

    @Test
    void graftWrapperWithoutTransformKeepsSpawnPose() {
        Sprite bodySprite = new Sprite("body.png");
        Node wrapper =
                new Node("wrapper")
                        .addChild(new Node("body").add(new Transform2D(0f, 0f)).add(bodySprite));
        Node spawn = new Node("spawn").add(new Transform2D(1f, 0.5f)).addChild(wrapper);
        Scene scene = new Scene("test").add(spawn);

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        assertEquals(1f * SceneWalk.CELL_SIZE, draws.get(0).x, 0.001f);
        assertEquals(0.5f * SceneWalk.CELL_SIZE, draws.get(0).y, 0.001f);
    }

    @Test
    void skipsNodesMissingSpriteOrTransform() {
        Scene scene = new Scene("test");
        scene.add(new Node("no-sprite").add(new Transform2D(0f, 0f)));
        scene.add(new Node("no-transform").add(new Sprite("only.png")));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(0, draws.size());
    }

    @Test
    void walksChildrenInTreeOrder() {
        Sprite rootSprite = new Sprite("root.png");
        rootSprite.r = 1f;
        Sprite childSprite = new Sprite("child.png");
        childSprite.r = 0.5f;

        Node root =
                new Node("root")
                        .add(new Transform2D(1f, 0f))
                        .add(rootSprite)
                        .addChild(new Node("child").add(new Transform2D(2f, 0f)).add(childSprite));
        Scene scene = new Scene("test").add(root);

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(2, draws.size());
        assertEquals("root.png", draws.get(0).textureKey);
        assertEquals(1f * SceneWalk.CELL_SIZE, draws.get(0).x, 0.001f);
        assertEquals(1f, draws.get(0).r, 0.001f);
        assertEquals("child.png", draws.get(1).textureKey);
        assertEquals(96f, draws.get(1).x, 0.001f);
        assertEquals(3f * SceneWalk.CELL_SIZE, draws.get(1).x, 0.001f);
        assertEquals(0.5f, draws.get(1).r, 0.001f);
    }

    @Test
    void emptySceneYieldsEmptyList() {
        Scene scene = new Scene("empty");

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(0, draws.size());
    }

    @Test
    void omittedSpriteSizeDrawsOneCell() {
        Sprite sprite = new Sprite("cell.png");

        Scene scene = new Scene("test");
        scene.add(new Node("cell").add(new Transform2D(0f, 0f)).add(sprite));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        assertEquals(SceneWalk.CELL_SIZE, draws.get(0).width, 0.001f);
        assertEquals(SceneWalk.CELL_SIZE, draws.get(0).height, 0.001f);
    }

    @Test
    void omittedZeroAndNegativeSizeDrawOneCell() {
        Sprite zero = new Sprite("zero.png");
        zero.width = 0f;
        zero.height = 0f;
        Sprite negative = new Sprite("neg.png");
        negative.width = -2f;
        negative.height = -1f;

        Scene scene = new Scene("test");
        scene.add(new Node("zero").add(new Transform2D(0f, 0f)).add(zero));
        scene.add(new Node("neg").add(new Transform2D(1f, 0f)).add(negative));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(2, draws.size());
        assertEquals(SceneWalk.CELL_SIZE, draws.get(0).width, 0.001f);
        assertEquals(SceneWalk.CELL_SIZE, draws.get(0).height, 0.001f);
        assertEquals(SceneWalk.CELL_SIZE, draws.get(1).width, 0.001f);
        assertEquals(SceneWalk.CELL_SIZE, draws.get(1).height, 0.001f);
    }

    @Test
    void defaultOriginIsBottomLeftZero() {
        Sprite sprite = new Sprite("hero.png");
        Scene scene = new Scene("test");
        scene.add(new Node("hero").add(new Transform2D(2f, 3f)).add(sprite));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        assertEquals(0f, draws.get(0).originX, 0.001f);
        assertEquals(0f, draws.get(0).originY, 0.001f);
        assertEquals(2f * SceneWalk.CELL_SIZE, draws.get(0).x, 0.001f);
        assertEquals(3f * SceneWalk.CELL_SIZE, draws.get(0).y, 0.001f);
    }

    @Test
    void equalLayersKeepTreeOrder() {
        Sprite first = new Sprite("first.png");
        first.layer = 1;
        Sprite second = new Sprite("second.png");
        second.layer = 1;

        Scene scene = new Scene("test");
        scene.add(new Node("first").add(new Transform2D(0f, 0f)).add(first));
        scene.add(new Node("second").add(new Transform2D(1f, 0f)).add(second));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(2, draws.size());
        assertEquals("first.png", draws.get(0).textureKey);
        assertEquals("second.png", draws.get(1).textureKey);
    }

    @Test
    void bannerScaleTwoByPointFourChangesDestSize() {
        Transform2D transform = new Transform2D(0f, 1.5f);
        transform.scaleX = 2.0f;
        transform.scaleY = 0.4f;
        Sprite sprite = new Sprite(null);

        Scene scene = new Scene("test");
        scene.add(new Node("banner").add(transform).add(sprite));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        assertEquals(2.0f * SceneWalk.CELL_SIZE, draws.get(0).width, 0.001f);
        assertEquals(0.4f * SceneWalk.CELL_SIZE, draws.get(0).height, 0.001f);
    }

    @Test
    void scaleHalfDrawsHalfCellDest() {
        Transform2D transform = new Transform2D(0f, 0f);
        transform.scaleX = 0.5f;
        transform.scaleY = 0.5f;
        Sprite sprite = new Sprite(null);

        Scene scene = new Scene("test");
        scene.add(new Node("prefab").add(transform).add(sprite));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        assertEquals(0.5f * SceneWalk.CELL_SIZE, draws.get(0).width, 0.001f);
        assertEquals(0.5f * SceneWalk.CELL_SIZE, draws.get(0).height, 0.001f);
    }

    @Test
    void higherLayerDrawsAfterLowerNeighbor() {
        Sprite lower = new Sprite("low.png");
        lower.layer = 0;
        Sprite higher = new Sprite("high.png");
        higher.layer = 2;

        Scene scene = new Scene("test");
        scene.add(new Node("high").add(new Transform2D(1f, 0f)).add(higher));
        scene.add(new Node("low").add(new Transform2D(0f, 0f)).add(lower));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(2, draws.size());
        assertEquals("low.png", draws.get(0).textureKey);
        assertEquals("high.png", draws.get(1).textureKey);
    }

    @Test
    void rotationNinetyUsesDegreesOnDrawCommand() {
        Transform2D transform = new Transform2D(2f, 3f);
        transform.rotation = 90f;
        Sprite sprite = new Sprite("hero.png");

        Scene scene = new Scene("test");
        scene.add(new Node("hero").add(transform).add(sprite));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        assertEquals(90f, draws.get(0).rotation, 0.001f);
    }

    @Test
    void spriteWidthTwoDrawsTwoCellsWide() {
        Sprite sprite = new Sprite("wide.png");
        sprite.width = 2f;

        Scene scene = new Scene("test");
        scene.add(new Node("wide").add(new Transform2D(0f, 0f)).add(sprite));

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);

        assertEquals(1, draws.size());
        assertEquals(2f * SceneWalk.CELL_SIZE, draws.get(0).width, 0.001f);
        assertEquals(SceneWalk.CELL_SIZE, draws.get(0).height, 0.001f);
    }

    @Test
    void cellSizeIsThirtyTwoPixels() {
        assertEquals(32f, SceneWalk.CELL_SIZE, 0.001f);
    }
}
