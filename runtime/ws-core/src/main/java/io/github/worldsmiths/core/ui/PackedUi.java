package io.github.worldsmiths.core.ui;

/**
 * Author-held packed UI prototype from {@link UiKit#pack(String)}. Not a live tree — clone via
 * {@link UiKit#add(PackedUi)} or {@link UiKit#instance(PackedUi, String, UiNode)}. No
 * process-global path cache; packing the same path twice yields two independent handles.
 */
public final class PackedUi {
  private final String json;
  private final String path;

  PackedUi(String json, String path) {
    if (json == null) {
      throw new NullPointerException("json");
    }
    this.json = json;
    this.path = path;
  }

  /** Document JSON held by this pack. Package-visible for {@link SessionUiKit}. */
  String json() {
    return json;
  }

  /** Packaged path this pack was decoded from, or null when not path-backed. */
  public String path() {
    return path;
  }
}
