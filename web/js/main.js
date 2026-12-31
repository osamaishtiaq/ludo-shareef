import { newGame, restoreGame } from '../engine/ludo-core.mjs';
import { GameView } from './game.js';

const $ = (id) => document.getElementById(id);
const SAVE = 'ludo-shareef.game';
const FACE = 'ludo-shareef.face-players';
const SEATS = { 2: ['red', 'yellow'], 3: ['red', 'green', 'yellow'], 4: ['red', 'green', 'yellow', 'blue'] };

/** Storage can be blocked by the browser; the game still works, it just does not remember. */
const store = {
  read(key) { try { return localStorage.getItem(key); } catch { return null; } },
  write(key, value) {
    try { value === null ? localStorage.removeItem(key) : localStorage.setItem(key, value); } catch { /* not saved */ }
  },
};

const setup = $('setup');
const bots = { red: false, green: true, yellow: true, blue: true };

const view = new GameView({
  onSave: (save) => store.write(SAVE, save),
  facePlayers: () => $('face').checked,
  onOver(places) {
    $('result-title').textContent = places[0].name === 'You' ? 'You win!' : `${places[0].name} wins!`;
    $('ranking').replaceChildren(...places.map(({ name, color }) => {
      const item = document.createElement('li');
      const piece = document.createElement('img');
      piece.src = `assets/piece_${color}.svg`;
      piece.alt = '';
      item.append(piece, name);
      return item;
    }));
    $('result').returnValue = 'home';
    $('result').showModal();
  },
});

function showSeats() {
  const people = SEATS[setup.elements.count.value].filter((color) => !bots[color]).length;
  $('face-row').hidden = people < 2;
  $('seats').replaceChildren(...SEATS[setup.elements.count.value].map((color) => {
    const row = document.createElement('fieldset');
    row.className = 'seat';
    const legend = document.createElement('legend');
    const piece = document.createElement('img');
    piece.src = `assets/piece_${color}.svg`;
    piece.alt = '';
    legend.append(piece, color[0].toUpperCase() + color.slice(1));
    const segments = document.createElement('div');
    segments.className = 'segments';
    for (const isBot of [false, true]) {
      const label = document.createElement('label');
      const input = document.createElement('input');
      input.type = 'radio';
      input.name = `seat-${color}`;
      input.checked = bots[color] === isBot;
      input.addEventListener('change', () => { bots[color] = isBot; showSeats(); setup.elements[`seat-${color}`][isBot ? 1 : 0].focus(); });
      const text = document.createElement('span');
      text.textContent = isBot ? 'Computer' : 'Person';
      label.append(input, text);
      segments.append(label);
    }
    row.append(legend, segments);
    return row;
  }));
}

function goHome() {
  view.stop();
  const save = store.read(SAVE);
  $('resume').hidden = !(save && restoreGame(save));
  $('game').hidden = true;
  $('home').hidden = false;
}

function play(engine) {
  $('home').hidden = true;
  $('game').hidden = false;
  view.start(engine);
}

function startNew() {
  const colors = SEATS[setup.elements.count.value];
  play(newGame(colors, colors.map((c) => bots[c]), setup.elements.capture.checked, setup.elements.home.checked));
}

setup.addEventListener('submit', (event) => { event.preventDefault(); startNew(); });
$('count').addEventListener('change', showSeats);
$('paused').addEventListener('close', () => {
  const choice = $('paused').returnValue;
  $('paused').returnValue = '';
  if (choice === 'leave') goHome();
  if (choice === 'rules') $('rules').showModal();
});
// Sharing a touch screen on a table is common; sharing one mouse is not.
$('face').checked = (store.read(FACE) ?? String(matchMedia('(pointer: coarse)').matches)) === 'true';
$('face').addEventListener('change', () => store.write(FACE, String($('face').checked)));
$('resume').addEventListener('click', () => {
  const engine = restoreGame(store.read(SAVE) ?? '');
  engine ? play(engine) : goHome();
});
$('result').addEventListener('close', () => ($('result').returnValue === 'again' ? startNew() : goHome()));
document.querySelectorAll('[data-open]').forEach((button) =>
  button.addEventListener('click', () => $(button.dataset.open).showModal()));

showSeats();
goHome();
