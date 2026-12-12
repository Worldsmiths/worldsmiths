package io.github.worldsmiths.core.d3;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses GLES2-style {@code attribute} declarations from a vertex shader. */
public final class ShaderVertexAttributeCatalog {
    private static final Pattern ATTRIBUTE =
            Pattern.compile(
                    "attribute\\s+(?:(?:lowp|mediump|highp)\\s+)?(?:\\w+)\\s+(\\w+)\\s*;",
                    Pattern.MULTILINE);

    private final Set<String> names;

    private ShaderVertexAttributeCatalog(Set<String> names) {
        this.names = names;
    }

    public static ShaderVertexAttributeCatalog parse(String vertSource) {
        Set<String> found = new HashSet<String>();
        if (vertSource != null) {
            Matcher matcher = ATTRIBUTE.matcher(vertSource);
            while (matcher.find()) {
                found.add(matcher.group(1));
            }
        }
        return new ShaderVertexAttributeCatalog(Collections.unmodifiableSet(found));
    }

    public Set<String> attributeNames() {
        return names;
    }
}