/**
 * Picks the arrangement that gives the bigger board: controls below it, or beside it.
 * Same idea as android/.../ui/GameLayout.kt; see docs/architecture.md.
 */
const BELOW_CONTROLS = 262;
const GAP = 12;

export function arrange(width, height) {
  const panel = Math.min(340, Math.max(300, width * 0.28));
  const below = Math.min(width - 2 * GAP, height - BELOW_CONTROLS);
  const beside = Math.min(width - panel - 3 * GAP, height - 2 * GAP);
  const isBeside = beside > below;
  return { isBeside, panel, board: Math.max(200, Math.floor(isBeside ? beside : below)) };
}

export function keepArranged(element) {
  const update = () => {
    const box = element.getBoundingClientRect();
    if (!box.width) return;
    const { isBeside, panel, board } = arrange(box.width, box.height);
    element.classList.toggle('beside', isBeside);
    element.classList.toggle('tall', isBeside && box.height >= 640);
    element.classList.toggle('roomy', (isBeside && box.height >= 640) || (!isBeside && board >= 600 && box.height - board >= 330));
    element.style.setProperty('--board', `${board}px`);
    element.style.setProperty('--panel-width', `${panel}px`);
  };
  new ResizeObserver(update).observe(element);
}
