import { useState } from 'react'

/** A search text put in the field from outside it, such as a tapped suggestion; version tells two apart. */
export interface SearchFieldReplacement {
  version: number
  query: string
}

/*
 * Why: the search field keeps its own text, so a text put in it from outside (a tapped suggestion, or the spoken text
 * once a voice search ends) mounts a new field that starts from it. state is the screen's, null while it loads, and has
 * no voiceSearch where the screen has no voice search; replace puts a text in the field.
 */
export function useSearchFieldReplacement(state: { voiceSearch?: string; searchQuery: string } | null | undefined) {
  const [replacement, setReplacement] = useState<SearchFieldReplacement | null>(null)
  const [seenVoiceSearch, setSeenVoiceSearch] = useState(state?.voiceSearch)
  const replace = (query: string) => {
    setReplacement({ version: (replacement?.version ?? 0) + 1, query })
  }
  if (state && state.voiceSearch !== seenVoiceSearch) {
    setSeenVoiceSearch(state.voiceSearch)
    if (seenVoiceSearch === 'listening' && state.voiceSearch === 'hidden') replace(state.searchQuery)
  }
  return { replacement, replace }
}
