/**
 * Shapes returned by the Kotlin engine (core/src/jsMain/.../LudoGame.kt).
 *
 * @typedef {'red'|'green'|'yellow'|'blue'} Color
 * @typedef {{color: Color, isBot: boolean, corner: number}} Seat (corner: 0 top left, then clockwise)
 * @typedef {{token: number, die: number, to: number}} Move
 * @typedef {{player: number, token: number, x: number, y: number, scale: number, count: number}} Placement
 * @typedef {{
 *   seats: Seat[], positions: number[][], captures: number[], current: number,
 *   phase: 'ROLL'|'MOVE'|'OVER', bank: number[], bonusRolls: number, sixesInARow: number, gatesOpen: boolean[], killToEnterHome: boolean, ranking: number[], isBotTurn: boolean, turns: number
 * }} State
 * @typedef {{type: string, player?: number, [key: string]: any}} GameEvent
 */
export {};
