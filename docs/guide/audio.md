# Audio

One-shot sound and streaming music through `EngineServices.audio()`. Package: `io.github.worldsmiths.core`. No LibGDX types in the contract.

Loads use packaged **internal** asset paths only (same ceiling as [Files](files.md)).

One-shot cues stay sync: `createSound`. Streaming music is async: [`assets().request(path, AssetKind.MUSIC)`](assets.md) reaches `COMPLETE`, then `createMusicFromLoaded`. Proof sample: [`samples/music`](../../samples/music) (`audio/theme.mp3`).

## Ownership / dispose

`Audio` from the bag is a **factory**, not a disposable resource. Authors own every `Sound` and `Music` they create.

`Sound.dispose()` releases that one-shot's native resources. Safe to call more than once.

`Music.dispose()` drops the **author handle** only. Safe to call more than once. On GDX the native stream stays in the private MUSIC registry behind [`assets()`](assets.md) until bag dispose tears that registry down — same ownership shape as [`createModelFromLoaded`](d3.md). Each successful `createMusicFromLoaded` returns a new handle (a second bind of the same path is another `Music`, not shared identity).

Bag / host dispose leaves author `Music` handles alone: it does not call `stop` or `dispose` on them. Call `stop` and `dispose` yourself (in `pause` and in `WorldsmithsGame.dispose`). The registry still frees the native stream on bag teardown. A handle you never `stop` keeps playing until you stop it or the process ends.

## API

| Type / method | Meaning |
| --- | --- |
| `createSound(internalPath)` | Load a one-shot sound; returns an author-owned `Sound` |
| `Sound.play()` | Start playback (best-effort; must not fail the game) |
| `Sound.stop()` | Stop playback (best-effort) |
| `Sound.dispose()` | Release native resources when finished |
| `createMusicFromLoaded(internalPath)` | Bind an author-owned `Music` after MUSIC `COMPLETE`; new handle per call; throws before `COMPLETE` |
| `Music.setLooping(looping)` | Soft loop on or off (best-effort) |
| `Music.play()` | Start playback (best-effort) |
| `Music.stop()` | Stop playback (best-effort) |
| `Music.dispose()` | Drop the author handle (idempotent). Registry keeps the native stream |

Missing or unloadable sound paths throw unchecked `EngineException` with a message that includes the path. `createMusicFromLoaded` throws the same way when the path is blank, unknown, or not yet `COMPLETE`. Do not call `play` on a failed create.

This slice's `Music` surface is `setLooping`, `play`, `stop`, and `dispose`. Engine mute and Music-vs-SFX volume are backlog **07b**. Positional / location audio is backlog **07c**.

## Usage

### One-shot Sound

```java
private Sound cue;

public void create(EngineServices services) {
  cue = services.audio().createSound("audio/leg-complete.wav");
}

// on an event:
cue.play();

public void dispose() {
  if (cue != null) {
    cue.dispose();
    cue = null;
  }
}
```

### Streaming Music

Request in `create`. The host pumps Assets before `update`. Bind only after `COMPLETE`:

```java
private LoadHandle themeLoad;
private Music theme;

public void create(EngineServices services) {
  themeLoad = services.assets().request("audio/theme.mp3", AssetKind.MUSIC);
}

public void update(float delta) {
  if (theme == null && themeLoad.state() == LoadState.COMPLETE) {
    theme = services.audio().createMusicFromLoaded("audio/theme.mp3");
    theme.setLooping(true); // soft loop; a gap at the seam is expected
    theme.play();
  }
}

public void dispose() {
  if (theme != null) {
    theme.stop();
    theme.dispose();
    theme = null;
  }
}
```

`onTerminal` is equally valid. [`samples/music`](../../samples/music) follows this path for `audio/theme.mp3` and stops on **S** or Space.

## Honesty limits

- **Play / stop / setLooping are best-effort.** Device or decode glitches must not throw out of the facade to fail the game, including after `dispose`.
- **Internal paths only.** Same packaging rules as Files — classpath / assetsDir; no external disk paths through this facade.
- **Soft loop.** `setLooping(true)` restarts when the track ends. A gap or fade at the seam is expected (LibGDX MP3/OGG). The sample checklist calls this out for the human loop check.
- **Web decodes the whole file.** The author API is the same on web. TeaVM / gdx-teavm opens music through Howler (`Howl`) and decodes the full file into memory before playback. JVM LibGDX `Music` (desktop, Android, iOS) can stream from the file. Treat web cost as a full-file buffer, and see the cooperative hitch in [Assets](assets.md).
- **Android concurrent streams are heavy.** Prefer one playing Music. LibGDX guidance is about one or two playing streams; many open instances get expensive. The engine does not shed streams in this slice. The music sample keeps a single BGM.
- **Engine mute is backlog 07b.** Stop `Sound` and `Music` yourself. Master volume and Music-vs-SFX live in **07b**.
- **Positional audio is backlog 07c.** This handle has no pan or location.

## Miss behaviour

```java
// throws EngineException — message contains the path
services.audio().createSound("does-not-exist.wav");

// throws EngineException — message contains the path
// (blank, unknown, or MUSIC not yet COMPLETE)
services.audio().createMusicFromLoaded("audio/theme.mp3");
```

A missing MUSIC **load** does not throw from `assets().request`. The handle reaches `FAILED` after pump. See [Assets](assets.md).

## Tests

`FakeEngineServices.audio()` returns `FakeAudio` wired to that bag's `FakeAssets`. Seed one-shots with `putSound(path)`. For music, `putMusic(path)`, `assets().request(path, AssetKind.MUSIC)`, then `pump()` to `COMPLETE` before `createMusicFromLoaded`. Assert command kinds (`CREATE_SOUND`, `PLAY`, `STOP`, `DISPOSE`, `CREATE_MUSIC`, `SET_LOOPING`, `PLAY_MUSIC`, `STOP_MUSIC`, `DISPOSE_MUSIC`) via `commands()` without a display or audio device. Bind before `COMPLETE` throws `EngineException` including the path. A second `Music.dispose()` records no further `DISPOSE_MUSIC`.
