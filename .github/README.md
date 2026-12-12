# Worldsmiths GitHub Actions

Reusable composites and `workflow_call` ship workflows for **includeBuild** consumers; engine `ci.yml` dogfoods the ship paths on golden samples (snake, rollball).

## Pin policy (SemVer / SHA)

- **Consumers** should pin reusable workflows and composites to a **release tag** (e.g. `@v1`) or an **exact commit SHA**, not a moving branch like `@main`.
- Bump the pin when you intentionally adopt engine changes; record the SHA in your game repo for reproducibility.
- SemVer tags on `Worldsmiths/worldsmiths` are independent of engine library version `0.x`.

## Reusable workflows

| Workflow | Gradle tasks | Artifacts |
| --- | --- | --- |
| `ship-desktop-web.yml` | `:desktop:distZip`, `:web:wsItchWebZip` | Desktop `*.zip`, `web-itch.zip` (`index.html` at archive root) |
| `ship-android-debug.yml` | `:android:assembleDebug` | Debug `*.apk` |
| `ship-ios-unsigned.yml` | `:ios:robovmInstall`, `:ios:wsRobovmInstallZip` (skip signing) | `ios-robovm-install.zip` |

All ship paths assert **`ws-ship-marker.txt`** fail-closed before upload. No itch Butler push or Maven publish runs in these workflows.

### Common inputs

| Input | Purpose |
| --- | --- |
| `project-dir` | `-p` path to the game (`samples/snake` in monorepo, `.` for a standalone consumer root) |
| `gradle-root` | Where `gradlew` lives (usually `.`) |
| `engine-ref` | When set, dual-checkout: game repo + engine at `engine-path` for pinned `includeBuild` |
| `engine-path` | Default `engine` |
| `upload-artifact-name` | GitHub Actions artifact name |
| `artifact-retention-days` | Default `14` |

### Monorepo example (engine samples)

```yaml
jobs:
  snake-ship:
    uses: ./.github/workflows/ship-desktop-web.yml
    with:
      project-dir: samples/snake
      upload-artifact-name: snake-ship-archives
```

### Consumer dual-checkout example

```yaml
jobs:
  ship:
    uses: Worldsmiths/worldsmiths/.github/workflows/ship-desktop-web.yml@v1
    with:
      project-dir: .
      engine-ref: abcdef1234567890abcdef1234567890abcdef12
      engine-path: engine
      upload-artifact-name: mygame-ship-archives
```

Your `settings.gradle.kts` must `includeBuild` the directory named by `engine-path` (see `docs/includebuild-substitutions.md`).

## Composites

| Action | Role |
| --- | --- |
| `ws-checkout-project` | Primary checkout + optional pinned engine |
| `ws-setup-java-gradle` | Temurin 21 + Gradle |
| `ws-setup-android-sdk` | Android SDK + debug keystore mitigator |
| `ws-assert-desktop-web-ship` | Marker + itch `index.html` asserts |
| `ws-assert-android-apk` | APK marker assert |
| `ws-assert-ios-robovm` | RoboVM tree + zip marker assert |

Shared shell helpers live under `.github/scripts/` (used locally and in CI).

## Local validation

```bash
bash .github/scripts/validate-actions-contract.sh
./gradlew -p samples/snake :desktop:distZip :web:wsItchWebZip --no-daemon
bash .github/scripts/ws-assert-desktop-web-archives.sh "$(bash .github/scripts/ws-resolve-project-root.sh . samples/snake)"
```