# 002: Vibration on Android

**Status:** built; how it feels still needs a person with a phone

## Problem
Rolls, kills and burned turns look right but feel flat in the hand.

## In scope
- Vibration for: the die landing, a six, a kill, a burned turn, a piece reaching home, winning.
- An on/off switch, remembered between games.

## Out of scope
Sound (a later spec). Vibration on the web: iPhone browsers do not support it reliably, so the clients differ here.

## Acceptance criteria
- [x] AC-1 Each moment above has its own vibration; a move does not vibrate on every square. *(`HapticsTest`)*
- [x] AC-2 Only moments that involve a person vibrate. A computer capturing a person's piece does; its rolls do not. *(`HapticsTest`)*
- [x] AC-3 With the switch off nothing vibrates, and the choice survives closing the app. *(emulator)*
- [x] AC-4 Nothing vibrates while the app is not on screen. *(collected only while resumed)*
- [x] AC-5 The switch is hidden on devices with no vibrator. *(code)*
- [ ] AC-6 Kill, burn and win feel clearly different from each other. *(a person, on a phone)*

## Assumptions
- Vibrations count as touch feedback, so the phone's own touch vibration setting can soften or silence them.
