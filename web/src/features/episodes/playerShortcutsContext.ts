import { createContext } from 'react'

import type { EpisodePlayerShortcut } from './model'

/** The player's shortcuts that work in the layout on screen, for its buttons to show their keys; empty off its page. */
export const PlayerShortcutsContext = createContext<readonly EpisodePlayerShortcut[]>([])
