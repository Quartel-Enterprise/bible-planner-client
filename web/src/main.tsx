import { StrictMode, type ReactNode } from 'react'
import { createRoot } from 'react-dom/client'

import { App } from '@/app/App'
import { OpenElsewhereScreen } from '@/app/OpenElsewhereScreen'
import { ErrorFallback, RootErrorBoundary } from '@/app/RootErrorBoundary'
import { startAnalytics } from '@/bridge/analytics'
import { reportCaughtError, startCrashReporting } from '@/bridge/crashReporting'
import { startShared, startStoreScreenshotsIfAsked } from '@/bridge/shared'
import { ownTab, waitForDatabase } from '@/bridge/tabLock'
import { LoadingState } from '@/components/LoadingState'
import { sessionLinkStorage, takeAddressLink } from '@/features/episode-link/link'
import { takeTestAccount } from '@/features/login/testAccount'
import { NewVersionBanner } from '@/features/new-version/NewVersionBanner'
import { I18nProvider } from '@/i18n/I18nProvider'
import { applyDocumentLocale, detectLocale } from '@/i18n/locale'
import './index.css'

// Why: taken before a share link's address goes back to the root, which drops the campaign Analytics reads from it.
const openedAt = new URL(window.location.href)

// Why: only the dev server signs in to a test account, so no other page reads or changes its address for one.
const testAccount = __DEV_SERVER__ ? takeTestAccount(window.location, window.history) : null

/*
 * Why: a share link's address (/e/<book>/<number>) is read before anything else, and the address goes back to the
 * root, so the shared library's resources, fetched relative to the page, and the app's history start from it.
 */
const addressLink = takeAddressLink(window.location, window.history, sessionLinkStorage(), Date.now())

const pageEnv = {
  PROD: import.meta.env.PROD,
  hostname: window.location.hostname,
  isStoreScreenshots: window.__storeScreenshots !== undefined,
}

// Why: before startShared, so an error of that start is reported too. One thrown while the modules above load isn't.
const isReportingErrors = startCrashReporting(pageEnv, __APP_VERSION__)
// Why: before startShared, whose events and user properties it takes.
startAnalytics(pageEnv, openedAt)

const locale = detectLocale()
applyDocumentLocale(locale)

const container = document.getElementById('root')
if (!container) throw new Error('index.html has no #root element')
const root = createRoot(container)

const render = (node: ReactNode) => {
  root.render(
    <StrictMode>
      <I18nProvider locale={locale}>
        {node}
        {/* Why: outside the app, so an old tab that failed to start or crashed is offered the new version too. */}
        <NewVersionBanner
          currentVersion={__APP_VERSION__}
          isEnabled={import.meta.env.PROD}
          onReload={() => {
            window.location.reload()
          }}
        />
      </I18nProvider>
    </StrictMode>,
  )
}

try {
  // Why: before startShared, which opens the database.
  render(<LoadingState />)
  await ownTab(
    (takeOver) => {
      render(
        <OpenElsewhereScreen
          onTakeOver={() => {
            render(<LoadingState />)
            takeOver()
          }}
        />,
      )
    },
    // Why: a reload is what ends everything that writes (the worker, sync), and the new page finds the tab taken.
    () => {
      window.location.reload()
    },
  )
  await waitForDatabase(() => {
    render(<OpenElsewhereScreen />)
  })
  await startStoreScreenshotsIfAsked()
  startShared(isReportingErrors ? reportCaughtError : null, testAccount)
  render(
    <RootErrorBoundary>
      <App addressLink={addressLink} />
    </RootErrorBoundary>,
  )
} catch (error) {
  // Why: Koin failing to start happens before React renders, so the boundary can't catch it.
  console.error('The shared app failed to start', error)
  reportCaughtError(error)
  render(<ErrorFallback />)
}
