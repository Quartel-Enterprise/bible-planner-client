import { useState, type CSSProperties } from 'react'

import { useMessages } from '@/i18n/I18nProvider'

/*
 * Why: React's first render replaces index.html's splash before the shared back stack arrives, so this draws the same
 * one, with the styles that file holds, until there is a screen to show.
 */
export function AppSplash() {
  const strings = useMessages()
  // Why: the same phase as the one index.html draws, so the bar doesn't jump back when this replaces it.
  const [delay] = useState(() => String(-(performance.now() % 1200)) + 'ms')
  return (
    <div id="splash" role="status" aria-label={strings.loading} style={{ '--splash-delay': delay } as CSSProperties}>
      <img src="/logo.svg" alt="" />
      <div />
    </div>
  )
}
