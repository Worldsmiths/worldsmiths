# Net (listen-server replication)

Minimal LAN listen-server networking on `EngineServices.net()`. Package: `io.github.worldsmiths.core`. No LibGDX or `ws-net` in game code — backends inject the JVM WebSocket `Peer` when the `ws-net` module is on the classpath.

Proof sample: [`samples/net`](../../samples/net/README.md). See [Services overview](services.md) for frame ordering (`pumpAssets` pumps net before `update`).

## API

| Method | Meaning |
| --- | --- |
| `host(port)` | Start hosting on `port`; illegal re-host or active session → `EngineException` |
| `join(address, port)` | Connect to a host; null/blank address or illegal re-use → `EngineException` |
| `disconnect()` | Tear down to `DISCONNECTED` |
| `isHost()` | Whether this peer may write channels (host + `CONNECTED`) |
| `state()` | `IDLE` / `CONNECTING` / `CONNECTED` / `DISCONNECTED` / `FAILED` |
| `failureMessage()` | Detail when `FAILED` (or related terminal); empty otherwise |
| `setInt(key, value)` | Host-only replicated int channel; non-host → `EngineException` |
| `getInt(key, defaultValue)` | Read channel; missing key → default (no throw) |

Channels are **host-authoritative** int maps keyed by game-owned strings (ticket **12** scope). The host rejects peer-originated channel frames (session `FAILED`); joiners apply host replication only. Oversized wire frames are dropped before buffering and fail the session. Pump inbound replication on the game thread — production bags do this inside `GdxEngineServices.pumpAssets` before `WorldsmithsGame.update`. Headless `FakeNet` tests call `FakeNet.pump()` explicitly.

## Usage

```java
Net net = services.net();
net.host(7777);
// other process: net.join("192.168.1.10", 7777);
if (net.isHost()) {
  net.setInt("score", 3);
}
int score = net.getInt("score", 0);
```

Call `disconnect()` when leaving a session. When the remote peer drops, expect `DISCONNECTED` or `FAILED` on the next pump.

## Threat model (ticket 12 honesty)

- **LAN-only debug transport.** Cleartext `ws://` with no authentication, no encryption, and no anti-cheat. Suitable for local two-window smoke and trusted LAN playtests only — not production multiplayer.
- **No relay / no NAT traversal** in ticket **12**; peers must reach each other’s host port on the LAN (or loopback).
- **Web target** packages like other samples, but browser listen/join play is **soft** — real browser hosting/join is backlog **12c** (`NoopPeer` on web today).
- **Android** requires opt-in `targets.android { internet.set(true) }` in `settings.gradle.kts` for `INTERNET`. Debug cleartext `ws://` on modern `targetSdk` may need a network security config (documented in the net sample README).

## Tests

`FakeEngineServices.withNetBus(FakeNet.sharedBus(), FakeNet.Role.HOST|JOINER)` pairs two bags. After host `setInt`, pump both `FakeNet` instances and assert matching `getInt`. `FakeNet.Bus.injectDropPeer()` simulates remote loss for disconnect tests.

Production `DefaultNet` + `FakePeer` unit tests live in `ws-core`; JVM sockets live only in `runtime/ws-net`.