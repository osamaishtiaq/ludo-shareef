/** The settings page and "How to play". The rules and their wording come from the engine (core RuleBook). */
import { describeRules, ruleOptions } from '../engine/ludo-core.mjs';
import { store } from './store.js';

const RULES = 'ludo-shareef.rules-off'; // ids that are off, so an option added later starts on
const FACE = 'ludo-shareef.face-players';

/** @param {string[]} options ids of the options that are on */
export function showRules(options) {
  document.getElementById('rules-list').replaceChildren(...describeRules(options).flatMap(({ title, body }) => [
    Object.assign(document.createElement('dt'), { textContent: title }),
    Object.assign(document.createElement('dd'), { textContent: body }),
  ]));
  document.getElementById('rules').showModal();
}

export function buildSettings(ruleArea, deviceArea) {
  const off = new Set((store.read(RULES) ?? '').split(',').filter(Boolean));
  const options = ruleOptions();
  // People sit around a touch screen on a table, but not around a computer, so there the setting is not offered.
  const canLieFlat = matchMedia('(any-pointer: coarse)').matches;
  deviceArea.hidden = !canLieFlat;
  let facePlayers = (store.read(FACE) ?? String(matchMedia('(pointer: coarse)').matches)) === 'true';

  const rows = new Map(options.map((option) => [option.id, setting(option.title, !off.has(option.id), option.on, option.off, (on) => {
    on ? off.delete(option.id) : off.add(option.id);
    store.write(RULES, [...off].join(','));
    greyOut();
  })]));
  // An option that depends on one that is off changes nothing, so it cannot be switched.
  const greyOut = () => options.forEach(({ id, needs }) => {
    rows.get(id).querySelector('input').disabled = Boolean(needs) && off.has(needs);
  });
  ruleArea.append(...rows.values());
  greyOut();
  deviceArea.append(setting(
    'Turn dice to face each player (2+ people)',
    facePlayers,
    'Your dice turn towards your side of the table. Playing alone against the computer, everything stays upright.',
    'Everything stays upright, for passing the device around.',
    (on) => { facePlayers = on; store.write(FACE, String(on)); },
  ));

  return {
    /** Ids of the rule options that are on, for the next game. */
    get rules() { return options.map((o) => o.id).filter((id) => !off.has(id)); },
    get facePlayers() { return canLieFlat && facePlayers; },
  };
}

function setting(title, isOn, whenOn, whenOff, onChange) {
  const row = document.createElement('div');
  row.className = 'setting';
  const label = document.createElement('label');
  label.className = 'switch';
  const input = Object.assign(document.createElement('input'), { type: 'checkbox', checked: isOn });
  input.setAttribute('role', 'switch');
  label.append(Object.assign(document.createElement('span'), { textContent: title }), input);

  const tip = document.createElement('div');
  tip.className = 'tip';
  tip.popover = 'auto'; // closes on Escape or a tap elsewhere
  const help = Object.assign(document.createElement('button'), { type: 'button', className: 'help', textContent: '?' });
  help.setAttribute('aria-label', `What does this do? ${title}`);
  help.popoverTargetElement = tip;

  const explain = () => tip.replaceChildren(
    ...[['On', whenOn, input.checked], ['Off', whenOff, !input.checked]].flatMap(([choice, text, now]) => [
      Object.assign(document.createElement('strong'), { textContent: now ? `${choice} (now)` : choice }),
      Object.assign(document.createElement('p'), { textContent: text }),
    ]),
  );
  tip.addEventListener('toggle', (event) => {
    if (event.newState !== 'open') return;
    const at = help.getBoundingClientRect();
    const box = tip.getBoundingClientRect();
    const above = at.top - box.height - 8;
    tip.style.top = `${above > 8 ? above : at.bottom + 8}px`;
    tip.style.left = `${Math.max(12, Math.min(at.right, innerWidth - 12) - box.width)}px`;
  });
  input.addEventListener('change', () => { onChange(input.checked); explain(); });
  explain();
  row.append(label, help, tip);
  return row;
}
