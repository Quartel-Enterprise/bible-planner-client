/** The keys that type nothing, by the names the shared shortcuts give them. */
export const NAMED_KEYS: Readonly<Record<string, string>> = {
  ' ': 'space',
  ArrowLeft: 'left',
  ArrowRight: 'right',
  ArrowUp: 'up',
  ArrowDown: 'down',
  Home: 'home',
  End: 'end',
}

/** Where Space keeps its own meaning (pressing a button, typing), so it doesn't play or pause. */
const SPACE_OWNERS =
  'input, textarea, select, button, a[href], [role="button"], [role="option"], [role="switch"], [role="radio"], [role="tab"], [contenteditable="true"]'

/** Where the arrows, Home and End keep their own meaning (the position slider, a list's focus, a segmented switch). */
const ARROW_OWNERS =
  'input, textarea, select, [role="option"], [role="radio"], [role="slider"], [role="tab"], [contenteditable="true"]'

/**
 * Where a character is typed rather than a command. Why: the position slider, a range input, keeps the focus after a
 * drag and takes no characters, so the letters still work from it.
 */
const TYPING_OWNERS = 'input:not([type="range"]), textarea, select, [contenteditable="true"]'

/**
 * The key pressed, as the shared shortcuts name it ("k", "shift+n", "?", "left"), or null for one that is never the
 * player's. It goes by the character typed, not by the key's place, so "?" and "<" work on any keyboard.
 */
export function pressedKey(event: KeyboardEvent): string | null {
  if (event.isComposing || event.metaKey) return null
  const hasCommand = event.ctrlKey || event.altKey
  const named = NAMED_KEYS[event.key]
  if (named !== undefined) return hasCommand ? null : event.shiftKey ? `shift+${named}` : named
  // Why: AltGr, which Windows reports as Ctrl and Alt together, types some of the characters ("?" on ABNT2 laptops).
  if ((hasCommand && !event.getModifierState('AltGraph')) || event.key.length !== 1) return null
  if (!/\p{L}/u.test(event.key)) return event.key
  const letter = event.key.toLowerCase()
  return event.shiftKey ? `shift+${letter}` : letter
}

/**
 * A player's position slider, whose left and right arrows are the player's: they skip seconds, as a video site's do,
 * rather than step the slider.
 */
const SEEK_SLIDER = '[data-seek-slider]'

/** Whether the focused control does something of its own with the key, so it isn't the player's. */
export function isKeyOwned(key: string, target: Element | null): boolean {
  const name = key.replace(/^shift\+/, '')
  if ((name === 'left' || name === 'right') && target?.matches(SEEK_SLIDER) === true) return false
  const owners = name === 'space' ? SPACE_OWNERS : Object.values(NAMED_KEYS).includes(name) ? ARROW_OWNERS : TYPING_OWNERS
  return target?.closest(owners) != null
}

// Why: not instanceof, which is false for the elements of a Picture-in-Picture window, made by its own Element.
export function elementOf(target: EventTarget | null): Element | null {
  return target && 'closest' in target ? (target as Element) : null
}
