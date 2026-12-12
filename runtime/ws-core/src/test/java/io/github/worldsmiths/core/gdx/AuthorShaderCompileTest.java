package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import org.junit.jupiter.api.Test;

/** Headless compile seam: header injection and fail-closed paths (no Application / GL required). */
class AuthorShaderCompileTest {

    @Test
    void injectsGlesHeadersBeforeAuthorSource() {
        String vert = AuthorShaderCompile.vertexSourceForCompile("void main() {}");
        String frag = AuthorShaderCompile.fragmentSourceForCompile("void main() {}");
        assertTrue(vert.startsWith("#ifdef GL_ES"));
        assertTrue(frag.contains("precision mediump float"));
        assertTrue(frag.endsWith("void main() {}"));
    }

    @Test
    void missingVertexPathFailsClosed() {
        GdxFiles files =
                new GdxFiles(
                        path -> {
                            if ("shaders/pass.frag".equals(path)) {
                                return new com.badlogic.gdx.files.FileHandle("frag") {
                                    @Override
                                    public boolean exists() {
                                        return true;
                                    }

                                    @Override
                                    public String readString() {
                                        return "void main() {}";
                                    }
                                };
                            }
                            return null;
                        });
        AuthorShaderCompile compile = new AuthorShaderCompile(files);
        assertThrows(
                EngineException.class,
                () -> compile.compileFromPaths("shaders/missing.vert", "shaders/pass.frag"));
    }

    @Test
    void missingFragmentPathFailsClosed() {
        GdxFiles files =
                new GdxFiles(
                        path -> {
                            if ("shaders/pass.vert".equals(path)) {
                                return new com.badlogic.gdx.files.FileHandle("vert") {
                                    @Override
                                    public boolean exists() {
                                        return true;
                                    }

                                    @Override
                                    public String readString() {
                                        return "void main() {}";
                                    }
                                };
                            }
                            return null;
                        });
        AuthorShaderCompile compile = new AuthorShaderCompile(files);
        assertThrows(
                EngineException.class,
                () -> compile.compileFromPaths("shaders/pass.vert", "shaders/missing.frag"));
    }

    @Test
    void invalidGlslFailsClosedWithoutLeavingProgram() {
        GdxFiles files =
                new GdxFiles(
                        path -> {
                            com.badlogic.gdx.files.FileHandle h =
                                    new com.badlogic.gdx.files.FileHandle(path) {
                                        @Override
                                        public boolean exists() {
                                            return true;
                                        }

                                        @Override
                                        public String readString() {
                                            return "not valid glsl {{{";
                                        }
                                    };
                            return h;
                        });
        AuthorShaderCompile compile = new AuthorShaderCompile(files);
        assertThrows(
                EngineException.class,
                () -> compile.compileFromPaths("shaders/bad.vert", "shaders/bad.frag"));
    }
}