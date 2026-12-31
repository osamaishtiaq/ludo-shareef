# Architecture

```
art/build.mjs ──► android/src/main/res/drawable, Palette.kt
              └─► web/assets/*.svg, palette.css

core (Kotlin Multiplatform)
  Engine        pure functions: (state, dice value | move) → new state + events
  GameSession   holds the state, supplies dice, saves and restores
  RuleBook      wording of the options and "How to play", from the rules in use
  Bot           picks a move from the legal ones
  BoardGeometry squares → board coordinates, including piles and shared squares
  TableLayout, Seating   where the board and players go on any screen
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

## Game screen layout

`TableLayout` in `core` sizes the game screen for both clients, so its tests cover both.

- **The board comes first.** It takes nearly the whole short side of the screen. Each player has a station beside
  their own yard, in the strips left over on the long side. No text sits on the game screen.
- **`Seating`** turns the board so the first person is at the bottom right. With two or more people, each station
  turns to face that player's side of the table, unless the players switch that off.
- **Folds.** Android passes in a half-open or separating hinge. The board then stays on one side of it, with all
  stations upright on the other.
- **Tapping.** `BoardGeometry.nearest` picks the playable piece, or landing spot, closest to a tap.

### Size matrix to look at after a UI change

| Case | dp / CSS px |
|---|---|
| Phone portrait | 412 × 915 |
| Small phone | 360 × 640 |
| Phone landscape | 915 × 412 |
| Foldable, inner screen | 841 × 701 |
| Tablet portrait / landscape | 800 × 1280 / 1280 × 800 |
| Desktop web | 1440 × 900 |
