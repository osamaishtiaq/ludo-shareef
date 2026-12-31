# Plan: 002 Vibration on Android

- `Haptics.kt`: `hapticFor(event, isPerson)` is pure and decides which vibration an engine event earns.
  `HapticPlayer` plays it through the system `Vibrator`.
- `GameViewModel` emits haptics in step with the animation. `MainActivity` plays them only while resumed.
- `SettingsStore` remembers the switch, separately from the saved game.
- Adds the `VIBRATE` permission, which Android grants without asking the user. No new dependency.
