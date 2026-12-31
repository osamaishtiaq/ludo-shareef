# Plan: 004 Settings and immediate bonus rolls

- `core/Rules` gains `lapWithoutKill` and `stacksAreSafe`. `GameState` gains `isStalemate`.
- `core/RuleBook.kt` holds the wording for settings, tooltips and "How to play". One source for both clients.
- `GameCodec` writes version 2 and still reads version 1.
- A bank can now hold more than three numbers. `bankDice` merges equal numbers once there are more than three,
  and `TableLayout.station` wraps dice onto a second line where that makes them bigger.
- The rule switches move from the home screen to the settings page, along with the device switches.
