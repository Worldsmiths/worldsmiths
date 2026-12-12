package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.d3.ShaderUniformCatalog;
import io.github.worldsmiths.core.d3.ShaderVertexAttributeCatalog;

/** Shared vert/frag load, GLES2/WebGL1 header injection, and eager {@link ShaderProgram} compile. */
final class AuthorShaderCompile {
    private static final String VERT_HEADER =
            "#ifdef GL_ES\n"
                    + "precision highp float;\n"
                    + "#endif\n";

    private static final String FRAG_HEADER =
            "#ifdef GL_ES\n"
                    + "precision mediump float;\n"
                    + "#endif\n";

    private final GdxFiles files;

    AuthorShaderCompile(GdxFiles files) {
        this.files = files;
    }

    static final class Compiled {
        final ShaderProgram program;
        final ShaderUniformCatalog catalog;
        final ShaderVertexAttributeCatalog vertexAttributes;

        Compiled(
                ShaderProgram program,
                ShaderUniformCatalog catalog,
                ShaderVertexAttributeCatalog vertexAttributes) {
            this.program = program;
            this.catalog = catalog;
            this.vertexAttributes = vertexAttributes;
        }
    }

    Compiled compileFromPaths(String vertexPath, String fragmentPath) {
        if (vertexPath == null || vertexPath.trim().isEmpty()) {
            throw new EngineException("Cannot create shader material: vertex path is null or blank");
        }
        if (fragmentPath == null || fragmentPath.trim().isEmpty()) {
            throw new EngineException("Cannot create shader material: fragment path is null or blank");
        }
        if (files == null) {
            throw new EngineException("Cannot create shader material: files not wired");
        }
        String vertSource = files.readString(vertexPath);
        String fragSource = files.readString(fragmentPath);
        ShaderUniformCatalog catalog = ShaderUniformCatalog.parse(vertSource, fragSource);
        ShaderVertexAttributeCatalog vertexAttributes =
                ShaderVertexAttributeCatalog.parse(vertSource);
        ShaderProgram program = compileSources(vertSource, fragSource);
        return new Compiled(program, catalog, vertexAttributes);
    }

    ShaderProgram compileSources(String vertSource, String fragSource) {
        String vert = vertexSourceForCompile(vertSource);
        String frag = fragmentSourceForCompile(fragSource);
        ShaderProgram.pedantic = false;
        ShaderProgram program = new ShaderProgram(vert, frag);
        if (!program.isCompiled()) {
            String log = program.getLog();
            program.dispose();
            throw new EngineException("Shader compile failed: " + log);
        }
        return program;
    }

    static String vertexSourceForCompile(String authorSource) {
        if (authorSource == null) {
            return VERT_HEADER;
        }
        return VERT_HEADER + authorSource;
    }

    static String fragmentSourceForCompile(String authorSource) {
        if (authorSource == null) {
            return FRAG_HEADER;
        }
        return FRAG_HEADER + authorSource;
    }
}