# Net sample

**Net facade** proof for ticket **12** (T4): host/join on loopback or LAN, one host-authoritative replicated **score** int channel shown in HUD/title, disconnect once with **X**. Game sources depend only on `ws-core` (no `ws-net`, no `com.badlogic.gdx`).

Author guide: [`docs/guide/net.md`](../../docs/guide/net.md). Import gates: `NetGameNoGdxImportTest` and monorepo `SamplesBackendsImportGateTest` (net sample).

## Requirements

- JDK 21 or newer to run Gradle (same as the engine monorepo).
- The game module compiles for **Java 8** (`options.release = 8`).
- Browser run: packaged web target is present; **listen/join play in the browser is backlog 12c** (web uses `NoopPeer` today — desktop/Android for real LAN smoke).

Nested Gradle project with bare `includeBuild` of the monorepo (ADR-0003). Android opts into `targets.android { internet.set(true) }` for `INTERNET`.

## Controls

Phone-first layout: FIT logical `360×640`, larger UiKit type, safe-area insets, touch buttons. Desktop window is portrait `400×720` so smoke matches phone proportions.

| Control | Action |
| --- | --- |
| **Host** button / **H** | Host on port `7777` |
| **Join** button / **J** | Join `127.0.0.1:7777` (edit `DEFAULT_JOIN_HOST` in source for LAN IP) |
| **+1 Score** button / **P** | Host bumps replicated score (+1) |
| **Disconnect** button / **X** | `disconnect()` once — remaining peer should reach terminal session UI on next inbound pump |

Score / session lines sit large at the bottom of the overlay (gesture-bar clearance).

## Headless tests

```bash
./gradlew -p samples/net :game:test
```

Windows:

```bat
.\gradlew.bat -p samples/net :game:test
```

Covers two Fake bags on a shared bus (score HUD oracle), joiner terminal after `injectDropPeer`, no-GDX / no-ws-net import gate, and packaging contract (desktop/web/android + `internet.set(true)`). **Fake ≠ visual LAN AC.**

Two-bag Fake pairing (same as `FakeNetTest`):

```java
FakeNet.Bus bus = FakeNet.sharedBus();
FakeEngineServices hostBag = FakeEngineServices.withNetBus(bus, FakeNet.Role.HOST);
FakeEngineServices joinBag = FakeEngineServices.withNetBus(bus, FakeNet.Role.JOINER);
```

## Manual validation — M1 desktop LAN + disconnect

From the monorepo root (`worldsmiths/`). On Windows use `.\gradlew.bat`.

**Window A (host):**

```bash
./gradlew -p samples/net :desktop:run
```

**Window B (joiner):** run a second `:desktop:run`. On the joiner, change join address if not loopback (same LAN IP as the host machine).

Checklist:

1. Window A: press **H** — session `CONNECTED`, host shows `isHost` score control via **P**.
2. Window B: press **J** (use host LAN IP when not on one machine) — both show the same score after host presses **P**.
3. Window A: press **X** once — Window B should show `DISCONNECTED` / failure session line in HUD within a frame or two.
4. Title bar mirrors `Score: N — STATE`.

**Who runs it:** human (two windows + visual confirm). **Remaining for QA:** LAN IP join path when not loopback.

## Manual validation — M2 Android LAN

Build/install debug Android with INTERNET enabled (this sample sets `internet.set(true)`).

1. Host on Android **or** join from Android to a desktop host on the same Wi‑Fi/LAN.
2. Confirm both peers show the same score after host **P**.
3. Disconnect once (**X** on host) and confirm terminal UI on the peer.

**Honesty:**

- **LAN-only, no auth, cleartext `ws://` in debug** — not safe on the public internet.
- **Cleartext / network security:** Android debug `ws://` may require a cleartext/network security config on modern `targetSdk`; document your device policy if connect fails.
- **Web:** packaged target exists; playable browser listen/join is **12c** — do not claim web LAN smoke for ticket 12 Done.

## Build / compile (no window)

```bash
./gradlew -p samples/net :desktop:compileJava :game:test
```