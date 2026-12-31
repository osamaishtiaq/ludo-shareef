# Plan: 003 Board-first game screen

- `core/TableLayout.kt`: pure arithmetic for board, stations and menu, used by both clients. Replaces
  `GameLayout.kt` (Android) and the sizing in `layout.js`, which had to be kept in step by hand.
- `core/Seating.kt`: which corner each colour gets and which way it faces.
- `core/BoardGeometry.kt`: turns the board, stacks a colour's pieces like real gotis, finds the piece nearest a tap.
- `art/build.mjs`: thinner frame, plain track, one bold symbol per colour.
- Clients: stations replace the bar, player cards and tray. Leave and rules move into a menu.

Risk: breaking what works. Rules and the save format are untouched; the earlier play checks are repeated at the end.
