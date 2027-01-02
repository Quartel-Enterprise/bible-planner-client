import type { Connect, ViteDevServer } from 'vite'
import { describe, expect, it } from 'vitest'

import { sqliteWorker } from './sqlite-worker-plugin.ts'

const workerRequest = '/@fs/library/bibleplanner-sqlite-worker/worker.js?worker_file&type=module'

/** The URL the dev server looks up after the plugin's middleware saw a request for `url`. */
function rewrittenUrl(workerDirectory: string, url: string): string | undefined {
  const middlewares: Connect.NextHandleFunction[] = []
  const server = { middlewares: { use: (middleware: Connect.NextHandleFunction) => middlewares.push(middleware) } }
  const { configureServer } = sqliteWorker(workerDirectory)
  if (typeof configureServer !== 'function') throw new Error('The plugin has no configureServer')
  void configureServer.call({} as never, server as unknown as ViteDevServer)

  const request = { url } as unknown as Connect.IncomingMessage
  for (const middleware of middlewares) middleware(request, {} as never, () => undefined)
  return request.url
}

describe('sqliteWorker', () => {
  it('points a worker request at a Windows path, keeping the query', () => {
    expect(rewrittenUrl('C:\\dev\\app\\web-worker', workerRequest)).toBe(
      '/@fs/C:/dev/app/web-worker/worker.js?worker_file&type=module',
    )
  })

  it('does not double the leading slash of a macOS or Linux path', () => {
    expect(rewrittenUrl('/home/dev/app/web-worker', workerRequest)).toBe(
      '/@fs/home/dev/app/web-worker/worker.js?worker_file&type=module',
    )
  })

  it('escapes a percent sign of the path, which Vite would decode', () => {
    expect(rewrittenUrl('/home/dev/100%41/web-worker', workerRequest)).toBe(
      '/@fs/home/dev/100%2541/web-worker/worker.js?worker_file&type=module',
    )
  })

  it('leaves a backslash of the query alone', () => {
    expect(rewrittenUrl('/home/dev/web-worker', `${workerRequest}&name=a\\b`)).toBe(
      '/@fs/home/dev/web-worker/worker.js?worker_file&type=module&name=a\\b',
    )
  })

  it('leaves other requests alone', () => {
    expect(rewrittenUrl('/home/dev/web-worker', '/src/main.tsx')).toBe('/src/main.tsx')
  })
})
