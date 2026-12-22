import { use } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayerShortcutKey } from '@/i18n/messages'
import { keyCaps } from './playerShortcuts'
import { PlayerShortcutsContext } from './playerShortcutsContext'

/** The first key of a shortcut, by its shared name; undefined with none, or where none works. */
export function useShortcutKey(shortcut: EpisodePlayerShortcutKey | undefined): string | undefined {
  return use(PlayerShortcutsContext).find((item) => item.shortcut === shortcut)?.keys[0]
}

/** The first key of a shortcut as a button or a menu shows it ("Shift+N"); undefined with none, or where none works. */
export function useShortcutText(shortcut: EpisodePlayerShortcutKey | undefined): string | undefined {
  const { episodePlayer: strings } = useMessages()
  const key = useShortcutKey(shortcut)
  return key === undefined ? undefined : keyCaps(key, strings).caps.join('+')
}
