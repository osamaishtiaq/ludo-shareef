/** Runs one game: asks the engine, plays back its events, and waits for the player. */
import { dieGroups, facing } from '../engine/ludo-core.mjs';
import { Board } from './board.js';
import { layOut } from './layout.js';

const $ = (id) => document.getElementById(id);
const title = (word) => word[0].toUpperCase() + word.slice(1);
const calm = matchMedia('(prefers-reduced-motion: reduce)');
/** `?speed=5` plays five times faster, for testing. */
const speed = Math.max(0.1, Number(new URLSearchParams(location.search).get('speed')) || 1);
const HOME = 57;
const COLUMN_FIRST = 52;
/** Loaded up front, so a die is never blank while its picture arrives. */
const faces = ['ready', 1, 2, 3, 4, 5, 6].map((face) => image(`die_${face}`, ''));

export class GameView {
  /** @param {{onSave: (save: string|null) => void, facePlayers: () => boolean, onOver: (names: {name: string, color: string}[]) => void}} hooks */
  constructor(hooks) {
    this.hooks = hooks;
    this.board = new Board($('board'));
    this.faces = faces;
    this.run = 0; // changes when a game starts or stops, so old loops end
    this.board.onPick = (token) => this.answer?.({ token });
    new ResizeObserver(() => this.arrange()).observe($('game'));
  }

  start(engine) {
    this.engine = engine;
    const state = engine.state();
    const people = state.seats.filter((s) => !s.isBot).length;
    this.names = state.seats.map((s) => (people === 1 && !s.isBot ? 'You' : title(s.color)));
    this.facePlayers = people > 1 && this.hooks.facePlayers();
    this.board.setUp(state.seats, state.turns);
    this.board.settle(engine.placements());
    this.face = 'ready';
    this.setUpStations(state.seats);
    this.refresh();
    this.loop(++this.run);
  }

  stop() {
    this.run++;
    this.answer = null;
    this.board.withdraw();
    document.querySelector('.flash')?.remove();
  }

  async loop(run) {
    const live = () => run === this.run;
    while (live()) {
      const state = this.engine.state();
      if (state.phase === 'OVER') {
        this.hooks.onSave(null);
        this.hooks.onOver(state.ranking.map((p) => ({ name: this.names[p], color: state.seats[p].color })));
        return;
      }
      let events;
      if (state.phase === 'ROLL') {
        if (state.isBotTurn) await this.wait(450);
        else await this.askForRoll(state);
        if (!live()) return;
        events = this.engine.roll();
      } else {
        const forced = this.engine.forcedMove();
        let move;
        if (state.isBotTurn) {
          await this.wait(500);
          move = this.engine.botMove();
        } else if (forced) {
          await this.wait(350);
          move = forced;
        } else {
          move = await this.askForMove(state);
        }
        if (!live()) return;
        events = this.engine.move(move.token, move.die);
      }
      this.hooks.onSave(this.engine.save());
      await this.play(events, live);
      if (!live()) return;
      this.board.settle(this.engine.placements());
      this.refresh();
    }
  }

  // ---- asking the player

  async askForRoll(state) {
    this.say(state.sixesInARow ? 'Six! Roll again' : `${this.whose(state.current)} turn. Roll the dice`);
    this.showDice({ canRoll: true });
    this.stations[state.current].querySelector('.roll').focus({ preventScroll: true });
    await this.ask((a) => a.roll);
    this.showDice();
  }

  async askForMove(state) {
    const moves = this.engine.legalMoves();
    const usable = [...new Set(moves.map((m) => m.die))];
    let die = Math.max(...usable);
    this.say(usable.length > 1 ? 'Pick a number, then a piece' : `Pick a piece to move ${die}`);
    const offer = () => {
      const now = this.engine.choices(die);
      this.showDice({ usable, selected: die, onSelect: (value) => { die = value; offer(); } });
      this.board.offer(
        state.current,
        now.map((m) => m.token),
        now.map((m) => this.engine.point(state.current, m.token, m.to)),
      );
    };
    offer();
    document.querySelector('.piece.movable').focus({ preventScroll: true });
    const answer = await this.ask((a) => moves.some((m) => m.token === a.token && m.die === die));
    this.board.withdraw();
    return { token: answer?.token, die };
  }

  /** Resolves with the first answer that `accepts` likes. */
  ask(accepts) {
    return new Promise((resolve) => {
      this.answer = (a) => {
        if (!accepts(a)) return;
        this.answer = null;
        resolve(a);
      };
    });
  }

  // ---- playing back events

  async play(events, live) {
    for (const e of events) {
      if (!live()) return;
      const who = this.names[e.player];
      const you = who === 'You';
      switch (e.type) {
        case 'rolled':
          await this.rollTo(e.value);
          this.bank = [...(this.bank ?? []), e.value];
          this.isRollPhase = false;
          this.showDice();
          break;
        case 'turnBurned':
          await this.announce(`Three sixes! ${you ? 'Your' : `${who}'s`} turn is burned`, '3 sixes: burned!');
          break;
        case 'moved':
          await this.walk(e);
          break;
        case 'captured': {
          const p = this.engine.point(e.player, e.token, -1);
          this.board.glide(e.player, e.token, true);
          this.board.place(e.player, e.token, p.x, p.y, p.scale);
          await this.announce(this.names[e.by] === 'You' ? `You captured ${who}!` : `${this.names[e.by]} captured ${you ? 'your piece' : who}!`, 'Captured!');
          this.board.glide(e.player, e.token, false);
          break;
        }
        case 'gateOpened':
          this.refreshPlayers();
          await this.announce(`${you ? 'Your' : `${who}'s`} gate is open`, 'Gate open');
          break;
        case 'sentBack': {
          const p = this.engine.point(e.player, e.token, -1);
          this.board.glide(e.player, e.token, true);
          this.board.place(e.player, e.token, p.x, p.y, p.scale);
          await this.announce(`Everyone is stuck. One of ${you ? 'your' : `${who}'s`} pieces goes back to the yard`, 'Stuck: one goes back');
          this.board.glide(e.player, e.token, false);
          break;
        }
        case 'reachedHome':
          await this.announce(`${you ? 'Your' : `${who}'s`} piece is home`, 'Home!');
          break;
        case 'numbersLost':
          // A computer without a move is routine: leave the die in view for a beat and carry on.
          await this.announce(
            `No move for ${e.values.join(' and ')}`,
            this.engine.state().seats[e.player].isBot ? null : 'No move',
            600,
          );
          break;
        case 'bonusRoll':
          await this.announce(`Bonus roll for ${you ? 'you' : who}`, '+1 roll');
          break;
        case 'playerFinished':
          await this.announce(`${who} finished in place ${e.place}`, ['1st!', '2nd!', '3rd!'][e.place - 1]);
          break;
      }
    }
  }

  async walk({ player, token, path }) {
    this.board.glide(player, token, true);
    this.board.lift(player, token, true);
    for (const position of path) {
      const p = this.engine.point(player, token, position);
      this.board.place(player, token, p.x, p.y, p.scale);
      await this.wait(150);
    }
    this.board.lift(player, token, false);
    this.board.glide(player, token, false);
  }

  async rollTo(value) {
    if (!calm.matches) {
      this.showDice({ rolling: true });
      for (let i = 0; i < 7; i++) {
        this.showFace(1 + ((value + i * 2 + 1) % 6));
        await this.wait(60);
      }
    }
    this.showDice();
    this.showFace(value);
    await this.wait(300);
  }

  // ---- drawing

  refresh() {
    const state = this.engine.state();
    this.bank = [...state.bank];
    this.isRollPhase = state.phase === 'ROLL';
    this.face = 'ready'; // so an old number is never taken for a new one
    this.current = state.current;
    this.board.showStars(this.engine.coveredStars());
    this.refreshPlayers();
    this.showDice();
    if (state.isBotTurn) this.say(`${this.names[state.current]} is playing`);
  }

  /** One station beside each yard: who it is, how they are doing, and their dice on their turn. */
  setUpStations(seats) {
    this.stations = seats.map((seat) => {
      const station = document.createElement('section');
      station.className = 'station';
      const identity = document.createElement('div');
      identity.className = 'identity';
      identity.setAttribute('role', 'img');
      const dice = document.createElement('div');
      dice.className = 'dice';
      station.append(identity, dice);
      // While it is time to roll, a tap anywhere in the player's corner rolls the die.
      station.addEventListener('click', () => station.querySelector('.roll:enabled') && this.answer?.({ roll: true }));
      station.corner = seat.corner;
      return station;
    });
    $('stations').replaceChildren(...this.stations);
  }

  refreshPlayers() {
    const state = this.engine.state();
    state.seats.forEach((seat, i) => {
      const open = state.gatesOpen[i];
      const home = state.positions[i].filter((p) => p === HOME).length;
      const identity = this.stations[i].querySelector('.identity');
      identity.setAttribute('aria-label', `${this.names[i]}, ${state.killToEnterHome ? (open ? 'gate open, ' : 'no capture yet, ') : ''}${home} of 4 home`);
      const medal = image(open ? 'medal_won' : 'medal_empty', '');
      medal.className = 'medal';
      const pips = document.createElement('span');
      pips.className = 'pips';
      for (let k = 0; k < 4; k++) pips.append(Object.assign(document.createElement('b'), { className: k < home ? 'in' : '' }));
      identity.replaceChildren(image(`piece_${seat.color}`, ''), ...(state.killToEnterHome ? [medal] : []), pips);
    });
    this.board.showGates(!state.killToEnterHome ? [] : state.seats.map((seat, i) => ({
      ...this.engine.point(i, 0, COLUMN_FIRST), corner: seat.corner, open: state.gatesOpen[i],
    })));
  }

  /** Dice for the current player only: the banked numbers, and the die while they are still rolling. */
  showDice({ canRoll = false, rolling = false, usable = [], selected = null, onSelect } = {}) {
    const groups = dieGroups(this.bank);
    const chosen = groups.findIndex((g) => g.value === selected); // with two equal numbers, only one is about to be spent
    const dice = groups.map(({ value, count }, i) => {
      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'number';
      button.disabled = !usable.includes(value);
      button.setAttribute('aria-pressed', String(i === chosen));
      button.append(image(`die_${value}`, count > 1 ? `Use ${value}, ${count} left` : `Use ${value}`));
      if (count > 1) button.dataset.count = `×${count}`;
      button.addEventListener('click', () => onSelect?.(value));
      return button;
    });
    if (this.isRollPhase) {
      const roll = document.createElement('button');
      roll.type = 'button';
      roll.className = rolling ? 'roll rolling' : 'roll';
      roll.disabled = !canRoll;
      roll.setAttribute('aria-label', 'Roll');
      roll.append(image(`die_${this.face}`, ''));
      dice.push(roll);
    }
    this.stations.forEach((station, i) => {
      station.toggleAttribute('data-active', i === this.current);
      station.querySelector('.dice').replaceChildren(...(i === this.current ? dice : []));
    });
    this.board.showTurn(this.stations[this.current].corner);
    this.arrange();
  }

  showFace(value) {
    this.face = value;
    const die = document.querySelector('.roll img');
    if (die) die.src = `assets/die_${value}.svg`;
  }

  arrange() {
    if (!this.stations) return;
    layOut($('game'), {
      board: $('board'),
      menu: $('menu'),
      stations: this.stations.map((element) => ({
        element, corner: element.corner, dice: element.querySelector('.dice').childElementCount,
      })),
    }, this.facePlayers);
  }

  say(text) {
    $('status').textContent = text;
  }

  /** `sentence` is for screen readers; `flash` is a word or two shown over the board. */
  async announce(sentence, flash, time = 850) {
    this.say(sentence);
    let box = null;
    if (flash) {
      box = document.createElement('p');
      box.className = 'flash';
      box.setAttribute('aria-hidden', 'true');
      box.textContent = flash;
      const angle = this.facePlayers ? facing(this.stations[this.current].corner) : 0;
      box.style.transform = `translate(-50%, -50%) rotate(${angle}deg)`;
      $('board').append(box);
    }
    await this.wait(time);
    box?.remove();
  }

  whose(player) {
    return this.names[player] === 'You' ? 'Your' : `${this.names[player]}'s`;
  }

  wait(ms) {
    return new Promise((resolve) => setTimeout(resolve, ms / speed));
  }
}

function image(name, alt) {
  const img = document.createElement('img');
  img.src = `assets/${name}.svg`;
  img.alt = alt;
  return img;
}
