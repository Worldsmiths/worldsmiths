package io.github.worldsmiths.web;

import com.badlogic.gdx.Gdx;
import io.github.worldsmiths.core.gdx.CssSafeAreaMapping;
import io.github.worldsmiths.core.ui.Insets;
import org.teavm.jso.JSBody;

/**
 * Reads CSS {@code env(safe-area-inset-*)} in the browser. Headless JVM tests have no document, so
 * the read fails closed to {@link Insets#ZERO}. Keyboard / visualViewport occlusion is not read.
 */
final class WebCssSafeArea {

    private WebCssSafeArea() {}

    static Insets safeInsets() {
        try {
            String raw = readCssSafeArea();
            if (raw == null || raw.isEmpty()) {
                return Insets.ZERO;
            }
            String[] parts = raw.split(",", -1);
            if (parts.length != 6) {
                return Insets.ZERO;
            }
            float top = Float.parseFloat(parts[0]);
            float left = Float.parseFloat(parts[1]);
            float bottom = Float.parseFloat(parts[2]);
            float right = Float.parseFloat(parts[3]);
            float cssWidth = Float.parseFloat(parts[4]);
            float cssHeight = Float.parseFloat(parts[5]);
            int graphicsWidth = Gdx.graphics != null ? Gdx.graphics.getWidth() : 0;
            int graphicsHeight = Gdx.graphics != null ? Gdx.graphics.getHeight() : 0;
            return CssSafeAreaMapping.toGraphicsInsets(
                    top, left, bottom, right, graphicsWidth, graphicsHeight, cssWidth, cssHeight);
        } catch (Throwable ignored) {
            return Insets.ZERO;
        }
    }

    @JSBody(
            script =
                    "try {"
                            + "  if (typeof document === 'undefined' || !document.body) { return ''; }"
                            + "  var el = document.createElement('div');"
                            + "  el.style.cssText = 'position:absolute;left:0;top:0;visibility:hidden;"
                            + "pointer-events:none;padding:env(safe-area-inset-top,0px) "
                            + "env(safe-area-inset-right,0px) env(safe-area-inset-bottom,0px) "
                            + "env(safe-area-inset-left,0px);';"
                            + "  document.body.appendChild(el);"
                            + "  var style = window.getComputedStyle(el);"
                            + "  var top = parseFloat(style.paddingTop);"
                            + "  var right = parseFloat(style.paddingRight);"
                            + "  var bottom = parseFloat(style.paddingBottom);"
                            + "  var left = parseFloat(style.paddingLeft);"
                            + "  document.body.removeChild(el);"
                            + "  if (!isFinite(top) || !isFinite(right) || !isFinite(bottom) || !isFinite(left)) {"
                            + "    return '';"
                            + "  }"
                            + "  var canvas = document.getElementById('canvas');"
                            + "  var cssW = canvas && canvas.clientWidth ? canvas.clientWidth : window.innerWidth;"
                            + "  var cssH = canvas && canvas.clientHeight ? canvas.clientHeight : window.innerHeight;"
                            + "  if (!cssW || !cssH) { return ''; }"
                            + "  return top + ',' + left + ',' + bottom + ',' + right + ',' + cssW + ',' + cssH;"
                            + "} catch (e) { return ''; }")
    private static native String readCssSafeArea();
}
