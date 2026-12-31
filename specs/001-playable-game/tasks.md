# Tasks: 001 Playable game

- [x] T1 Specs, rules with IDs, workflow and decision records
- [x] T2 `core`: engine, bot, geometry, save codec *(26 tests on JVM and on JS)*
- [x] T3 `art`: generator, board, pieces, dice, lettering, icon *(`node art/build.mjs --check`)*
- [x] T4 `web`: setup, game, rules, result, resume *(played in a browser)*
- [x] T5 `android`: the same, plus fold postures *(played on an API 36 emulator; layout unit tests)*
- [x] T6 `scripts/check.sh`

## Not verified yet

- Tabletop and book postures on a real or emulated foldable. Only the layout choice is unit tested;
  the foldable size was checked with the emulator resized, which has no hinge.
- Any physical phone or tablet. The release build compiles but was not installed or run (it is unsigned).
- Browsers other than the Chromium one used for testing.
- Screen reader use from start to finish.

## Ideas for the next specs

Sound and haptics · team play · Urdu interface · stronger computer players · installable offline web app
