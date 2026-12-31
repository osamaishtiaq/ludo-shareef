/** Draws pieces on the board. Knows positions on screen, not rules. */

const SQUARE = 40;
const FRAME = 24;
const FULL = 15 * SQUARE + 2 * FRAME;
const percent = (squares) => `${((FRAME + squares * SQUARE) / FULL) * 100}%`;

export class Board {
  /** @param {HTMLElement} element */
  constructor(element) {
    this.element = element;
    this.pieces = new Map();
    this.onPick = null;
  }

  /** @param {import('./types.js').Seat[]} seats */
  setUp(seats) {
    this.element.replaceChildren();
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
        button.addEventListener('click', () => this.onPick?.(player, token));
        this.element.append(button);
        this.pieces.set(`${player}-${token}`, button);
      }
    });
  }

  place(player, token, x, y, scale = 1) {
    const { style } = this.pieces.get(`${player}-${token}`);
    style.left = percent(x);
    style.top = percent(y);
    style.setProperty('--scale', scale);
  }

  /** @param {import('./types.js').Placement[]} placements */
  settle(placements) {
    for (const p of placements) this.place(p.player, p.token, p.x, p.y, p.scale);
  }

  /** Position changes are animated only while gliding, so resizing the window never makes pieces drift. */
  glide(player, token, on) {
    this.pieces.get(`${player}-${token}`).classList.toggle('moving', on);
  }

  lift(player, token, up) {
    this.pieces.get(`${player}-${token}`).classList.toggle('lifted', up);
  }

  /** Lets the player pick from `tokens`, and marks where each would land. */
  offer(player, tokens, landings) {
    this.withdraw();
    for (const token of tokens) {
      const button = this.pieces.get(`${player}-${token}`);
      button.disabled = false;
      button.classList.add('movable');
    }
    for (const { x, y } of landings) {
      const mark = document.createElement('i');
      mark.className = 'landing';
      mark.style.left = percent(x);
      mark.style.top = percent(y);
      this.element.append(mark);
    }
  }

  withdraw() {
    for (const button of this.pieces.values()) {
      button.disabled = true;
      button.classList.remove('movable');
    }
    this.element.querySelectorAll('.landing').forEach((mark) => mark.remove());
  }
}
