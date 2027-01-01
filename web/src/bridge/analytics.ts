import {
  getGoogleAnalyticsClientId,
  initializeAnalytics,
  logEvent,
  setUserProperties,
  type Analytics,
} from 'firebase/analytics'

import { getFirebaseApp } from './firebaseApp'
import { isPublishedPage, type PublishedPageEnv } from './publishedPage'

type PageAddress = Pick<Location, 'origin' | 'pathname' | 'search'>

export type AnalyticsParams = Readonly<Record<string, unknown>>

/*
 * The events only the web has, which React logs itself. Each is declared in the shared AnalyticsEventNames.kt too, as
 * every event of the catalog is, which a test checks.
 */
export const WebEvent = {
  appErrorRetryClicked: 'app_error_retry_clicked',
  continueInAppClicked: 'continue_in_app_clicked',
  newVersionPromptDismissed: 'new_version_prompt_dismissed',
  newVersionPromptShown: 'new_version_prompt_shown',
  newVersionReloadClicked: 'new_version_reload_clicked',
  tabTakeOverClicked: 'tab_take_over_clicked',
} as const

// Why: the deployment's other addresses (*.pages.dev previews, a LAN preview) must not reach the product's reports.
const PUBLISHED_HOSTNAME = 'web.bibleplanner.app'

// Why: an ad blocker can stop gtag.js from ever answering, and the shared library waits for this id.
export const APP_INSTANCE_ID_TIMEOUT_MS = 3000

// Why: null where nothing is ever sent (see isPublishedPage), and where the SDK couldn't start.
let analytics: Analytics | null = null

/*
 * Why: GA reads the address with every event, and the app's may carry a sign in's code or token, so only the path and
 * the campaign parameters are sent.
 */
function cleanLocation({ origin, pathname, search }: PageAddress): string {
  const campaign = new URLSearchParams(
    [...new URLSearchParams(search)].filter(([key]) => key.startsWith('utm_') || key === 'gclid'),
  ).toString()
  return `${origin}${pathname}${campaign === '' ? '' : `?${campaign}`}`
}

/*
 * Why: Firebase only hands its config to gtag.js as an update, which leaves gtag reading the address from the page
 * itself, sign in code included. A `set` queued ahead of it covers every event. gtag.js reads its queue's entries as
 * `arguments` objects, so an array would be ignored.
 */
function queueGtagSet(params: AnalyticsParams) {
  const dataLayer = (Reflect.get(window, 'dataLayer') ?? []) as unknown[]
  Reflect.set(window, 'dataLayer', dataLayer)
  // eslint-disable-next-line @typescript-eslint/no-unused-vars -- the parameters only type the call
  function queue(..._command: unknown[]) {
    // eslint-disable-next-line prefer-rest-params
    dataLayer.push(arguments)
  }
  queue('set', params)
}

function applyUserProperties(target: Analytics, properties: Record<string, string | null>) {
  // Why: global, so the SDK sends no second config, which gtag.js answers with a page_view of its own.
  setUserProperties(target, properties, { global: true })
}

/** Starts Analytics on the published site. Everywhere else nothing of it loads and the events are dropped. */
export function startAnalytics(env: PublishedPageEnv, location: PageAddress = window.location) {
  if (!isPublishedPage(env) || env.hostname !== PUBLISHED_HOSTNAME) return
  try {
    queueGtagSet({ page_location: cleanLocation(location), send_page_view: false })
    analytics = initializeAnalytics(getFirebaseApp(), {
      config: {
        // Why: the shared library logs its own screen_view for each screen.
        send_page_view: false,
        // Why: the app shows no ads on the web, so nothing of a visit is used for them.
        allow_google_signals: false,
        allow_ad_personalization_signals: false,
      },
    })
    applyUserProperties(analytics, { platform: 'web' })
  } catch (error) {
    // Why: the page works without analytics, so a failure here must not stop it.
    console.warn('Analytics failed to start', error)
    analytics = null
  }
}

export function logAnalyticsEvent(name: string, params: AnalyticsParams = {}) {
  if (!analytics) return
  // Why: GA4's reports of a web stream name a screen by its page title.
  const screenName = name === 'screen_view' ? params.screen_name : undefined
  logEvent(analytics, name, typeof screenName === 'string' ? { ...params, page_title: screenName } : { ...params })
}

// Why: a Kotlin nullable also arrives as undefined.
export function setAnalyticsUserProperty(name: string, value: string | null | undefined) {
  if (analytics) applyUserProperties(analytics, { [name]: value ?? null })
}

/** GA's client id for this browser, the web's app instance id, or null where nothing is sent. */
export async function getAnalyticsAppInstanceId(): Promise<string | null> {
  if (!analytics) return null
  let timer: ReturnType<typeof setTimeout> | undefined
  const timeout = new Promise<null>((resolve) => {
    timer = setTimeout(resolve, APP_INSTANCE_ID_TIMEOUT_MS, null)
  })
  try {
    return await Promise.race([getGoogleAnalyticsClientId(analytics), timeout])
  } catch (error) {
    console.warn('Analytics gave no client id', error)
    return null
  } finally {
    clearTimeout(timer)
  }
}
