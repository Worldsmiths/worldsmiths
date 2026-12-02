# Music sample — human acceptance (M1–M4)

Not a CI gate. Needs speakers (or headphones) and a desktop run. Tick the Pass column after you hear the result.

Soft loop: playback uses LibGDX `Music.setLooping`. A short gap or fade at the seam is expected. This sample does not claim a seamless loop.

Single BGM: one track, `audio/theme.mp3` (about 2 seconds: C–E–G–C sine arpeggio).

Stop trigger: while the window title says `Music — playing (S or Space stops)`, press **S** or **Space**. The title switches to `Music — stopped` and playback ends.

| # | Scenario | Configure | Expected | Pass |
| --- | --- | --- | --- | --- |
| M1 | Start hears music | From the monorepo root: `.\gradlew.bat -p samples/music :desktop:run`. Wait until the title leaves `Music — loading`. | BGM is audible after COMPLETE (title shows playing). | [ ] |
| M2 | Loop continues | Leave the sample running with looping on. The phrase is about 2 seconds. | Playback restarts after the phrase (soft loop; gap or fade at the seam is OK). | [ ] |
| M3 | Stop silence | Press **S** or **Space** while music is playing. | Music stops (silence). Title shows `Music — stopped`. | [ ] |
| M4 | Sound still works (Relay) | From the monorepo root: `.\gradlew.bat -p samples/relay :desktop:run`. Finish a leg under par so the run reaches CLEAR. | The leg-complete cue still fires on CLEAR. | [ ] |

Automated sibling for M4 (no speakers): `.\gradlew.bat -p samples/relay :game:test --tests io.github.worldsmiths.samples.relay.RelayGameD3Test`
