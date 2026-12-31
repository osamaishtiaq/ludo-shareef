# Ludo Shareef: agent guide

Pakistani-rules Ludo. One Kotlin rules engine, two dedicated clients (Android, web), one art source.
Everything runs on the client. There is no backend, and no network access at runtime.

## Map

| Path | What it is |
|---|---|
| `core/` | Kotlin Multiplatform (JVM + JS): rules, bots, board geometry, save codec. No UI. |
| `android/` | Jetpack Compose app. Uses `core` through its JVM target. |
| `web/` | Static HTML/CSS/ES modules. Uses `core` through its Kotlin/JS build. No npm, no bundler. |
| `art/` | `build.mjs` is the only source of artwork and palette. It writes to `android/` and `web/`. |
| `docs/rules.md` | Rules of the game, with IDs (`R-…`). **The authority on gameplay.** |
| `docs/architecture.md` | Module boundaries, data flow, adaptive layout. |
| `docs/art-direction.md` | Visual language and asset pipeline. |
| `docs/releasing.md` | Signed app and GitHub Pages. |
| `docs/decisions/` | Why things are the way they are. |
| `specs/NNN-name/` | One folder per change: `spec.md` → `plan.md` → `tasks.md`. |

## Commands

```bash
./scripts/check.sh           # everything that must pass before work is called done
./gradlew :core:jvmTest      # fast loop for rules work
./gradlew :android:assembleDebug
./scripts/web.sh             # build the web game and serve it on http://localhost:8080
node art/build.mjs           # regenerate art after editing art/build.mjs
```

Gradle needs a JDK 17+. If `java` is missing, `scripts/env.sh` finds the one inside Android Studio.

## Rules that always apply

1. Game rules live only in `core`. A client never decides whether a move is legal, who is captured, or whose turn it is.
2. To change gameplay: edit `docs/rules.md` first, then the test named after the rule ID, then the engine.
3. `core` stays deterministic: dice values and randomness are passed in, never created inside `Engine`.
4. Never hand-edit files marked `GENERATED`. Edit `art/build.mjs` and rerun it.
5. Colour is never the only signal. Movable pieces, turns and locks also have a shape, motion or text cue.
6. No new runtime dependency, network call or analytics without a decision record in `docs/decisions/`.
7. Version numbers are pinned to what Android Studio 2025.1 can open. See decision 0002 before bumping.

## How to work

Follow `docs/workflow.md`. In short: small bug → test, fix, check. New behaviour → write a spec first.
If a spec and the code disagree, stop and say so; do not silently pick one.
