import { StrictMode, type ReactNode } from 'react'
import { createRoot } from 'react-dom/client'

import { App } from '@/app/App'
import { ErrorFallback, RootErrorBoundary } from '@/app/RootErrorBoundary'
import { reportError, startCrashReporting } from '@/bridge/crashReporting'
import { startShared, startStoreScreenshotsIfAsked } from '@/bridge/shared'
import { sessionLinkStorage, takeAddressLink } from '@/features/episode-link/link'
import { I18nProvider } from '@/i18n/I18nProvider'
import { applyDocumentLocale, detectLocale } from '@/i18n/locale'
import './index.css'

/*
 * Why: a share link's address (/e/<book>/<number>) is read before anything else, and the address goes back to the
 * root, so the shared library's resources, fetched relative to the page, and the app's history start from it.
 */
const addressLink = takeAddressLink(window.location, window.history, sessionLinkStorage(), Date.now())

// Why: before the shared app starts, so an error of its start is reported too.
const recordError = startCrashReporting(
  {
    PROD: import.meta.env.PROD,
    hostname: window.location.hostname,
    isStoreScreenshots: window.__storeScreenshots !== undefined,
  },
  __APP_VERSION__,
)

const locale = detectLocale()
applyDocumentLocale(locale)

const container = document.getElementById('root')
if (!container) throw new Error('index.html has no #root element')
const root = createRoot(container)

const render = (node: ReactNode) => {
  root.render(
    <StrictMode>
      <I18nProvider locale={locale}>{node}</I18nProvider>
    </StrictMode>,
  )
}

try {
  await startStoreScreenshotsIfAsked()
  startShared(recordError)
  render(
    <RootErrorBoundary>
      <App addressLink={addressLink} />
    </RootErrorBoundary>,
  )
} catch (error) {
  // Why: Koin failing to start happens before React renders, so the boundary can't catch it.
  console.error('The shared app failed to start', error)
  reportError(error)
  render(<ErrorFallback />)
}
