import type { EpisodePlayerMessages, EpisodePlayerShortcutKey } from '@/i18n/messages'
import { NAMED_KEYS } from '@/lib/playerKeys'
import type { EpisodePlayerShortcut } from './model'

const DIGITS_KEY_TEXT = '0–9'

/** What this page can do with the player in the layout on screen. */
export interface ShortcutSupport {
  readonly hasFullScreen: boolean
  readonly hasTheater: boolean
  readonly hasVolume: boolean
}

/** The shortcuts that work in the layout on screen: what the keys do and what the list shows. */
export function supportedShortcuts(
  shortcuts: readonly EpisodePlayerShortcut[],
  { hasFullScreen, hasTheater, hasVolume }: ShortcutSupport,
): readonly EpisodePlayerShortcut[] {
  const unsupported = new Set<EpisodePlayerShortcutKey>()
  if (!hasFullScreen) unsupported.add('full_screen')
  if (!hasTheater) unsupported.add('theater_mode')
  if (!hasVolume) unsupported.add('volume_up').add('volume_down')
  return shortcuts.filter(({ shortcut }) => !unsupported.has(shortcut as EpisodePlayerShortcutKey))
}

/** What opens, widens or lists something in the tab behind the Picture-in-Picture window, or may open its paywall. */
const TAB_SHORTCUTS: ReadonlySet<string> = new Set<EpisodePlayerShortcutKey>([
  'full_screen',
  'theater_mode',
  'minimize',
  'transcript',
  'shortcuts_list',
  'previous_episode',
])

/** The page's shortcuts that work in its Picture-in-Picture window too; a locked next episode isn't offered there. */
export function pictureInPictureShortcuts(
  shortcuts: readonly EpisodePlayerShortcut[],
  hasOpenNext: boolean,
): readonly EpisodePlayerShortcut[] {
  return shortcuts.filter(
    ({ shortcut }) => !TAB_SHORTCUTS.has(shortcut) && (shortcut !== 'next_episode' || hasOpenNext),
  )
}

/** A key as the list draws it: text on each cap, and what a screen reader says when that is a sign. */
export interface KeyCaps {
  readonly caps: readonly string[]
  readonly spoken: string | null
}

function capOf(key: string, strings: EpisodePlayerMessages): { cap: string; spoken: string | null } {
  switch (key) {
    case 'space':
      return { cap: strings.keyNames.space, spoken: null }
    case 'left':
      return { cap: '←', spoken: strings.keyNames.left }
    case 'right':
      return { cap: '→', spoken: strings.keyNames.right }
    case 'up':
      return { cap: '↑', spoken: strings.keyNames.up }
    case 'down':
      return { cap: '↓', spoken: strings.keyNames.down }
    case 'home':
      return { cap: 'Home', spoken: null }
    case 'end':
      return { cap: 'End', spoken: null }
    default:
      return { cap: key.toUpperCase(), spoken: null }
  }
}

export function keyCaps(key: string, strings: EpisodePlayerMessages): KeyCaps {
  const isShifted = key.startsWith('shift+')
  const { cap, spoken } = capOf(isShifted ? key.slice('shift+'.length) : key, strings)
  if (!isShifted) return { caps: [cap], spoken }
  return { caps: ['Shift', cap], spoken: spoken === null ? null : `Shift + ${spoken}` }
}

/** A key in a sentence or read out: "Shift + F", "Left arrow". */
export function keyText(key: string, strings: EpisodePlayerMessages): string {
  const { caps, spoken } = keyCaps(key, strings)
  return spoken ?? caps.join(' + ')
}

/** The caps of a shortcut that can't change; the ten digits are one, "0–9". */
export function shortcutCaps({ shortcut, keys }: EpisodePlayerShortcut, strings: EpisodePlayerMessages): readonly KeyCaps[] {
  if (shortcut === 'seek_to_percent') return [{ caps: [DIGITS_KEY_TEXT], spoken: strings.keyNames.digits }]
  return keys.map((key) => keyCaps(key, strings))
}

/** The key as aria-keyshortcuts names it, whatever the language: "Shift+ArrowLeft", "Space". */
export function ariaKey(key: string): string {
  const name = key.replace(/^shift\+/, '')
  const typed = Object.entries(NAMED_KEYS).find(([, named]) => named === name)?.[0] ?? name.toUpperCase()
  const spelled = typed === ' ' ? 'Space' : typed === '+' ? 'Plus' : typed
  return key.startsWith('shift+') ? `Shift+${spelled}` : spelled
}
