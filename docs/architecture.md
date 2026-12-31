# Architecture

```
art/build.mjs ──► android/src/main/res/drawable, Palette.kt
              └─► web/assets/*.svg, palette.css

core (Kotlin Multiplatform)
  Engine        pure functions: (state, dice value | move) → new state + events
  GameSession   holds the state, supplies dice, saves and restores
  Bot           picks a move from the legal ones
  BoardGeometry squares → board coordinates, including pieces sharing a square
      │ JVM                         │ JS (LudoGame facade)
      ▼                             ▼
android (Compose + ViewModel)     web (ES modules, SVG + CSS)
```

## Boundaries

- **`Engine` is pure.** No clock, no randomness, no I/O. That makes every rule a plain unit test.
- **Events drive animation.** Each step returns events (`Rolled`, `Moved` with its path, `Captured`…).
  A client plays them in order, then draws the new state. It never infers what happened from a diff.
- **The JS facade returns plain objects.** Web code does not touch Kotlin collections.
- **Saves** are one versioned string from `GameCodec`. An unreadable save is dropped, never a crash.

## Coordinates

The board is a 15 × 15 grid of units, origin top left. `BoardGeometry` gives piece centres in units;
each client multiplies by its square size. The board art is drawn on the same grid (1 unit = 40 art px).

A piece's position is an integer relative to its owner: `-1` yard, `0..51` track (51 is the square past the
gate, only reached on an extra lap), `52..56` home column, `57` home.

## Adaptive layout

Both clients use one rule instead of device breakpoints: work out how big the board would be with the controls
**below** it and with them **beside** it, and pick the bigger board. That handles portrait phones, landscape
phones, nearly square inner foldable screens and tablets without special cases.

Android also reads the fold:
- **Tabletop** (half open, horizontal hinge): board above the hinge, controls below.
- **Book** (half open, or a hinge that hides pixels, vertical): board on one side, controls on the other.

### Size matrix to look at after a UI change

| Case | dp / CSS px |
|---|---|
| Phone portrait | 412 × 915 |
| Small phone | 360 × 640 |
| Phone landscape | 915 × 412 |
| Foldable, inner screen | 841 × 701 |
| Tablet portrait / landscape | 800 × 1280 / 1280 × 800 |
| Desktop web | 1440 × 900 |
