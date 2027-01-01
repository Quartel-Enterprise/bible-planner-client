/** What decides whether this page is the published site, which reports its errors and may send analytics. */
export interface PublishedPageEnv {
  /** import.meta.env.PROD: false on the dev server. */
  readonly PROD: boolean
  readonly hostname: string
  /** Set by the captures that photograph a seeded page (see bridge/shared.ts). */
  readonly isStoreScreenshots: boolean
}

// Why: the hosts the shared library takes for a debug build (isDebugBuild), and the other ways to name this machine.
const localHostnames = new Set(['localhost', '127.0.0.1', '[::1]'])

/*
 * Why: only the published site reports, as only release builds do on the other platforms. The dev server, a
 * production build served on this machine (vite preview, the captures) and a seeded page would file their own errors
 * and events under the version people use.
 */
export function isPublishedPage(env: PublishedPageEnv): boolean {
  return env.PROD && !env.isStoreScreenshots && !localHostnames.has(env.hostname) && !env.hostname.endsWith('.localhost')
}
