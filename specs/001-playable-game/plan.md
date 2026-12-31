# Plan: 001 Playable game

## Approach
Rules first as pure Kotlin, then art, then the web client (fastest feedback), then Android.

## Turn state machine

```
ROLL ──(1-5)──────────────► MOVE (bank not empty)
ROLL ──(six, 1st or 2nd)──► ROLL
ROLL ──(third six)────────► next player's ROLL, bank burned
MOVE ──(number spent)─────► MOVE while a banked number is usable
MOVE ──(nothing usable)───► ROLL if a bonus roll is owed, else next player's ROLL
any  ──(one player left)──► OVER
```

## Contracts
- `Engine.roll(state, value): Step`, `Engine.move(state, move): Step`, `Engine.legalMoves(state): List<Move>`
- `Step(state, events)`; `Move(token, die)` where `die` is the value spent.
- `GameSession.forcedMove()` returns the move when there is only one real choice, so clients can play it.

## Risks
| Risk | Check |
|---|---|
| Endless games because of *no kill, no home* | Simulation with a turn limit |
| Clients drift apart | Only `core` knows the rules; both draw from events |
| VectorDrawable renders differently from SVG | Compare screenshots of both |
| Fold posture cannot be reproduced on the installed emulator | Layout choice is a pure function with unit tests |
