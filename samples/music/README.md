> **Sample status:** **Proof** · Not required for PR CI merge; run locally. See [samples/README.md](../README.md).

# Music sample

Single-BGM proof for ticket 07. Packaged `assets/audio/theme.mp3` is requested as `AssetKind.MUSIC`. After the host pumps the handle to COMPLETE, the game binds with `audio().createMusicFromLoaded`, calls `setLooping(true)`, and plays. **S** or **Space** stops playback.

Looping is a LibGDX soft loop: a gap or fade at the seam is expected, not a seamless join. The sample keeps one Music handle.

Desktop, browser (TeaVM / gdx-teavm), and Android share the same `:game` sources. Game sources must not import `com.badlogic.gdx` — enforced by `MusicGameNoGdxImportTest`.

Human ear checks (M1–M4): [music-human-at-checklist.md](music-human-at-checklist.md).

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`), as required by the engine plugin.
- Speakers or headphones for the manual checklist.
- Browser run: a modern Chromium-based browser (Chrome recommended).
- Android package: Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`).

This sample is a nested Gradle project. It applies `io.github.worldsmiths.engine` via `includeBuild` of the monorepo `gradle-plugin`, and resolves `ws-core` / backends from the monorepo root with bare `includeBuild` (ADR-0003).

## Controls

- **Stop:** `S` or Space (window title shows the hint while playing)

## Assets

| Path | Role |
| --- | --- |
| `assets/audio/theme.mp3` | Async MUSIC key `audio/theme.mp3`. About 2 s, mono 44.1 kHz, raw MPEG frames (no ID3 tag). Generated locally with ffmpeg `libmp3lame` from four sine tones (C5 523.25 Hz, E5 659.25 Hz, G5 783.99 Hz, C6 1046.50 Hz) concatenated with short fades. Original synthesized audio, not a copied recording. |
| `assets/ws-ship-marker.txt` | Ship/package marker (same convention as other samples) |

## Headless tests

```bash
./gradlew -p samples/music :game:test
```

Covers FakeAssets seed → the test pumps → COMPLETE → CREATE_MUSIC, SET_LOOPING, PLAY_MUSIC, then S → STOP_MUSIC. Update before that pump must not bind (a sync-only path cannot pass). Also the no-GDX import gate and the theme.mp3 packaging contract.

## Manual validation

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat` instead of `./gradlew`. Checklist rows: [music-human-at-checklist.md](music-human-at-checklist.md).

### Desktop

```bash
./gradlew -p samples/music :desktop:run
```

Smoke: window opens titled `Music — loading` → title becomes `Music — playing (S or Space stops)` and the short arpeggio is audible → it restarts (gap OK) → press S or Space → silence and title `Music — stopped`.

Compile-only (no window): `./gradlew -p samples/music :desktop:compileJava`

### Relay cue (M4)

```bash
./gradlew -p samples/relay :desktop:run
```

Finish a leg under par so the course reaches CLEAR. The one-shot leg-complete cue should still play. Headless sibling: `./gradlew -p samples/relay :game:test --tests io.github.worldsmiths.samples.relay.RelayGameD3Test`.
