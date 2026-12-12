package io.github.worldsmiths.core.d3;

import io.github.worldsmiths.core.EngineException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Fail-closed checks that mesh vertex inputs satisfy an author vertex shader (V1: by name). */
public final class AuthorShaderMeshAttributes {
    /** Stock {@link ModelBuilder} primitives expose g3d position + normal inputs. */
    public static final Set<String> STOCK_PRIMITIVE_MESH =
            Collections.unmodifiableSet(
                    new HashSet<String>() {
                        {
                            add("a_position");
                            add("a_normal");
                        }
                    });

    private AuthorShaderMeshAttributes() {}

    public static void requireMeshProvides(
            ShaderVertexAttributeCatalog shaderAttributes, Set<String> meshAttributeNames) {
        if (shaderAttributes == null) {
            return;
        }
        Set<String> mesh =
                meshAttributeNames == null ? Collections.<String>emptySet() : meshAttributeNames;
        for (String required : shaderAttributes.attributeNames()) {
            if (!mesh.contains(required)) {
                throw new EngineException("Mesh missing shader vertex attribute: " + required);
            }
        }
    }
}