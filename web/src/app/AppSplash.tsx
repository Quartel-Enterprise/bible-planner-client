import { useMessages } from '@/i18n/I18nProvider'

/*
 * Why: React's first render replaces index.html's splash before the shared back stack arrives, so this draws the same
 * one, with the styles that file holds, until there is a screen to show.
 */
export function AppSplash() {
  const strings = useMessages()
  return (
    <div id="splash" role="status" aria-label={strings.loading}>
      <img src="/logo.svg" alt="" />
      <div />
    </div>
  )
}
