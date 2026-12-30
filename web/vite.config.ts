import fs from 'node:fs'
import path from 'node:path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { searchForWorkspaceRoot, type Connect, type Plugin } from 'vite'
import { defineConfig, type ViteUserConfig } from 'vitest/config'

import { readAppVersion } from './app-version.mjs'

const sqliteWorkerSpecifier = 'bibleplanner-sqlite-worker/worker.js'
const sqliteWorkerDirectory = path.resolve(import.meta.dirname, '../core/provider/room/web-worker')
const sharedLibraryDirectory = path.resolve(import.meta.dirname, '../shared/build/dist/js/productionLibrary')
// Why: the share card imports its logo from the module the native apps bundle it in.
const shareCardLogoDirectory = path.resolve(import.meta.dirname, '../feature/verse/share/src/commonMain/bundledFiles')

const splitQuery = (url: string): [string, string] => {
  const queryStart = url.indexOf('?')
  return queryStart === -1 ? [url, ''] : [url.slice(0, queryStart), url.slice(queryStart)]
}

/*
 * Why: :core:provider:room starts its SQLite worker with new URL("bibleplanner-sqlite-worker/worker.js",
 * import.meta.url), a local npm package of that module. Vite reads that URL as a file next to the library, which
 * isn't there (the library's package.json leaves local npm packages out), so this points it at the worker's source
 * in the module.
 */
function sqliteWorker(): Plugin {
  const worker = path.join(sqliteWorkerDirectory, 'worker.js')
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
        if (target !== null) request.url = `/@fs${target}`
        next()
      })
    },
  }
}

/*
 * Why: Cloudflare Pages answers a folder of public/ with its index.html, while the dev and preview servers answer it
 * with the app, so /download wouldn't open the download page here.
 */
function publicFolderPages(): Plugin {
  const servePagesOf =
    (directory: string): Connect.NextHandleFunction =>
    (request, response, next) => {
      const [pathname, query] = splitQuery(request.url ?? '')
      // Why: a request with an extension is a file, and checking the disk for each module the app loads is wasted.
      if (pathname !== '/' && path.posix.extname(pathname) === '') {
        const page = path.posix.join(pathname, 'index.html')
        if (fs.existsSync(path.join(directory, page))) {
          // Why: Cloudflare Pages redirects to the folder's address, which the page's relative links resolve from.
          if (!pathname.endsWith('/')) {
            // Why: joined from the root, so an address starting with // can't redirect to another host.
            response.writeHead(308, { Location: path.posix.join('/', pathname, '/') + query })
            response.end()
            return
          }
          request.url = page + query
        }
      }
      next()
    }
  return {
    name: 'bibleplanner-public-folder-pages',
    configureServer(server) {
      if (server.config.publicDir !== '') server.middlewares.use(servePagesOf(server.config.publicDir))
    },
    configurePreviewServer(server) {
      server.middlewares.use(servePagesOf(path.resolve(server.config.root, server.config.build.outDir)))
    },
  }
}

/*
 * Why: the build reads a module without the source map next to it, so an error of the shared library would be filed
 * at a line of its generated JavaScript. Handing over each module's own map lets the site's maps reach the Kotlin
 * files.
 */
function sharedLibrarySourceMaps(): Plugin {
  return {
    name: 'bibleplanner-shared-library-source-maps',
    apply: 'build',
    load(id) {
      const [file] = splitQuery(id)
      const map = `${file}.map`
      if (!file.startsWith(sharedLibraryDirectory) || !file.endsWith('.mjs') || !fs.existsSync(map)) return null
      return { code: fs.readFileSync(file, 'utf8'), map: fs.readFileSync(map, 'utf8') }
    },
  }
}

const localPropertiesFile = path.resolve(import.meta.dirname, '../local.properties')

/*
 * Why: the other platforms read the App Check debug token from local.properties, which start-task copies into each
 * worktree, so the dev server takes it from there too unless web/.env.development.local or the shell sets one.
 */
function useLocalDebugToken() {
  if (process.env.VITE_APPCHECK_DEBUG_TOKEN !== undefined || !fs.existsSync(localPropertiesFile)) return
  // Why: read as Gradle and scripts/setup-local-app-check.sh read it, the last line winning and `=` or `:` with spaces
  // around it, so the dev server sends the token the script registered.
  const token = fs
    .readFileSync(localPropertiesFile, 'utf8')
    .split(/\r?\n/)
    .map((entry) => /^\s*APP_CHECK_DEBUG_TOKEN\s*[=:]\s*(.*)$/.exec(entry)?.[1]?.trim())
    .filter((value) => value !== undefined)
    .at(-1)
  if (token !== undefined && token !== '') process.env.VITE_APPCHECK_DEBUG_TOKEN = token
}

const config: ViteUserConfig = {
  plugins: [react(), tailwindcss(), sqliteWorker(), sharedLibrarySourceMaps(), publicFolderPages()],
  define: {
    __APP_VERSION__: JSON.stringify(readAppVersion()),
  },
  /*
   * Why: Crashlytics reads a stack through the maps, which the deploy uploads to it and deletes before it publishes.
   * Hidden, so the published bundles don't point at maps that aren't there.
   */
  build: {
    sourcemap: 'hidden',
  },
  resolve: {
    alias: {
      '@': path.resolve(import.meta.dirname, './src'),
      ws: path.resolve(import.meta.dirname, './src/bridge/ws-browser.ts'),
    },
    // Why: the shared library and the worker live outside web/, so their imports resolve from web/node_modules.
    dedupe: ['@js-joda/core', '@sqlite.org/sqlite-wasm'],
  },
  // Why: both resolve files next to themselves with import.meta.url (the worker, SQLite's wasm), which pre-bundling
  // would move.
  optimizeDeps: {
    exclude: ['bibleplanner-shared', '@sqlite.org/sqlite-wasm'],
  },
  // Why: the dev server only serves files under web/ by default, and the library and the worker live outside it.
  server: {
    fs: {
      allow: [searchForWorkspaceRoot(process.cwd()), sharedLibraryDirectory, sqliteWorkerDirectory, shareCardLogoDirectory],
    },
  },
  worker: {
    format: 'es',
    plugins: () => [sqliteWorker()],
  },
  test: {
    environment: 'jsdom',
    // Why: the hooks and components are tested with fakes; the Kotlin library is exercised by the app itself.
    include: ['src/**/*.test.{ts,tsx}'],
    setupFiles: ['./src/test/setup.ts'],
  },
}

export default defineConfig(({ command, mode }) => {
  if (command === 'serve' && mode === 'development') useLocalDebugToken()
  return config
})
