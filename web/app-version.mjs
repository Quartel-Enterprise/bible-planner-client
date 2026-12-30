import { execFileSync } from 'node:child_process'
import fs from 'node:fs'
import path from 'node:path'

/*
 * Why: Crashlytics files each error under the build it came from, and reads its stack with the source maps uploaded
 * for that same version, so the build (vite.config.ts) and the deploy's upload read it from here. The site is also
 * published between releases, so the release every platform shares (version.xcconfig) goes with the commit, as the
 * apps' version goes with their build number. An archive without its git history builds with the release alone.
 *
 * `node web/app-version.mjs` prints it.
 */
/** @returns {string} */
export function readAppVersion() {
  const properties = fs.readFileSync(path.resolve(import.meta.dirname, '../version.xcconfig'), 'utf8')
  const release = /^versionName=(.+)$/m.exec(properties)?.[1]?.trim() ?? 'unknown'
  try {
    const commit = execFileSync('git', ['rev-parse', '--short', 'HEAD'], {
      cwd: import.meta.dirname,
      encoding: 'utf8',
      stdio: ['ignore', 'pipe', 'ignore'],
    }).trim()
    return `${release}-${commit}`
  } catch {
    return release
  }
}

if (process.argv[1] !== undefined && path.resolve(process.argv[1]) === import.meta.filename) {
  console.log(readAppVersion())
}
