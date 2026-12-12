> **Sample status:** **Proof** · Not required for PR CI merge; run locally. See [samples/README.md](../README.md).

# Custom-shader sample

**05e** proof: author `ShaderMaterial` from packaged `assets/shaders/*.vert` / `*.frag`, bound on one
sphere while a sibling keeps stock DefaultShader albedo from `ModelBuilder`. The custom fragment uses
`u_pulse` (time-driven) and `u_glowColor` for a rim glow that visibly pulses. Game sources stay
GDX-free (`CustomShaderGameNoGdxImportTest` + monorepo `SamplesBackendsImportGateTest`).

## Requirements

- JDK 21+ for Gradle (nested project; game module targets Java 8).
- Browser: Chromium-based (Chrome recommended) for web smoke.
- Android: `ANDROID_HOME` or `ANDROID_SDK_ROOT`.

## Assets

| Path | Role |
| --- | --- |
| `assets/shaders/custom.vert` | Author vertex (g3d attrs + matrix uniforms) |
| `assets/shaders/custom.frag` | Author fragment (`u_pulse`, `u_glowColor`) |
| `assets/ws-ship-marker.txt` | Sample ship marker |

## Headless tests

```bash
./gradlew -p samples/custom-shader :game:test
```

On Windows: `.\gradlew.bat -p samples/custom-shader :game:test`

## Manual validation (≤6 smoke bullets per platform)

From monorepo root `worldsmiths/`. Left sphere = stock blue albedo; right = pulsing magenta rim shader.

### Desktop

```bash
./gradlew -p samples/custom-shader :desktop:run
```

1. Window titled **CustomShader** opens.
2. Floor + **two** spheres visible (left cooler blue, right bright shader).
3. Right sphere **rim/glow pulses** ~every second; left stays steady stock shading.
4. Close window without crash.

### Web

```bash
./gradlew -p samples/custom-shader :web:gdx_teavm_web_js_build :web:gdx_teavm_web_wasm_build
./gradlew -p samples/custom-shader :web:gdx_teavm_web_js_run
```

Open the URL Gradle prints (usually `http://localhost:8080`).

1. Canvas loads; no shader compile error overlay.
2. Two spheres + floor match desktop layout.
3. Right sphere pulse visible in browser WebGL.
4. Ctrl+C stops the dev server.

### Android

```bash
./gradlew -p samples/custom-shader :android:assembleDebug
./gradlew -p samples/custom-shader :android:installDebug
```

1. `assembleDebug` succeeds.
2. After install, app launches (launcher / `adb`).
3. Same dual-sphere view; custom pulse on the right sphere.
4. No immediate shader crash on cold start.

## Compile-only

```bash
./gradlew -p samples/custom-shader :desktop:compileJava :game:test
```