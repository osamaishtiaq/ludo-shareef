/** Applies the shared layout (core TableLayout) to the page. The arithmetic and its tests live in core. */
import { arrange, facing, stationLayout } from '../engine/ludo-core.mjs';

const put = (element, area, angle = 0) => {
  const sideways = angle % 180 !== 0;
  const width = sideways ? area.height : area.width;
  const height = sideways ? area.width : area.height;
  Object.assign(element.style, {
    left: `${area.x + area.width / 2 - width / 2}px`,
    top: `${area.y + area.height / 2 - height / 2}px`,
    width: `${width}px`,
    height: `${height}px`,
    transform: angle ? `rotate(${angle}deg)` : '',
  });
  return { width, height };
};

/**
 * @param {HTMLElement} game
 * @param {{board: HTMLElement, menu: HTMLElement, stations: {element: HTMLElement, corner: number, dice: number}[]}} parts
 * @param {boolean} facePlayers turn each station towards its player
 */
export function layOut(game, { board, menu, stations }, facePlayers) {
  const box = game.getBoundingClientRect();
  if (!box.width) return;
  const inner = getComputedStyle(game);
  const [top, right, bottom, left] = ['Top', 'Right', 'Bottom', 'Left'].map((side) => parseFloat(inner[`padding${side}`]));
  const table = arrange(box.width - left - right, box.height - top - bottom);
  const shifted = (area) => ({ ...area, x: area.x + left, y: area.y + top });
  put(board, shifted(table.board));
  board.style.setProperty('--square', `${table.board.width / 15.6}px`);
  put(menu, shifted(table.menu));
  for (const { element, corner, dice } of stations) {
    const size = put(element, shifted(table.stations[corner]), facePlayers ? facing(corner) : 0);
    const { shape, die, perLine, identity } = stationLayout(size.width, size.height, dice);
    element.dataset.shape = shape;
    element.style.setProperty('--die', `${die}px`);
    element.style.setProperty('--per-line', perLine);
    element.style.setProperty('--identity', `${identity}px`);
  }
}
