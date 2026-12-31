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
| R-ROLL-3 | Three sixes in a row burn the turn: the whole bank is lost and play passes on. On a bonus roll that includes numbers left from before it. | owner |
| R-ROLL-4 | A number that no piece can use when the others are spent is lost. If a number can be used, it must be. | standard |

## Moving

| ID | Rule | Source |
|---|---|---|
| R-MOVE-1 | A piece leaves the yard only with a six, and lands on its start square. That uses up the six. | standard |
| R-MOVE-2 | Reaching home needs the exact number. | standard |
| R-MOVE-3 | *(option, on)* **No kill, no home.** Until a player has captured at least one piece, none of their pieces may enter the home column. **Off:** pieces enter as soon as they get there, and R-MOVE-4, R-MOVE-5 and R-KILL-5 do not apply. | owner |
| R-MOVE-4 | *(option, on)* A piece that reaches the gate without a kill keeps going round for another lap, and can enter the next time it reaches the gate after a kill. **Off:** it waits. A number that would carry it past the gate cannot be used on it until its player has a kill. | owner |
| R-MOVE-5 | With R-MOVE-4 off: once every player still in the game has all four pieces waiting at a closed gate, nobody can move. From then until the next capture, a player whose four pieces are all waiting sends one back to the yard at the start of their turn, then rolls. | owner |

## Capturing

| ID | Rule | Source |
|---|---|---|
| R-KILL-1 | Landing on an ordinary square that holds a single piece, an opponent's, sends it back to its yard. | owner |
| R-KILL-2 | *(option, on)* Two or more pieces on one square (a *jori*) are all safe, **whatever their colours**. Anyone can land there and join them, without a kill. | owner |
| R-KILL-3 | Opponents may pass over a jori. | owner |
| R-KILL-6 | The square stays safe until only one piece is left on it. That piece can then be captured by the next opponent to land there. | owner |
| R-KILL-8 | With R-KILL-2 off, landing on an ordinary square captures every opposing piece there, stacked or not. It is still one capture, with one bonus roll. With R-KILL-2 on this cannot come up, since a stack is never captured. | owner |
| R-KILL-4 | Nothing is captured on a safe square; any mix of colours can share it. | owner |
| R-KILL-5 | One kill unlocks the gate for all of that player's pieces, for the rest of the game. | owner |

## Bonus rolls and ending

| ID | Rule | Source |
|---|---|---|
| R-BONUS-1 | *(option, on)* A capture earns one bonus roll. It is rolled **at once**; numbers not yet spent stay in the bank. The count of sixes starts again. | owner |
| R-BONUS-2 | *(option, on)* Each piece that reaches home earns a bonus roll the same way. | owner |
| R-END-1 | A player finishes when all four pieces are home. Finished players are skipped. | standard |
| R-END-2 | Play continues for the other places until one player is left. | standard |

## Confirmed choices

Confirmed by the owner on 2026-12-31: another lap without a kill (R-MOVE-4), bonus rolls on by default
(R-BONUS-1/2), and no capture on a start square (R-KILL-4).

The jori rule changed twice that day. First opponents could not land on one; then they could, but it protected
only its own colour, so a lone visitor or a piece left behind could be captured. Now any two pieces on a square
protect each other (R-KILL-2, 6). R-KILL-7, which covered the lone visitor, is gone.

The owner later asked for bonus rolls to be taken at once, and for R-MOVE-4 and R-KILL-2 to be options.
Options are set before a game and stay fixed while it lasts. Their wording for players is in `core/RuleBook.kt`.

## Research

No authoritative Pakistani rulebook turned up. These pages informed the *house* entries:

- [Ludo Ghar rules](https://www.ludoghar.co/pages/rules): capture before home, keep going round until you capture, three sixes burn.
- [LudoWala rules](https://ludowala.app/rules): a pair is safe but does not bar the road; extra roll for six, capture and home; eight safe squares.
- [Gamejim on Ludo rule questions](https://gamejim.com/blog/ludo-rules-questions): which rules are standard and which are house rules.
- [Wikipedia: Ludo](https://en.wikipedia.org/wiki/Ludo): board layout and regional variations.
