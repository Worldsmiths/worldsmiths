package io.github.worldsmiths.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Recording {@link Scenes} for headless tests. Assert command kinds ({@code LOAD}, {@code SWITCH},
 * {@code UNLOAD}, {@code EXIT}, {@code ENTER}, {@code FAIL_KEEP_PREVIOUS}, {@code PACK}, {@code
 * ADD}, {@code INSTANCE}, {@code UNLOAD_INSTANCE}, {@code SET_CURRENT}) without a display.
 *
 * <p>Delegates path decode, Sprite/albedoMap preload, MESH request, and replace/unload to {@link
 * DefaultScenes} while recording lifecycle for Fake oracles.
 */
public final class FakeScenes implements Scenes {
    private final DefaultScenes delegate;
    private final List<Command> commands = new ArrayList<Command>();

    public FakeScenes(Files files, Textures textures, Assets assets) {
        this.delegate =
                new DefaultScenes(
                        files,
                        textures,
                        assets,
                        new DefaultScenes.LifecycleListener() {
                            @Override
                            public void onExit(Scene scene) {
                                commands.add(Command.exit(scene));
                            }

                            @Override
                            public void onEnter(Scene scene) {
                                commands.add(Command.enter(scene));
                            }
                        });
    }

    @Override
    public void setRegistry(ComponentRegistry registry) {
        delegate.setRegistry(registry);
    }

    @Override
    public void load(String path) {
        commands.add(Command.load(path));
        try {
            delegate.load(path);
        } catch (EngineException e) {
            commands.add(Command.failKeepPrevious(path));
            throw e;
        }
    }

    @Override
    public void switchTo(Scene scene) {
        commands.add(Command.switchTo(scene));
        delegate.switchTo(scene);
    }

    @Override
    public void unload() {
        commands.add(Command.unload());
        delegate.unload();
    }

    @Override
    public Scene current() {
        return delegate.current();
    }

    @Override
    public List<Scene> roots() {
        return delegate.roots();
    }

    @Override
    public void setCurrent(Scene scene) {
        commands.add(Command.setCurrent(scene));
        delegate.setCurrent(scene);
    }

    @Override
    public PackedScene pack(String path) {
        commands.add(Command.pack(path));
        try {
            return delegate.pack(path);
        } catch (EngineException e) {
            commands.add(Command.failKeepPrevious(path));
            throw e;
        }
    }

    @Override
    public SceneInstance add(String path) {
        commands.add(Command.add(path));
        try {
            return wrapDispose(delegate.add(path));
        } catch (EngineException e) {
            commands.add(Command.failKeepPrevious(path));
            throw e;
        }
    }

    @Override
    public SceneInstance add(PackedScene packed) {
        commands.add(Command.add(packed != null ? packed.path() : null));
        return wrapDispose(delegate.add(packed));
    }

    @Override
    public SceneInstance add(Scene scene) {
        commands.add(Command.add(null));
        return wrapDispose(delegate.add(scene));
    }

    @Override
    public SceneInstance instance(String path, Node parent) {
        commands.add(Command.instance(path));
        try {
            return wrapDispose(delegate.instance(path, parent));
        } catch (EngineException e) {
            commands.add(Command.failKeepPrevious(path));
            throw e;
        }
    }

    @Override
    public SceneInstance instance(PackedScene packed, Node parent) {
        commands.add(Command.instance(packed != null ? packed.path() : null));
        return wrapDispose(delegate.instance(packed, parent));
    }

    @Override
    public SceneInstance instance(Scene scene, Node parent) {
        commands.add(Command.instance(null));
        return wrapDispose(delegate.instance(scene, parent));
    }

    @Override
    public void addTeardownHook(SceneTeardownHook hook) {
        delegate.addTeardownHook(hook);
    }

    @Override
    public void addCascadeEndHook(SceneCascadeEndHook hook) {
        delegate.addCascadeEndHook(hook);
    }

    /**
     * Scoped teardown without cascade end — additive selective unload seam. See {@link
     * DefaultScenes#teardownSelective(Scene)}.
     */
    public void teardownSelective(Scene leaving) {
        delegate.teardownSelective(leaving);
    }

    /**
     * Registers a sibling live root without exiting others. See {@link
     * DefaultScenes#registerLiveRoot(Scene)}.
     */
    public void registerLiveRoot(Scene scene) {
        delegate.registerLiveRoot(scene);
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    public void clear() {
        commands.clear();
    }

    private SceneInstance wrapDispose(SceneInstance instance) {
        return new SceneInstance(
                new SceneInstance.Disposer() {
                    @Override
                    public void dispose(SceneInstance handle) {
                        // Cascade / unload may have already invalidated the delegate handle.
                        if (instance.isDisposed()) {
                            return;
                        }
                        commands.add(Command.unloadInstance(handle.scene()));
                        instance.dispose();
                    }
                },
                instance.scene(),
                instance.root(),
                instance.parent());
    }

    /** One recorded Scenes lifecycle call. */
    public static final class Command {
        public enum Kind {
            LOAD,
            SWITCH,
            UNLOAD,
            EXIT,
            ENTER,
            FAIL_KEEP_PREVIOUS,
            PACK,
            ADD,
            INSTANCE,
            UNLOAD_INSTANCE,
            SET_CURRENT
        }

        public final Kind kind;
        public final String path;
        public final Scene scene;

        private Command(Kind kind, String path, Scene scene) {
            this.kind = kind;
            this.path = path;
            this.scene = scene;
        }

        static Command load(String path) {
            return new Command(Kind.LOAD, path, null);
        }

        static Command switchTo(Scene scene) {
            return new Command(Kind.SWITCH, null, scene);
        }

        static Command unload() {
            return new Command(Kind.UNLOAD, null, null);
        }

        static Command exit(Scene scene) {
            return new Command(Kind.EXIT, null, scene);
        }

        static Command enter(Scene scene) {
            return new Command(Kind.ENTER, null, scene);
        }

        static Command failKeepPrevious(String path) {
            return new Command(Kind.FAIL_KEEP_PREVIOUS, path, null);
        }

        static Command pack(String path) {
            return new Command(Kind.PACK, path, null);
        }

        static Command add(String path) {
            return new Command(Kind.ADD, path, null);
        }

        static Command instance(String path) {
            return new Command(Kind.INSTANCE, path, null);
        }

        static Command unloadInstance(Scene scene) {
            return new Command(Kind.UNLOAD_INSTANCE, null, scene);
        }

        static Command setCurrent(Scene scene) {
            return new Command(Kind.SET_CURRENT, null, scene);
        }

        @Override
        public String toString() {
            return kind
                    + (path != null ? "(" + path + ")" : "")
                    + (scene != null && scene.name != null ? "[" + scene.name + "]" : "");
        }
    }
}
