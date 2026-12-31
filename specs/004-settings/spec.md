# 004: Settings and immediate bonus rolls

**Status:** built

## Problem
Families differ on two rules that are fixed today: what happens at the gate without a kill, and whether stacked
pieces are safe. A bonus roll also comes too late: offline, people roll it as soon as they win it.

## In scope
- A settings page: another lap without a kill, stacked pieces are safe, the two bonus rolls, and the existing
  device switches. Each rule has a tooltip that says what On and Off mean. Choices are remembered.
- A switch for needing a kill at all before entering the home column (asked for after the first round of testing).
- A bonus roll is taken at once. Numbers still banked are kept and can be spent after it.
- "How to play" describes the rules in use: the game's rules during a game, otherwise the settings.

## Out of scope
Changing the rules of a game that has already started. Settings apply to the next game.

## Acceptance criteria
- [x] AC-1 With the lap off, no piece passes its gate before its player has a kill. *(`R_MOVE_4`, simulation)*
- [x] AC-2 With the lap off, a game can never freeze. *(`R_MOVE_5`, simulation)*
- [x] AC-3 With safe stacks off, landing on a stack captures all of it. *(`R_KILL_8`, simulation)*
- [x] AC-4 A kill with numbers left asks for the bonus roll first, and keeps those numbers. *(`R_BONUS_1`)*
- [x] AC-5 Any number of banked dice fits its station. *(`TableLayoutTest`)*
- [x] AC-6 Games saved before this change still open, with their old rules. *(codec test)*
- [x] AC-7 Every switch changes the rules page, and the page matches the engine's rules. *(`RuleBookTest`, both clients)*
- [x] AC-8 Settings survive closing the app; a running game keeps the rules it started with. *(both clients)*
- [x] AC-9 With no kill needed, pieces enter their column without one, the lock is hidden and the lap switch is
  greyed out. *(`R_MOVE_3`, both clients)*

## Decisions (owner, 2026-12-31)
1. With the lap off, a number that would carry a piece past its gate cannot be used on that piece.
2. If everyone is stuck at closed gates, each stuck player sends one piece back to the yard on their turn.
   (First built as: all gates open.)
3. Bonus rolls for reaching home are immediate too.
4. Three sixes in a row during a bonus roll burn everything not yet spent, as in any other roll.
5. A capture earns one bonus roll. Only with safe stacks off can it take several pieces, and it is still one.
6. With safe stacks on, any two or more pieces on a square are safe, whatever their colours.
