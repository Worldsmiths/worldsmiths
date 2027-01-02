package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class ComponentRegistryTest {

    @Test
    void listsRegisteredComponentTypes() {
        final ComponentType<Transform2D> transform = type(
                "Transform2D", Transform2D.class, new ComponentFactory<Transform2D>() {
                    @Override
                    public Transform2D create() {
                        return new Transform2D();
                    }
                });
        final ComponentType<Sprite> sprite = type(
                "Sprite", Sprite.class, new ComponentFactory<Sprite>() {
                    @Override
                    public Sprite create() {
                        return new Sprite();
                    }
                });

        ComponentRegistry registry = new ComponentRegistry() {
            @Override
            public List<ComponentType<?>> types() {
                List<ComponentType<?>> types = new ArrayList<ComponentType<?>>();
                types.add(transform);
                types.add(sprite);
                return types;
            }
        };

        List<ComponentType<?>> types = registry.types();
        assertEquals(2, types.size());
        assertSame(transform, types.get(0));
        assertSame(sprite, types.get(1));
        assertEquals("Transform2D", types.get(0).tag());
        assertEquals("Sprite", types.get(1).tag());
        assertSame(Transform2D.class, types.get(0).type());
        assertSame(Sprite.class, types.get(1).type());
    }

    @Test
    void generatedRegistryTypesAreNotALiveMutableArray() {
        ComponentRegistry registry = GeneratedComponentRegistry.INSTANCE;
        List<ComponentType<?>> first = registry.types();
        int originalSize = first.size();
        first.clear();
        assertEquals(originalSize, registry.types().size());
        assertEquals(0, first.size());
    }

    @Test
    void combineUnionsComponentTypesFromEachRegistry() {
        ComponentType<Transform2D> transform = type(
                "Transform2D", Transform2D.class, new ComponentFactory<Transform2D>() {
                    @Override
                    public Transform2D create() {
                        return new Transform2D();
                    }
                });
        ComponentType<Sprite> sprite = type(
                "Sprite", Sprite.class, new ComponentFactory<Sprite>() {
                    @Override
                    public Sprite create() {
                        return new Sprite();
                    }
                });

        ComponentRegistry left = singleton(transform);
        ComponentRegistry right = singleton(sprite);

        ComponentRegistry combined = ComponentRegistry.combine(left, right);
        List<ComponentType<?>> types = new ArrayList<ComponentType<?>>(combined.types());
        assertEquals(2, types.size());
        assertSame(transform, types.get(0));
        assertSame(sprite, types.get(1));

        types.clear();
        assertEquals(2, combined.types().size());
    }

    @Test
    void builtinsExposesEngineGeneratedRegistry() {
        ComponentRegistry builtins = ComponentRegistries.builtins();
        assertSame(GeneratedComponentRegistry.INSTANCE, builtins);
        List<ComponentType<?>> types = builtins.types();
        assertEquals(14, types.size());
        assertEquals("Area2D", types.get(0).tag());
        assertEquals("Camera2D", types.get(1).tag());
        assertEquals("Camera3D", types.get(2).tag());
        assertEquals("CharacterBody2D", types.get(3).tag());
        assertEquals("CollisionShape2D", types.get(4).tag());
        assertEquals("Emitter2D", types.get(5).tag());
        assertEquals("Emitter3D", types.get(6).tag());
        assertEquals("MeshInstance3D", types.get(7).tag());
        assertEquals("RigidBody2D", types.get(8).tag());
        assertEquals("SceneEnvironment", types.get(9).tag());
        assertEquals("Sprite", types.get(10).tag());
        assertEquals("StaticBody2D", types.get(11).tag());
        assertEquals("Transform2D", types.get(12).tag());
        assertEquals("Transform3D", types.get(13).tag());
        Transform2D created = (Transform2D) types.get(12).create();
        assertTrue(created.visible);
        assertEquals(1f, created.scaleX);
        assertEquals(1f, created.scaleY);
        Camera2D camera = (Camera2D) types.get(1).create();
        assertEquals(1f, camera.zoom);
        assertFalse(camera.current);
        assertTrue(camera.visible);
        Camera3D camera3D = (Camera3D) types.get(2).create();
        assertFalse(camera3D.current);
        assertTrue(camera3D.visible);
        assertEquals(55f, camera3D.fov);
        assertEquals(0.1f, camera3D.near);
        assertEquals(100f, camera3D.far);
        SceneEnvironment environment = (SceneEnvironment) types.get(9).create();
        assertTrue(environment.visible);
        assertEquals(0.55f, environment.ambientR);
        assertEquals(-1f, environment.dirY);
    }

    @Test
    void combineRejectsDuplicateTags() {
        ComponentType<Transform2D> a = type(
                "Transform2D", Transform2D.class, new ComponentFactory<Transform2D>() {
                    @Override
                    public Transform2D create() {
                        return new Transform2D();
                    }
                });
        ComponentType<Transform2D> b = type(
                "Transform2D", Transform2D.class, new ComponentFactory<Transform2D>() {
                    @Override
                    public Transform2D create() {
                        return new Transform2D();
                    }
                });

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> ComponentRegistry.combine(singleton(a), singleton(b)));
        assertTrue(e.getMessage().contains("Transform2D"), e.getMessage());
    }

    private static ComponentRegistry singleton(final ComponentType<?> type) {
        return new ComponentRegistry() {
            @Override
            public List<ComponentType<?>> types() {
                return Collections.<ComponentType<?>>singletonList(type);
            }
        };
    }

    private static <T> ComponentType<T> type(String tag, Class<T> clazz, ComponentFactory<T> factory) {
        return new ComponentType<T>(tag, clazz, factory, new Json.Serializer<T>() {
            @Override
            public void write(Json json, T object, Class knownType) {}

            @Override
            public T read(Json json, JsonValue jsonData, Class type) {
                return null;
            }
        });
    }
}
