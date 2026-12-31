# 003: Board-first game screen

**Status:** built; see `tasks.md` for what is not verified

## Problem
Owner feedback after playing on an emulator: in landscape and on big screens, text and scores take the space the
board needs, so pieces are hard to tap. Devices are put on a table and shared like a real board, but the dice
always face one way. Pieces have fine detail that blends together at real size.

## In scope
- The board uses almost the whole short side of the screen, in every orientation.
- Each player has a small station beside their own yard: piece, lock, pieces home, and their dice on their turn.
- With two or more people, each station turns to face that player's side of the table. A switch turns this off.
- One person: the board is turned so that person sits at the bottom right, and everything is upright.
- Status sentences leave the screen. Events show as a word or two on the board; screen readers still get sentences.
- Simpler, larger pieces and a calmer board. Tapping near a playable piece, or where it would land, picks it.
- Android: system bars hidden and screen kept on during a game.

## Out of scope
Rule changes, sound, zooming the board.

## Acceptance criteria
- [x] AC-1 On 841 × 701 the board is at least 680 wide (was 505); on every size it is at least 95% of the short side or leaves only the minimum strip. *(`TableLayoutTest`)*
- [x] AC-2 Board, stations and menu never overlap, and stay on screen, across the size matrix and both fold postures. *(`TableLayoutTest`)*
- [x] AC-3 A person choosing among three numbers has dice of at least 42 on the smallest phone, 48 elsewhere. *(`TableLayoutTest`)*
- [x] AC-4 The first person is always at the bottom right and upright; others face left, top and right in turn order. *(`SeatingTest`)*
- [x] AC-5 A tap within reach picks the nearest playable piece; a tap far from any does nothing. *(`SeatingTest`)*
- [x] AC-6 Colours can be told apart by one simple symbol at phone size. *(screenshots)*
- [x] AC-7 Rules, saves, resume, vibration and keyboard play on web still work. *(existing tests, both clients)*

## Assumptions
- People sit one to a side, as with a paper board. Two players sit opposite each other.
  *(Confirmed by the owner, 2026-12-31.)*
- On the web the dice turn by default only on touch screens; with a mouse everyone looks at an upright screen.
- A half-folded device stands up like a laptop, so everything is upright there.
