import path from 'node:path'
import type { Plugin } from 'vite'

const sqliteWorkerSpecifier = 'bibleplanner-sqlite-worker/worker.js'

export const splitQuery = (url: string): [string, string] => {
  const queryStart = url.indexOf('?')
  return queryStart === -1 ? [url, ''] : [url.slice(0, queryStart), url.slice(queryStart)]
}

/*
 * Why: a Windows path has no leading slash and uses backslashes, and Vite answers /@fsC:\… with the app's index.html.
 * Vite decodes the URL, so a `%` of the path would be read as an escape.
 */
function devServerFileUrl(fileWithQuery: string): string {
  const [file, query] = splitQuery(fileWithQuery)
  return `/@fs/${encodeURI(file.replaceAll('\\', '/').replace(/^\/+/, ''))}${query}`
}

/*
 * Why: :core:provider:room starts its SQLite worker with new URL("bibleplanner-sqlite-worker/worker.js",
 * import.meta.url), a local npm package of that module. Vite reads that URL as a file next to the library, which
 * isn't there (the library's package.json leaves local npm packages out), so this points it at the worker's source
 * in the module.
 */
export function sqliteWorker(workerDirectory: string): Plugin {
  const worker = path.join(workerDirectory, 'worker.js')
  // Why: Vite asks for the worker as worker.js?worker_file&type=module, a query it still needs, so it is kept.
  const redirect = (id: string): string | null => {
    const [file, query] = splitQuery(id)
    return file.endsWith(sqliteWorkerSpecifier) ? worker + query : null
  }
  return {
    name: 'bibleplanner-sqlite-worker',
    // The production build resolves the worker entry through the plugins.
    resolveId: redirect,
    // The dev server rewrites the URL to /@fs/<library>/bibleplanner-sqlite-worker/worker.js and serves it as a file,
    // without asking the plugins, so the request is pointed at the worker's source before Vite looks it up.
    configureServer(server) {
      server.middlewares.use((request, _response, next) => {
        const target = request.url === undefined ? null : redirect(request.url)
        if (target !== null) request.url = devServerFileUrl(target)
        next()
      })
    },
  }
}
