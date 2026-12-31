# 001: Playable game on Android and web

**Status:** built; see `tasks.md` for what is verified

## Problem
Families in Pakistan play Ludo by house rules that mainstream apps do not follow, above all *no kill, no home*
and *roll all your sixes first, then move*. We want a game that plays that way on a phone and in a browser.

## In scope
- All rules in `docs/rules.md`.
- 2 to 4 seats on one device; each seat is a person or a computer player.
- Setup, game, rules and result views. Switches for the two bonus roll options.
- Resume an unfinished game after the app or tab is closed.
- Portrait phone, landscape, foldable, tablet, desktop browser.

## Out of scope
Online play, accounts, deployment, ads, sound, team play, two-dice variants, app store assets.

## Acceptance criteria
- [x] AC-1 Every rule ID in `docs/rules.md` that describes play has a passing test, on JVM and JS. *(`:core:allTests`)*
- [x] AC-2 Hundreds of random bot games finish and never break an invariant. *(`SimulationTest`)*
- [x] AC-3 With several numbers banked, the player chooses the number, then the piece; only usable pieces respond. *(both clients)*
- [x] AC-4 The screen shows whether each player's gate is locked or open. *(both clients)*
- [x] AC-5 A burned turn, a capture and a bonus roll are each announced in words. *(both clients)*
- [x] AC-6 Nothing is clipped or overlapping across the size matrix. *(screenshots)*
- [x] AC-7 Closing and reopening offers the unfinished game in the same position. *(codec test, both clients)*
- [x] AC-8 Neither client makes a request to another host. *(no INTERNET permission; browser network log)*

## Assumptions
None left. The owner confirmed the open rule choices; see `docs/rules.md`.

## Open questions
1. Is team play (opposite colours as partners) wanted next?
