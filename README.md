# Worldsmiths

Hobby **0.x** 2D and 3D game engine (unpublished). You write game logic against a small Java 8 API (`ws-core`); desktop and web use LibGDX-backed backends, with optional Android (and iOS scaffolding for later). A Gradle settings plugin (`io.github.worldsmiths.engine`) generates `:desktop`, `:web`, and `:android` modules for your game.

This repository is the **engine monorepo**: runtime, Gradle plugin, golden samples, and reusable GitHub Actions for shipping. License and publishing posture live in [`docs/adr/`](docs/adr/).

## Resolve the engine (consumers)

Worldsmiths is **not** on Maven Central or the Gradle Plugin Portal yet. Until a pre-v1 publish step ([ADR-0003](docs/adr/0003-coordinates-and-publishing.md)), every game checks out this repo (or a pinned revision) and uses **bare `includeBuild`** — Gradle auto-substitutes matching module names; you do not need `dependencySubstitution` on the happy path.

1. Clone or CI-checkout the engine next to your game (sibling directory, submodule, or second checkout).
2. In `settings.gradle.kts`, `pluginManagement { includeBuild("$engineRoot/gradle-plugin") }` and `includeBuild(engineRoot)`.
3. Apply `plugins { id("io.github.worldsmiths.engine") }` and declare `worldsmiths { targets { … } }`.

Full snippet, Android `google()` requirements, and the module ↔ project table: [`docs/includebuild-substitutions.md`](docs/includebuild-substitutions.md).

**Start here for examples:** [`samples/README.md`](samples/README.md) lists **golden** samples (CI-backed) vs **proof** demos (local only). Ship-tier games to copy first: [`samples/snake/`](samples/snake/) and [`samples/rollball/`](samples/rollball/).

Group id and plugin coordinates today: `io.github.worldsmiths` (see `gradle/libs.versions.toml`).

## Ship desktop, web, and Android

Game assets default to `worldsmiths.assetsDir` (`"assets"`). From your game project directory:

| Target | Gradle tasks | Output (typical) |
| --- | --- | --- |
| Desktop | `:desktop:distZip` / `:desktop:installDist` | Distribution zip / install tree |
| Web (itch-shaped) | `:web:wsItchWebZip` | Zip with **`index.html` at the archive root** |
| Android (debug) | `:android:assembleDebug` | Debug APK (`ANDROID_HOME` + SDK required) |

Ship tasks expect **`ws-ship-marker.txt`** in assets; CI and Actions fail closed if it is missing.

**GitHub Actions:** reusable workflows and composites ship the same archives as CI artifacts — no itch Butler push and no Maven publish by default. Inputs, dual-checkout `engine-ref`, and pin policy: [`.github/README.md`](.github/README.md).

### iOS

iOS (RoboVM) modules can be generated for local experiments, but **device/simulator play and required engine CI for iOS are deferred** until real hardware is in the loop. Optional unsigned packaging exists for consumers: `ship-ios-unsigned.yml` (see `.github/README.md`). It does **not** gate merges on this repo.

### CI green ≠ play on device or simulator

Pull request CI compiles tests, builds ship archives, and runs **Snake Playwright** in a headless browser. It does **not** install APKs on phones, open desktop windows on runners, or prove iOS simulators. Treat green CI as **build/ship contract** evidence; emulator, device, and founder smoke stay manual ([`CONTRIBUTING.md`](CONTRIBUTING.md), ship sample READMEs).

## Target settings (curated DSL)

In `settings.gradle.kts`, under `worldsmiths { targets { ... } }`:

```kotlin
targets {
    desktop {
        title.set("My Game")
        width.set(800)
        height.set(600)
        vsync.set(true)          // default true
        resizable.set(true)      // default true
        icon.set("icons/app.png") // optional; path relative to assetsDir
    }
    web {
        title.set("My Game")
        width.set(800)
        height.set(600)
        storagePrefix.set("app") // default "app"; browser prefs / local files
    }
    android {
        title.set("My Game")
        width.set(800)
        height.set(600)
    }
}
```

`icon` is relative to `worldsmiths.assetsDir`. `storagePrefix` matches gdx-teavm `WebApplicationConfiguration.storagePrefix`.

## Build this monorepo

JDK **21+** to run Gradle. The engine runtime and plugin build on JDK 21; generated game modules target **Java 8**.

```bash
./gradlew build
```

On Windows use `.\gradlew.bat`. This runs unit tests (including a LibGDX-import gate across **all** sample game trees), compiles backends, and validates plugin contracts.

Maintainers and agents: [`CONTRIBUTING.md`](CONTRIBUTING.md).