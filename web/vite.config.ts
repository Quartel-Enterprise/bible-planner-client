import fs from 'node:fs'
import path from 'node:path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { loadEnv, normalizePath, searchForWorkspaceRoot, type Connect, type Plugin } from 'vite'
import { defineConfig, type ViteUserConfig } from 'vitest/config'

import { readAppVersion } from './app-version.mjs'
import { devServerFileUrl } from './dev-server-url.mjs'

const sqliteWorkerSpecifier = 'bibleplanner-sqlite-worker/worker.js'
const sqliteWorkerDirectory = path.resolve(import.meta.dirname, '../core/provider/room/web-worker')
// Why: :webBridge builds the library the app imports as bibleplanner-shared (see package.json).
const sharedLibraryDirectory = path.resolve(import.meta.dirname, '../webBridge/build/dist/js/productionLibrary')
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
        if (target !== null) request.url = devServerFileUrl(target)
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
  // Why: Vite hands over the module ids with forward slashes, a Windows path included.
  const directory = normalizePath(sharedLibraryDirectory)
  return {
    name: 'bibleplanner-shared-library-source-maps',
    apply: 'build',
    load(id) {
      const [file] = splitQuery(id)
      const map = `${file}.map`
      if (!file.startsWith(directory) || !file.endsWith('.mjs') || !fs.existsSync(map)) return null
      return { code: fs.readFileSync(file, 'utf8'), map: fs.readFileSync(map, 'utf8') }
    },
  }
}

/*
 * Why: a tab left open keeps running the version it loaded, so each build publishes the version it was made as, which
 * the app compares with its own (features/new-version).
 */
function versionFile(version: string): Plugin {
  return {
    name: 'bibleplanner-version-file',
    apply: 'build',
    generateBundle() {
      this.emitFile({ type: 'asset', fileName: 'version.json', source: JSON.stringify({ version }) })
    },
  }
}

const localPropertiesFile = path.resolve(import.meta.dirname, '../local.properties')

/*
 * Why: read as Gradle and scripts/setup-local-app-check.sh read it, the last line winning and `=` or `:` with spaces
 * around it, so the dev server takes the value the other platforms' debug builds take.
 */
function readLocalProperty(key: string): string | undefined {
  if (!fs.existsSync(localPropertiesFile)) return undefined
  const pattern = new RegExp(`^\\s*${key}\\s*[=:]\\s*(.*)$`)
  return fs
    .readFileSync(localPropertiesFile, 'utf8')
    .split(/\r?\n/)
    .map((entry) => pattern.exec(entry)?.[1]?.trim())
    .filter((value) => value !== undefined)
    .at(-1)
}

/*
 * Why: the other platforms read the App Check debug token and the test accounts' secret (docs/getting-started.md)
 * from local.properties, which start-task copies into each worktree, so the dev server takes them from there too
 * unless web/.env.development.local or the shell sets one. Only the dev server: a build never reads them. Returns
 * whether it set the variable.
 */
function takeLocalProperty(key: string, variable: string, env: Record<string, string>): boolean {
  if (Object.hasOwn(env, variable)) return false
  const value = readLocalProperty(key)
  if (value === undefined || value === '') return false
  process.env[variable] = value
  return true
}

/*
 * Why: a restart of the dev server (an edited .env file) loads this config again in the same process, where a value
 * set from local.properties would pass for the shell's and hide the edit. This lists the variables set from it.
 */
const LOCAL_PROPERTIES_VARIABLES = 'BIBLE_PLANNER_LOCAL_PROPERTIES_VARIABLES'

function takeLocalSecrets(mode: string) {
  for (const variable of process.env[LOCAL_PROPERTIES_VARIABLES]?.split(',') ?? []) {
    Reflect.deleteProperty(process.env, variable)
  }
  // Why: Vite reads the .env files only after this config, and the shell's variables win over them there, so one set
  // here would also win over web/.env.development.local. What that file sets is looked up first.
  const env = loadEnv(mode, import.meta.dirname, 'VITE_')
  const variables = (
    [
      ['APP_CHECK_DEBUG_TOKEN', 'VITE_APPCHECK_DEBUG_TOKEN'],
      ['DEV_SIGN_IN_SECRET', 'VITE_DEV_SIGN_IN_SECRET'],
    ] as const
  )
    .filter(([key, variable]) => takeLocalProperty(key, variable, env))
    .map(([, variable]) => variable)
  process.env[LOCAL_PROPERTIES_VARIABLES] = variables.join(',')
}

const appVersion = readAppVersion()

const config: ViteUserConfig = {
  plugins: [
    react(),
    tailwindcss(),
    sqliteWorker(),
    sharedLibrarySourceMaps(),
    publicFolderPages(),
    versionFile(appVersion),
  ],
  define: {
    __APP_VERSION__: JSON.stringify(appVersion),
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
    projects: [
      {
        extends: true,
        test: {
          name: 'app',
          environment: 'jsdom',
          // Why: the hooks and components are tested with fakes; the Kotlin library is exercised by the app itself.
          include: ['src/**/*.test.{ts,tsx}'],
          setupFiles: ['./src/test/setup.ts'],
        },
      },
      {
        // Why: the ESLint rule's tests need no page, and the app's setup file, which reads `Element`, has none in Node.
        test: { name: 'eslint-rules', environment: 'node', include: ['eslint-rules/**/*.test.js'] },
      },
      {
        // Why: the helpers of this config run in Node too.
        test: { name: 'config', environment: 'node', include: ['*.test.js'] },
      },
    ],
  },
}

/*
 * Why: package.json links the library from :webBridge's build folder, and npm only rewrites that link on an install. A
 * checkout installed while :shared built the library keeps its link on that folder, where the old library may still
 * be: every build would bundle it without a word, and the dev server would refuse its files. A missing link is npm's
 * to report.
 */
function checkSharedLibraryLink(): void {
  const link = path.resolve(import.meta.dirname, 'node_modules/bibleplanner-shared')
  let target: string
  try {
    target = path.resolve(path.dirname(link), fs.readlinkSync(link))
  } catch {
    return
  }
  if (target === sharedLibraryDirectory) return
  throw new Error(
    `web/node_modules/bibleplanner-shared points at ${target}, not at ${sharedLibraryDirectory}: run \`npm ci\` in web/.`,
  )
}

export default defineConfig(({ command, mode }) => {
  checkSharedLibraryLink()
  const isDevServer = command === 'serve' && mode === 'development'
  if (isDevServer) takeLocalSecrets(mode)
  // Why: import.meta.env.DEV is also true in a build made in development mode, which must carry no secret either.
  return { ...config, define: { ...config.define, __DEV_SERVER__: JSON.stringify(isDevServer) } }
})
