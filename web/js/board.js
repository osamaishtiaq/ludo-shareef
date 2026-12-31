/** Draws pieces on the board. Knows positions on screen, not rules. */
import { nearest } from '../engine/ludo-core.mjs';

const SQUARE = 40;
const FRAME = 12;
const FULL = 15 * SQUARE + 2 * FRAME;
const percent = (squares) => `${((FRAME + squares * SQUARE) / FULL) * 100}%`;

export class Board {
  /** @param {HTMLElement} element */
  constructor(element) {
    this.element = element;
    this.pieces = new Map();
    this.onPick = null;
    this.targets = [];
    // Small squares and big fingers: a tap goes to the nearest playable piece, or to where it would land.
    element.addEventListener('click', (event) => {
      if (event.target.closest('.piece')) return;
      const box = element.getBoundingClientRect();
      const squares = (at, start, size) => (((at - start) / size) * FULL - FRAME) / SQUARE;
      const i = nearest(
        squares(event.clientX, box.left, box.width),
        squares(event.clientY, box.top, box.height),
        this.targets.map((t) => t.x),
        this.targets.map((t) => t.y),
      );
      if (i >= 0) this.onPick?.(this.targets[i].token);
    });
  }

  /**
   * @param {import('./types.js').Seat[]} seats
   * @param {number} turns quarter turns clockwise
   */
  setUp(seats, turns) {
    const art = document.createElement('img');
    art.className = 'art';
    art.src = 'assets/board.svg';
    art.alt = '';
    art.style.transform = `rotate(${turns * 90}deg)`;
    this.yard = document.createElement('i');
    this.yard.className = 'yard';
    this.element.replaceChildren(art, this.yard);
    this.pieces.clear();
    seats.forEach((seat, player) => {
      for (let token = 0; token < 4; token++) {
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'piece';
        button.disabled = true;
        button.setAttribute('aria-label', `${seat.color} piece ${token + 1}`);
        const image = document.createElement('img');
        image.src = `assets/piece_${seat.color}.svg`;
        image.alt = '';
        button.append(image);
        button.addEventListener('click', () => this.onPick?.(token));
        this.element.append(button);
        this.pieces.set(`${player}-${token}`, button);
      }
    });
  }

  place(player, token, x, y, scale = 1, count = 1) {
    const { style, dataset } = this.pieces.get(`${player}-${token}`);
    if (count > 1) dataset.count = count;
    else delete dataset.count;
    style.left = percent(x);
    style.top = percent(y);
    style.setProperty('--scale', scale);
  }

  /** Outlines the yard of whoever's turn it is. */
  showTurn(corner) {
    this.yard.dataset.corner = corner;
  }

  /**
   * A barrier or an arrow at each home column; nothing when no kill is needed.
   * @param {{x: number, y: number, corner: number, open: boolean}[]} gates
   */
  showGates(gates) {
    this.element.querySelectorAll('.barrier').forEach((barrier) => barrier.remove());
    for (const { x, y, corner, open } of gates) {
      const barrier = document.createElement('img');
      barrier.className = 'barrier';
      barrier.src = `assets/${open ? 'way_in' : 'barrier'}.svg`;
      barrier.alt = '';
      barrier.style.left = percent(x);
      barrier.style.top = percent(y);
      // Drawn for a piece moving right, which is how the player in corner 0 enters.
      barrier.style.transform = `translate(-50%, -50%) rotate(${corner * 90}deg)`;
      this.element.append(barrier);
    }
  }

  /** Stars around the pieces that stand on safe squares. */
  showStars(points) {
    this.element.querySelectorAll('.star').forEach((star) => star.remove());
    for (const { x, y } of points) {
      const star = document.createElement('img');
      star.className = 'star';
      star.src = 'assets/safe.svg';
      star.alt = '';
      star.style.left = percent(x);
      star.style.top = percent(y);
      this.element.append(star);
    }
  }

  /** @param {import('./types.js').Placement[]} placements */
  settle(placements) {
    this.placed = placements;
    for (const p of placements) this.place(p.player, p.token, p.x, p.y, p.scale, p.count);
  }

  /** Position changes are animated only while gliding, so resizing the window never makes pieces drift. */
  glide(player, token, on) {
    this.pieces.get(`${player}-${token}`).classList.toggle('moving', on);
  }

  lift(player, token, up) {
    this.pieces.get(`${player}-${token}`).classList.toggle('lifted', up);
  }

  /** Lets the player pick from `tokens`, and marks where each (same order) would land. */
  offer(player, tokens, landings) {
    this.withdraw();
    for (const token of tokens) {
      const button = this.pieces.get(`${player}-${token}`);
      button.disabled = false;
      button.classList.add('movable');
    }
    this.targets = this.placed.filter((p) => p.player === player && tokens.includes(p.token))
      .concat(landings.map((p, i) => ({ ...p, token: tokens[i] })));
    for (const { x, y } of landings) {
      const mark = document.createElement('i');
      mark.className = 'landing';
      mark.style.left = percent(x);
      mark.style.top = percent(y);
      this.element.append(mark);
    }
  }

  withdraw() {
    this.targets = [];
    for (const button of this.pieces.values()) {
      button.disabled = true;
      button.classList.remove('movable');
    }
    this.element.querySelectorAll('.landing').forEach((mark) => mark.remove());
  }
}
