# Rules of play

The authority on gameplay. Tests in `core/src/commonTest` are named after these IDs.
**Source** says where a rule came from: *owner* (given by the project owner), *standard* (ordinary Ludo),
*house* (a common house rule we adopted; can be switched off).

## Board and pieces

| ID | Rule | Source |
|---|---|---|
| R-BOARD-1 | 2 to 4 players, 4 pieces each. Clockwise: red, green, yellow, blue. Two players sit opposite. | standard |
| R-BOARD-2 | The shared track is 52 squares. A player's lap runs from their start square to the square before their home column: 51 squares, then 5 home column squares, then home. | standard |
| R-BOARD-3 | 8 safe squares: each start square and the star 8 steps after it. | standard |

## Rolling

| ID | Rule | Source |
|---|---|---|
| R-ROLL-1 | A six gives another roll. **All rolling happens first**; the numbers are banked and nothing moves until rolling ends. | owner |
| R-ROLL-2 | After rolling, the player spends the banked numbers in any order, each on any piece that can use it. | owner |
| R-ROLL-3 | Three sixes in a row burn the turn: the whole bank is lost and play passes on. | owner |
| R-ROLL-4 | A number that no piece can use when the others are spent is lost. If a number can be used, it must be. | standard |

## Moving

| ID | Rule | Source |
|---|---|---|
| R-MOVE-1 | A piece leaves the yard only with a six, and lands on its start square. That uses up the six. | standard |
| R-MOVE-2 | Reaching home needs the exact number. | standard |
| R-MOVE-3 | **No kill, no home.** Until a player has captured at least one piece, none of their pieces may enter the home column. | owner |
| R-MOVE-4 | A piece that reaches the gate without a kill keeps going round for another lap. After a kill, it can enter the next time it reaches the gate. | owner |

## Capturing

| ID | Rule | Source |
|---|---|---|
| R-KILL-1 | Landing on an ordinary square captures every opposing colour that has exactly one piece there. Each captured piece goes back to its yard. | owner |
| R-KILL-2 | Two or more pieces of one colour on a square (a *jori*) make it safe for that colour. Opponents can land there and share it, but do not capture the jori. | owner |
| R-KILL-3 | Opponents may pass over a jori. | owner |
| R-KILL-6 | Captures happen only on landing. If a jori sharing its square breaks up, the piece left behind stays, and can be captured by the next opposing piece to land there. | owner |
| R-KILL-7 | A jori protects only its own colour. A lone visitor on that square can be captured by any other colour landing there, including the jori's. | owner |
| R-KILL-4 | Nothing is captured on a safe square; any mix of colours can share it. | owner |
| R-KILL-5 | One kill unlocks the gate for all of that player's pieces, for the rest of the game. | owner |

## Bonus rolls and ending

| ID | Rule | Source |
|---|---|---|
| R-BONUS-1 | Each captured piece earns a bonus roll (two captured in one landing earn two), taken after the bank is spent. The count of sixes starts again. *(option)* | owner |
| R-BONUS-2 | Each piece that reaches home earns a bonus roll the same way. *(option)* | owner |
| R-END-1 | A player finishes when all four pieces are home. Finished players are skipped. | standard |
| R-END-2 | Play continues for the other places until one player is left. | standard |

## Confirmed choices

Confirmed by the owner on 2026-12-31: another lap without a kill (R-MOVE-4), bonus rolls on by default
(R-BONUS-1/2), no capture on a start square (R-KILL-4), a lone visitor
on a jori's square can be captured (R-KILL-7), and one landing can capture two colours for two bonus rolls
(R-KILL-1, R-BONUS-1). An earlier version did not let opponents land on a
jori; the owner replaced that with R-KILL-2, 6 and 7.

## Research

No authoritative Pakistani rulebook turned up. These pages informed the *house* entries:

- [Ludo Ghar rules](https://www.ludoghar.co/pages/rules): capture before home, keep going round until you capture, three sixes burn.
- [LudoWala rules](https://ludowala.app/rules): a pair is safe but does not bar the road; extra roll for six, capture and home; eight safe squares.
- [Gamejim on Ludo rule questions](https://gamejim.com/blog/ludo-rules-questions): which rules are standard and which are house rules.
- [Wikipedia: Ludo](https://en.wikipedia.org/wiki/Ludo): board layout and regional variations.
