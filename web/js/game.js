/** Runs one game: asks the engine, plays back its events, and waits for the player. */
import { Board } from './board.js';

const $ = (id) => document.getElementById(id);
const title = (word) => word[0].toUpperCase() + word.slice(1);
const calm = matchMedia('(prefers-reduced-motion: reduce)');
/** `?speed=5` plays five times faster, for testing. */
const speed = Math.max(0.1, Number(new URLSearchParams(location.search).get('speed')) || 1);
const HOME = 57;

export class GameView {
  /** @param {{onSave: (save: string|null) => void, onOver: (names: {name: string, color: string}[]) => void}} hooks */
  constructor(hooks) {
    this.hooks = hooks;
    this.board = new Board($('board'));
    this.run = 0; // changes when a game starts or stops, so old loops end
    this.board.onPick = (_, token) => this.answer?.({ token });
    $('roll').addEventListener('click', () => this.answer?.({ roll: true }));
  }

  start(engine) {
    this.engine = engine;
    const state = engine.state();
    const people = state.seats.filter((s) => !s.isBot).length;
    this.names = state.seats.map((s) => (people === 1 && !s.isBot ? 'You' : title(s.color)));
    this.board.setUp(state.seats);
    this.board.settle(engine.placements());
    this.showDie(1);
    this.refresh();
    this.loop(++this.run);
  }

  stop() {
    this.run++;
    this.answer = null;
    this.board.withdraw();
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
    this.say(state.bank.length ? 'Six! Roll again' : `${this.whose(state.current)} turn. Roll the dice`);
    $('roll').disabled = false;
    await this.ask((a) => a.roll);
    $('roll').disabled = true;
  }

  async askForMove(state) {
    const moves = this.engine.legalMoves();
    const usable = [...new Set(moves.map((m) => m.die))];
    let die = Math.max(...usable);
    this.say(usable.length > 1 ? 'Pick a number, then a piece' : `Pick a piece to move ${die}`);
    const offer = () => {
      const now = moves.filter((m) => m.die === die);
      this.showBank(state.bank, usable, die, (value) => { die = value; offer(); });
      this.board.offer(
        state.current,
        now.map((m) => m.token),
        now.map((m) => this.engine.point(state.current, m.token, m.to)),
      );
    };
    offer();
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
          this.showBank(this.bank, [], null);
          break;
        case 'turnBurned':
          this.bank = [];
          await this.announce(`Three sixes! ${you ? 'Your' : `${who}'s`} turn is burned`);
          break;
        case 'moved':
          await this.walk(e);
          break;
        case 'captured': {
          const p = this.engine.point(e.player, e.token, -1);
          this.board.glide(e.player, e.token, true);
          this.board.place(e.player, e.token, p.x, p.y);
          await this.announce(this.names[e.by] === 'You' ? `You captured ${who}!` : `${this.names[e.by]} captured ${you ? 'your piece' : who}!`);
          this.board.glide(e.player, e.token, false);
          break;
        }
        case 'gateOpened':
          this.refreshPlayers();
          await this.announce(`${you ? 'Your' : `${who}'s`} gate is open`);
          break;
        case 'reachedHome':
          await this.announce(`${you ? 'Your' : `${who}'s`} piece is home`);
          break;
        case 'numbersLost':
          await this.announce(`No move for ${e.values.join(' and ')}`, 750);
          break;
        case 'bonusRoll':
          await this.announce(`Bonus roll for ${you ? 'you' : who}`);
          break;
        case 'playerFinished':
          await this.announce(`${who} finished in place ${e.place}`);
          break;
      }
    }
  }

  async walk({ player, token, path }) {
    this.board.glide(player, token, true);
    this.board.lift(player, token, true);
    for (const position of path) {
      const p = this.engine.point(player, token, position);
      this.board.place(player, token, p.x, p.y, position === HOME ? 0.62 : 1);
      await this.wait(150);
    }
    this.board.lift(player, token, false);
    this.board.glide(player, token, false);
  }

  async rollTo(value) {
    if (!calm.matches) {
      $('roll').classList.add('rolling');
      for (let i = 0; i < 7; i++) {
        this.showDie(1 + ((value + i * 2 + 1) % 6));
        await this.wait(60);
      }
      $('roll').classList.remove('rolling');
    }
    this.showDie(value);
    await this.wait(300);
  }

  // ---- drawing

  refresh() {
    const state = this.engine.state();
    this.bank = [...state.bank];
    this.showBank(state.bank, [], null);
    this.refreshPlayers();
    $('roll').disabled = true;
    if (state.isBotTurn) this.say(`${this.names[state.current]} is playing`);
  }

  refreshPlayers() {
    const state = this.engine.state();
    $('players').replaceChildren(...state.seats.map((seat, i) => {
      const item = document.createElement('li');
      item.className = `player ${seat.color}`;
      const active = i === state.current && state.phase !== 'OVER';
      if (active) item.setAttribute('aria-current', 'true');
      const open = state.captures[i] > 0;
      const home = state.positions[i].filter((p) => p === HOME).length;
      const name = document.createElement('strong');
      name.textContent = this.names[i];
      const pips = document.createElement('span');
      pips.className = 'pips';
      pips.setAttribute('role', 'img');
      pips.setAttribute('aria-label', `${home} of 4 home`);
      for (let k = 0; k < 4; k++) pips.append(Object.assign(document.createElement('b'), { className: k < home ? 'in' : '' }));
      const detail = document.createElement('span');
      detail.className = 'detail';
      detail.append(image(open ? 'gate_open' : 'gate_locked', ''), open ? 'Gate open' : 'No kill yet');
      item.append(image(`piece_${seat.color}`, ''), name, pips, detail);
      return item;
    }));
  }

  showBank(bank, usable, selected, onSelect) {
    const chosen = bank.indexOf(selected); // with two equal numbers, only one is about to be spent
    $('bank').replaceChildren(...bank.map((value, i) => {
      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'number';
      button.disabled = !usable.includes(value);
      button.setAttribute('aria-pressed', String(i === chosen));
      button.append(image(`die_${value}`, `Use ${value}`));
      button.addEventListener('click', () => onSelect?.(value));
      return button;
    }));
  }

  showDie(value) {
    $('roll').querySelector('img').src = `assets/die_${value}.svg`;
  }

  say(text) {
    $('status').textContent = text;
  }

  async announce(text, time = 1000) {
    this.say(text);
    $('status').classList.add('loud');
    await this.wait(time);
    $('status').classList.remove('loud');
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
