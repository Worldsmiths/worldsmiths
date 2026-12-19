> **Sample status:** **Proof** · Not required for PR CI merge; run locally. See [samples/README.md](../README.md).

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
| **Host** / **H** | Host on port `7777` (HUD shows this device LAN IP) |
| **LAN** | Join target → this device's Wi‑Fi subnet (last octet `.1`) |
| **Loopback 127** | Join target → `127.0.0.1` (two windows on one PC) |
| **−10 / −1 / +1 / +10** | Nudge join IP last octet (match host HUD LAN line) |
| **Join** / **J** | Join `Join → host:7777` in HUD (`-Dws.net.joinHost=` overrides start) |
| **+1 Score** / **P** | Host bumps replicated score (+1) |
| **Disconnect** / **X** | `disconnect()` once — peer reaches terminal session on next pump |

UiKit uses **graphics pixels**, `graphics.safeInsets()`, and documented `uiScale ≈ width/360` (not `graphics.density()`) so phone width (~1080px) gets readable chrome; desktop 400×720 stays ~1×. Title is pinned above a scrollable control column; score/session/join lines sit in the bottom HUD band.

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

**Window B (joiner):** run a second `:desktop:run`. Same machine → leave **Loopback** / `127.0.0.1`. Cross-machine → read host HUD `This device LAN`, tap **LAN subnet**, slide last octet to match, then **Join**.

Checklist:

1. Window A: press **H** — session `CONNECTED`, host shows `isHost` score control via **P**.
2. Window B: press **J** (join HUD must show the host LAN IP when not loopback) — both show the same score after host presses **P**.
3. Window A: press **X** once — Window B should show `DISCONNECTED` / failure session line in HUD within a frame or two.
4. Title bar mirrors `Score: N — STATE`.

**Who runs it:** human (two windows + visual confirm).

## Manual validation — M2 Android LAN

Build/install debug Android with INTERNET enabled (this sample sets `internet.set(true)`; generated manifest also sets `usesCleartextTraffic` for debug `ws://`).

1. Desktop **Host** — note HUD `LAN a.b.c.d:7777` (often `192.168.1.220` on this PC).
2. Phone: **LAN** → tap **+10/+1** until `Join →` matches that IP → **Join**.
3. Confirm both peers show the same score after host **P** / **+1 Score**.
4. Disconnect once (**X** on host) and confirm terminal UI on the peer.
5. After a refused/failed join the session is **terminal** — restart the app to try again.

**Honesty:**

- **LAN-only, no auth, cleartext `ws://` in debug** — not safe on the public internet.
- **Windows Firewall:** first desktop **Host** may prompt; allow private networks for Java/`port 7777`, or joiner keeps seeing connection refused.
- **Web:** packaged target exists; playable browser listen/join is **12c** — do not claim web LAN smoke for ticket 12 Done.

## Build / compile (no window)

```bash
./gradlew -p samples/net :desktop:compileJava :game:test
```