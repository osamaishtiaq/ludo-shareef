import { newGame, restoreGame } from '../engine/ludo-core.mjs';
import { GameView } from './game.js';
import { buildSettings, showRules } from './settings.js';
import { store } from './store.js';

const $ = (id) => document.getElementById(id);
const SAVE = 'ludo-shareef.game';
const SEATS = { 2: ['red', 'yellow'], 3: ['red', 'green', 'yellow'], 4: ['red', 'green', 'yellow', 'blue'] };

const settings = buildSettings($('rule-settings'), $('device'));
const setup = $('setup');
const bots = { red: false, green: true, yellow: true, blue: true };

const view = new GameView({
  onSave: (save) => store.write(SAVE, save),
  facePlayers: () => settings.facePlayers,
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
    $('result').showModal();
  },
});

function showSeats() {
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
      input.addEventListener('change', () => { bots[color] = isBot; });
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
  play(newGame(colors, colors.map((c) => bots[c]), settings.rules));
}

setup.addEventListener('submit', (event) => { event.preventDefault(); startNew(); });
$('count').addEventListener('change', showSeats);
/**
 * Runs `act` with the value of the button pressed in a dialog. Not done on the dialog's close event, which can
 * arrive half a second late, when a new game may already have started.
 */
const onChoice = (dialog, act) => dialog.querySelector('form').addEventListener('submit', (event) => {
  event.preventDefault();
  dialog.close();
  act(event.submitter?.value);
});
onChoice($('paused'), (choice) => {
  if (choice === 'leave') goHome();
  if (choice === 'rules') showRules(view.engine.options());
});
onChoice($('result'), (choice) => (choice === 'again' ? startNew() : goHome()));
$('result').addEventListener('cancel', goHome); // Escape
const showSettings = (on) => {
  $('settings').hidden = !on;
  $('home').hidden = on;
  scrollTo(0, 0);
  $(on ? 'close-settings' : 'open-settings').focus();
};
$('open-settings').addEventListener('click', () => showSettings(true));
$('close-settings').addEventListener('click', () => showSettings(false));
document.querySelectorAll('[data-rules]').forEach((button) =>
  button.addEventListener('click', () => showRules(settings.rules)));
$('resume').addEventListener('click', () => {
  const engine = restoreGame(store.read(SAVE) ?? '');
  engine ? play(engine) : goHome();
});
document.querySelectorAll('[data-open]').forEach((button) =>
  button.addEventListener('click', () => $(button.dataset.open).showModal()));

showSeats();
goHome();
