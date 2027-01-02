package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.utils.SerializationException;
import io.github.worldsmiths.core.physics.BodyMode;
import java.util.List;
import org.junit.jupiter.api.Test;

class SceneCodecTest {

    @Test
    void multiNodeSceneRoundTripsThroughGeneratedRegistry() {
        Scene original = buildDemoScene();
        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());

        String text = codec.toJson(original);
        Scene copy = codec.fromJson(text);

        assertNotSame(original, copy);
        assertEquals("Demo", copy.name);
        assertEquals(2, copy.nodes.size());

        Node player = copy.nodes.get(0);
        assertEquals("Player", player.name);
        Transform2D t = player.get(Transform2D.class);
        assertEquals(12.5f, t.x);
        assertEquals(-3.25f, t.y);
        assertEquals(90f, t.rotation);
        assertEquals(1f, t.scaleX);
        assertEquals(1f, t.scaleY);
        assertTrue(t.visible);
        Sprite s = player.get(Sprite.class);
        assertEquals("hero.png", s.texture);
        assertEquals(2, s.layer);
        assertEquals(0.75f, s.a);
        assertTrue(s.visible);

        Node shadow = player.children.get(0);
        assertEquals("Shadow", shadow.name);
        assertFalse(shadow.get(Sprite.class).visible);
        assertEquals(-1f, shadow.get(Transform2D.class).y);

        Node ground = copy.nodes.get(1);
        assertEquals("Ground", ground.name);
        assertEquals(4f, ground.get(Transform2D.class).scaleX);
        assertEquals(1, ground.components.size());
        assertTrue(ground.get(Transform2D.class).visible);
    }

    @Test
    void transform2DVisibleRoundTripsAndOmittedKeepsTrue() {
        Transform2D hidden = new Transform2D(1f, 2f);
        hidden.visible = false;
        Scene original =
                new Scene("Visible")
                        .add(new Node("hidden").add(hidden).add(new Sprite("hero.png")));
        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());

        String text = codec.toJson(original);
        assertTrue(text.contains("\"visible\":false"), text);
        Scene copy = codec.fromJson(text);
        assertFalse(copy.nodes.get(0).get(Transform2D.class).visible);

        String omitted =
                "{\"schemaVersion\":1,\"name\":\"Omitted\",\"nodes\":[{\"name\":\"n\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":1.0,\"y\":2.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0}"
                        + "],\"children\":[]}]}";
        Scene legacy = codec.fromJson(omitted);
        assertTrue(legacy.nodes.get(0).get(Transform2D.class).visible);
    }

    @Test
    void camera2DRoundTripsAndOmittedKeepsDefaults() {
        Camera2D camera = new Camera2D();
        camera.zoom = 2f;
        camera.current = true;
        camera.visible = false;
        Scene original =
                new Scene("Cam")
                        .add(new Node("cam").add(new Transform2D(4f, 5f)).add(camera));
        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());

        String text = codec.toJson(original);
        assertTrue(text.contains("\"type\":\"Camera2D\""), text);
        Scene copy = codec.fromJson(text);
        Camera2D decoded = copy.nodes.get(0).get(Camera2D.class);
        assertEquals(2f, decoded.zoom);
        assertTrue(decoded.current);
        assertFalse(decoded.visible);

        String omitted =
                "{\"schemaVersion\":1,\"name\":\"Omitted\",\"nodes\":[{\"name\":\"n\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":1.0,\"y\":2.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                        + "{\"type\":\"Camera2D\"}"
                        + "],\"children\":[]}]}";
        Camera2D defaults = codec.fromJson(omitted).nodes.get(0).get(Camera2D.class);
        assertEquals(1f, defaults.zoom);
        assertFalse(defaults.current);
        assertTrue(defaults.visible);
    }

    @Test
    void camera3DAndSceneEnvironmentRoundTripAndOmittedKeepDefaults() {
        Camera3D camera = new Camera3D();
        camera.current = true;
        camera.fov = 40f;
        camera.near = 0.2f;
        camera.far = 80f;
        SceneEnvironment environment = new SceneEnvironment();
        environment.ambientR = 0.1f;
        environment.dirY = -0.5f;
        environment.visible = false;
        Scene original =
                new Scene("Seats")
                        .add(new Node("cam").add(new Transform3D(0f, 0.8f, 2.2f)).add(camera))
                        .add(new Node("lights").add(environment));
        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());

        String text = codec.toJson(original);
        assertTrue(text.contains("\"type\":\"Camera3D\""), text);
        assertTrue(text.contains("\"type\":\"SceneEnvironment\""), text);
        assertFalse(text.contains("\"type\":\"Environment\""), text);
        Scene copy = codec.fromJson(text);
        Camera3D decodedCam = copy.nodes.get(0).get(Camera3D.class);
        assertTrue(decodedCam.current);
        assertEquals(40f, decodedCam.fov);
        assertEquals(0.2f, decodedCam.near);
        assertEquals(80f, decodedCam.far);
        SceneEnvironment decodedEnv = copy.nodes.get(1).get(SceneEnvironment.class);
        assertEquals(0.1f, decodedEnv.ambientR);
        assertEquals(-0.5f, decodedEnv.dirY);
        assertFalse(decodedEnv.visible);

        String omitted =
                "{\"schemaVersion\":1,\"name\":\"Omitted\",\"nodes\":[{\"name\":\"n\",\"components\":["
                        + "{\"type\":\"Transform3D\"},"
                        + "{\"type\":\"Camera3D\"},"
                        + "{\"type\":\"SceneEnvironment\"}"
                        + "],\"children\":[]}]}";
        Node omittedNode = codec.fromJson(omitted).nodes.get(0);
        Camera3D camDefaults = omittedNode.get(Camera3D.class);
        assertFalse(camDefaults.current);
        assertTrue(camDefaults.visible);
        assertEquals(55f, camDefaults.fov);
        assertEquals(0.1f, camDefaults.near);
        assertEquals(100f, camDefaults.far);
        SceneEnvironment envDefaults = omittedNode.get(SceneEnvironment.class);
        assertTrue(envDefaults.visible);
        assertEquals(0.55f, envDefaults.ambientR);
        assertEquals(0.6f, envDefaults.ambientB);
        assertEquals(0.9f, envDefaults.dirR);
        assertEquals(-0.4f, envDefaults.dirX);
    }

    @Test
    void componentsAreTaggedWithRegistryTagsNotClassNames() {
        String text = SceneCodec.create(ComponentRegistries.builtins()).toJson(buildDemoScene());
        assertTrue(text.contains("\"type\":\"Transform2D\""), text);
        assertTrue(text.contains("\"type\":\"Sprite\""), text);
        assertFalse(text.contains("io.github"), text);
    }

    @Test
    void unknownComponentTagFailsWithoutClassForNameFallback() {
        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());
        String text = "{\"schemaVersion\":1,\"name\":\"x\",\"nodes\":[{\"name\":\"n\",\"components\":[{\"type\":\"java.lang.Object\"}]}]}";

        SerializationException e = assertThrows(SerializationException.class, () -> codec.fromJson(text));
        assertTrue(e.getMessage().contains("Unknown component type 'java.lang.Object'"), e.getMessage());
    }

    @Test
    void emitter2DAndEmitter3DRoundTripWithSettledFieldsThroughGeneratedRegistry() {
        Transform2D pose2d = new Transform2D(1f, 2f);
        Emitter2D emitter2d = new Emitter2D("textures/spark.png");
        emitter2d.pass = "OVERLAY";
        emitter2d.maxParticles = 64;
        emitter2d.emitting = false;
        emitter2d.visible = true;

        Transform3D pose3d = new Transform3D(3f, 4f, 5f);
        Emitter3D emitter3d = new Emitter3D("textures/spark3d.png");
        emitter3d.maxParticles = 128;
        emitter3d.emitting = true;
        emitter3d.billboard = false;
        emitter3d.visible = false;

        Scene original =
                new Scene("ParticlesDemo")
                        .add(new Node("sparks2d").add(pose2d).add(emitter2d))
                        .add(new Node("sparks3d").add(pose3d).add(emitter3d));
        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());

        String text = codec.toJson(original);
        assertTrue(text.contains("\"schemaVersion\":1"), text);
        assertTrue(text.contains("\"type\":\"Emitter2D\""), text);
        assertTrue(text.contains("\"type\":\"Emitter3D\""), text);
        assertTrue(text.contains("\"type\":\"Transform2D\""), text);
        assertTrue(text.contains("\"type\":\"Transform3D\""), text);
        assertFalse(text.contains("io.github"), text);

        Scene copy = codec.fromJson(text);
        assertNotSame(original, copy);
        assertEquals("ParticlesDemo", copy.name);
        assertEquals(2, copy.nodes.size());
        assertEquals(1, SceneCodec.SCHEMA_VERSION);

        Node sparks2d = copy.nodes.get(0);
        assertEquals("sparks2d", sparks2d.name);
        Transform2D decodedPose2d = sparks2d.get(Transform2D.class);
        assertEquals(1f, decodedPose2d.x);
        assertEquals(2f, decodedPose2d.y);
        Emitter2D decoded2d = sparks2d.get(Emitter2D.class);
        assertEquals("textures/spark.png", decoded2d.texture);
        assertEquals("OVERLAY", decoded2d.pass);
        assertEquals(64, decoded2d.maxParticles);
        assertFalse(decoded2d.emitting);
        assertTrue(decoded2d.visible);

        Node sparks3d = copy.nodes.get(1);
        assertEquals("sparks3d", sparks3d.name);
        Transform3D decodedPose3d = sparks3d.get(Transform3D.class);
        assertEquals(3f, decodedPose3d.x);
        assertEquals(4f, decodedPose3d.y);
        assertEquals(5f, decodedPose3d.z);
        Emitter3D decoded3d = sparks3d.get(Emitter3D.class);
        assertEquals("textures/spark3d.png", decoded3d.texture);
        assertEquals(128, decoded3d.maxParticles);
        assertTrue(decoded3d.emitting);
        assertFalse(decoded3d.billboard);
        assertFalse(decoded3d.visible);
    }

    @Test
    void meshInstance3DRoundTripsWithTransform3DThroughGeneratedRegistry() {
        Transform3D pose = new Transform3D(1.5f, 2.25f, -3f);
        pose.rotationY = 45f;
        pose.scale = 2f;

        MeshInstance3D mesh = new MeshInstance3D("meshes/demo.gltf");
        mesh.albedoR = 0.1f;
        mesh.albedoG = 0.2f;
        mesh.albedoB = 0.3f;
        mesh.albedoA = 0.9f;
        mesh.albedoMap = "meshes/demo_checker.png";
        mesh.emissiveR = 0.4f;
        mesh.emissiveG = 0.5f;
        mesh.emissiveB = 0.6f;
        mesh.emissiveA = 0.7f;
        mesh.visible = true;

        Scene original = new Scene("MeshDemo").add(new Node("demo").add(pose).add(mesh));
        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());

        String text = codec.toJson(original);
        assertTrue(text.contains("\"schemaVersion\":1"), text);
        assertTrue(text.contains("\"type\":\"MeshInstance3D\""), text);
        assertTrue(text.contains("\"type\":\"Transform3D\""), text);
        assertFalse(text.contains("io.github"), text);

        Scene copy = codec.fromJson(text);
        assertNotSame(original, copy);
        assertEquals("MeshDemo", copy.name);
        assertEquals(1, copy.nodes.size());

        Node demo = copy.nodes.get(0);
        assertEquals("demo", demo.name);

        Transform3D decodedPose = demo.get(Transform3D.class);
        assertEquals(1.5f, decodedPose.x);
        assertEquals(2.25f, decodedPose.y);
        assertEquals(-3f, decodedPose.z);
        assertEquals(45f, decodedPose.rotationY);
        assertEquals(2f, decodedPose.scale);

        MeshInstance3D decoded = demo.get(MeshInstance3D.class);
        assertEquals("meshes/demo.gltf", decoded.mesh);
        assertEquals(0.1f, decoded.albedoR);
        assertEquals(0.2f, decoded.albedoG);
        assertEquals(0.3f, decoded.albedoB);
        assertEquals(0.9f, decoded.albedoA);
        assertEquals("meshes/demo_checker.png", decoded.albedoMap);
        assertEquals(0.4f, decoded.emissiveR);
        assertEquals(0.5f, decoded.emissiveG);
        assertEquals(0.6f, decoded.emissiveB);
        assertEquals(0.7f, decoded.emissiveA);
        assertTrue(decoded.visible);
    }

    @Test
    void writesSchemaVersionOne() {
        String text = SceneCodec.create(ComponentRegistries.builtins()).toJson(buildDemoScene());
        assertTrue(text.contains("\"schemaVersion\":1"), text);
        assertEquals(1, SceneCodec.SCHEMA_VERSION);
    }

    @Test
    void roundTripWalkSeesSameTextureKeysAndCellScaledLayout() {
        Transform2D tx = new Transform2D(3f, 5f);
        Sprite textured = new Sprite("hero.png");
        textured.r = 0.2f;
        textured.g = 0.4f;
        textured.b = 0.6f;
        textured.a = 0.8f;

        Sprite plain = new Sprite(null);
        plain.r = 1f;
        plain.g = 0f;
        plain.b = 0f;
        plain.a = 1f;

        Scene original =
                new Scene("WalkCouple")
                        .add(new Node("hero").add(tx).add(textured))
                        .add(new Node("plain").add(new Transform2D(1f, 0f)).add(plain));

        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());
        String text = codec.toJson(original);
        assertTrue(text.contains("\"schemaVersion\":1"), text);
        Scene copy = codec.fromJson(text);

        List<RectDraw> draws = SceneWalk.collectDrawCommands(copy);
        assertEquals(2, draws.size());

        RectDraw heroDraw = draws.get(0);
        assertEquals("hero.png", heroDraw.textureKey);
        assertEquals(3f * SceneWalk.CELL_SIZE, heroDraw.x, 0.001f);
        assertEquals(5f * SceneWalk.CELL_SIZE, heroDraw.y, 0.001f);
        assertEquals(SceneWalk.CELL_SIZE, heroDraw.width, 0.001f);
        assertEquals(SceneWalk.CELL_SIZE, heroDraw.height, 0.001f);
        assertEquals(0.2f, heroDraw.r, 0.001f);
        assertEquals(0.4f, heroDraw.g, 0.001f);
        assertEquals(0.6f, heroDraw.b, 0.001f);
        assertEquals(0.8f, heroDraw.a, 0.001f);

        RectDraw plainDraw = draws.get(1);
        assertNull(plainDraw.textureKey);
        assertEquals(1f * SceneWalk.CELL_SIZE, plainDraw.x, 0.001f);
        assertEquals(1f, plainDraw.r, 0.001f);
    }

    @Test
    void kinematicCircleBodyRoundTripsThroughBuiltins() {
        RigidBody2D body = new RigidBody2D();
        body.mode = BodyMode.KINEMATIC;
        CollisionShape2D shape = new CollisionShape2D();
        shape.kind = CollisionShapeKind.CIRCLE;
        shape.radius = 0.25f;
        Scene original =
                new Scene("Body")
                        .add(
                                new Node("coin")
                                        .add(new Transform2D(1f, 2f))
                                        .add(body)
                                        .add(shape));
        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());

        String text = codec.toJson(original);
        assertTrue(text.contains("\"KINEMATIC\""), text);
        assertTrue(text.contains("\"CIRCLE\""), text);
        Scene copy = codec.fromJson(text);

        RigidBody2D loadedBody = copy.nodes.get(0).get(RigidBody2D.class);
        CollisionShape2D loadedShape = copy.nodes.get(0).get(CollisionShape2D.class);
        assertEquals(BodyMode.KINEMATIC, loadedBody.mode);
        assertEquals(CollisionShapeKind.CIRCLE, loadedShape.kind);
        assertEquals(0.25f, loadedShape.radius, 1e-5f);
    }

    @Test
    void characterBodyRoundTripsVelocityAndLayer() {
        CharacterBody2D body = new CharacterBody2D();
        body.velocityX = 0f;
        body.velocityY = 0f;
        body.layer = 1;
        body.mask = 5;
        CollisionShape2D shape = new CollisionShape2D();
        shape.kind = CollisionShapeKind.BOX;
        shape.width = 1f;
        shape.height = 1f;
        Scene original =
                new Scene("Character")
                        .add(
                                new Node("player")
                                        .add(new Transform2D(0f, 3f))
                                        .add(body)
                                        .add(shape));
        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());

        String text = codec.toJson(original);
        Scene copy = codec.fromJson(text);

        CharacterBody2D loaded = copy.nodes.get(0).get(CharacterBody2D.class);
        CollisionShape2D loadedShape = copy.nodes.get(0).get(CollisionShape2D.class);
        assertEquals(0f, loaded.velocityX, 1e-5f);
        assertEquals(0f, loaded.velocityY, 1e-5f);
        assertEquals(1, loaded.layer);
        assertEquals(5, loaded.mask);
        assertEquals(1f, loadedShape.width, 1e-5f);
        assertEquals(1f, loadedShape.height, 1e-5f);
    }

    @Test
    void missingSchemaVersionDefaultsToOne() {
        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());
        String text = "{\"name\":\"Legacy\",\"nodes\":[]}";
        Scene scene = codec.fromJson(text);
        assertEquals("Legacy", scene.name);
        assertEquals(0, scene.nodes.size());
    }

    @Test
    void unknownSchemaVersionIsRejected() {
        SceneCodec codec = SceneCodec.create(ComponentRegistries.builtins());
        String text = "{\"schemaVersion\":99,\"name\":\"Future\",\"nodes\":[]}";
        SerializationException e = assertThrows(SerializationException.class, () -> codec.fromJson(text));
        assertTrue(e.getMessage().contains("Unsupported schemaVersion: 99"), e.getMessage());
    }

    private static Scene buildDemoScene() {
        Transform2D playerTx = new Transform2D(12.5f, -3.25f);
        playerTx.rotation = 90f;
        Sprite playerSprite = new Sprite("hero.png", 2);
        playerSprite.a = 0.75f;

        Node shadow = new Node("Shadow");
        Transform2D shadowTx = new Transform2D(0f, -1f);
        Sprite shadowSprite = new Sprite("shadow.png");
        shadowSprite.visible = false;
        shadow.add(shadowTx).add(shadowSprite);

        Node player = new Node("Player");
        player.add(playerTx).add(playerSprite).addChild(shadow);

        Node ground = new Node("Ground");
        Transform2D groundTx = new Transform2D();
        groundTx.scaleX = 4f;
        ground.add(groundTx);

        return new Scene("Demo").add(player).add(ground);
    }
}
