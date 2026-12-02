package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.Localization;

/**
 * Placeholder {@link Localization} seat on the GDX bag until {@code DefaultLocalization} ships in
 * T2. Non-null so bags satisfy {@link io.github.worldsmiths.core.EngineServices#localization()}; all
 * operations throw {@link UnsupportedOperationException}.
 */
final class UnwiredGdxLocalization implements Localization {

    static final UnwiredGdxLocalization INSTANCE = new UnwiredGdxLocalization();

    private UnwiredGdxLocalization() {}

    @Override
    public void load(String internalPath) {
        throw unsupported();
    }

    @Override
    public void setLocale(String locale) {
        throw unsupported();
    }

    @Override
    public String locale() {
        throw unsupported();
    }

    @Override
    public String tr(String key) {
        throw unsupported();
    }

  private static UnsupportedOperationException unsupported() {
    return new UnsupportedOperationException(
        "DefaultLocalization is wired on the GDX bag in localization T2");
  }
}