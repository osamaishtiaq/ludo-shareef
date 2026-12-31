/**
 * Shapes returned by the Kotlin engine (core/src/jsMain/.../LudoGame.kt).
 *
 * @typedef {'red'|'green'|'yellow'|'blue'} Color
 * @typedef {{color: Color, isBot: boolean}} Seat
 * @typedef {{token: number, die: number, to: number}} Move
 * @typedef {{player: number, token: number, x: number, y: number, scale: number}} Placement
 * @typedef {{
 *   seats: Seat[], positions: number[][], captures: number[], current: number,
 *   phase: 'ROLL'|'MOVE'|'OVER', bank: number[], bonusRolls: number, ranking: number[], isBotTurn: boolean
 * }} State
 * @typedef {{type: string, player?: number, [key: string]: any}} GameEvent
 */
export {};
