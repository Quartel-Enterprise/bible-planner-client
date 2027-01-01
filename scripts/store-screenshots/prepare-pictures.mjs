// Puts the pictures of the captures' sample together (docs/store-listing-screenshots.md#the-covers):
//   node scripts/store-screenshots/prepare-pictures.mjs
//
// The covers of the books and of the series and the episodes' drawings are published from the private repository
// bible-planner-media, and never enter this public one. So this reads them from its local checkout, beside this
// project's or at $BIBLE_PLANNER_MEDIA, at $BIBLE_PLANNER_MEDIA_REF (origin/main), into the git-ignored
// build/store-screenshots/pictures/, over a copy of the versioned scripts/store-screenshots/episodes:
//   <book>.webp, episode_<n>.webp    the series' covers, Genesis' episodes and Exodus' next one, drawn from their SVG
//   book-covers/<book>.json          the books' covers, with their grey copy in <book>.grey.json
import { execFileSync } from 'node:child_process'
import { createHash } from 'node:crypto'
import { cpSync, existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { dirname, join, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { launchChrome } from './chrome.mjs'
import { drawingsOf, greyOf } from './covers.mjs'

const TABLES = dirname(fileURLToPath(import.meta.url))
const ROOT = resolve(TABLES, '../..')
const OUTPUT = join(ROOT, 'build/store-screenshots/pictures')
const REF = process.env.BIBLE_PLANNER_MEDIA_REF || 'origin/main'
const DRAWING_SOURCES = ['covers', 'thumbnails/genesis', 'thumbnails/exodus']
const BOOK_COVERS = 'animations/book-covers'
const SOURCES = [...DRAWING_SOURCES, BOOK_COVERS]
const WIDTH = 1280
const HEIGHT = 720
const BOOKS = 66
const PLAYER_SCENE = 'origins.webp'
const STAMP = join(OUTPUT, 'stamp.txt')

// Why: a worktree is inside the main checkout, so the repository beside the project is found from git's own folder.
function mediaRepository() {
  if (process.env.BIBLE_PLANNER_MEDIA) return resolve(process.env.BIBLE_PLANNER_MEDIA)
  const gitFolder = execFileSync('git', ['-C', ROOT, 'rev-parse', '--path-format=absolute', '--git-common-dir'])
  return resolve(gitFolder.toString().trim(), '../../bible-planner-media')
}

const media = mediaRepository()
if (!existsSync(media)) {
  console.error(`❌ No bible-planner-media at ${media}: the captures need its covers. Set BIBLE_PLANNER_MEDIA to it`)
  process.exit(1)
}

// Why: the published covers change there, and a checkout nobody updated would put old ones in the listing.
if (REF.startsWith('origin/')) {
  try {
    execFileSync('git', ['-C', media, 'fetch', '--quiet', 'origin'], { stdio: 'pipe', timeout: 60_000 })
  } catch {
    console.warn(`⚠️ Couldn't update ${media}: the pictures are those of its last fetch`)
  }
}

// Why: a run of several capture scripts would draw the same pictures again for each.
const commit = execFileSync('git', ['-C', media, 'rev-parse', `${REF}^{commit}`]).toString().trim()
const versioned = readdirSync(join(TABLES, 'episodes')).filter((name) => name.endsWith('.webp')).sort()
const stamp = [fileURLToPath(import.meta.url), join(TABLES, 'covers.mjs'), ...versioned.map((name) => join(TABLES, 'episodes', name))]
  .reduce((hash, path) => hash.update(path).update(readFileSync(path)), createHash('sha256').update(commit))
  .digest('hex')
if (existsSync(STAMP) && readFileSync(STAMP, 'utf8') === stamp) {
  console.log(`✅ The pictures in ${OUTPUT} are up to date`)
  process.exit(0)
}

const work = mkdtempSync(join(tmpdir(), 'store-pictures-'))
try {
  const archive = join(work, 'media.tar')
  execFileSync('git', ['-C', media, 'archive', '-o', archive, REF, ...SOURCES])
  execFileSync('tar', ['-xf', archive, '-C', work])

  const pictures = join(work, 'pictures')
  mkdirSync(pictures)
  for (const name of versioned) cpSync(join(TABLES, 'episodes', name), join(pictures, name))

  const books = readdirSync(join(work, BOOK_COVERS)).filter((name) => name.endsWith('.json') && name !== 'passages.json')
  if (books.length !== BOOKS) throw new Error(`${books.length} books' covers in ${REF} of ${media}, not ${BOOKS}`)
  mkdirSync(join(pictures, 'book-covers'))
  for (const name of books) {
    const cover = readFileSync(join(work, BOOK_COVERS, name), 'utf8')
    writeFileSync(join(pictures, 'book-covers', name), cover)
    writeFileSync(join(pictures, 'book-covers', name.replace('.json', '.grey.json')), JSON.stringify(greyOf(JSON.parse(cover))))
  }

  const files = DRAWING_SOURCES.flatMap((folder) => readdirSync(join(work, folder)).map((name) => `${folder}/${name}`))
  const drawings = drawingsOf(files)
  // Why: a picture left from the versioned ones would put an old painting in the listing. The player's scene is one of them.
  const drawn = new Set(drawings.map(({ to }) => to))
  const undrawn = versioned.filter((name) => name !== PLAYER_SCENE && !drawn.has(name))
  if (undrawn.length) throw new Error(`${REF} of ${media} has no drawing for ${undrawn.join(', ')}`)
  const chrome = await launchChrome()
  try {
    await chrome.setViewport(WIDTH, HEIGHT, 1)
    for (const { from, to } of drawings) {
      const svg = readFileSync(join(work, from)).toString('base64')
      await chrome.evaluate(`(async () => {
        document.body.style.margin = 0
        const image = new Image()
        image.src = 'data:image/svg+xml;base64,${svg}'
        image.style.cssText = 'display: block; width: ${WIDTH}px; height: ${HEIGHT}px; object-fit: cover'
        await image.decode()
        document.body.replaceChildren(image)
        await new Promise((done) => requestAnimationFrame(() => requestAnimationFrame(done)))
      })()`)
      await chrome.screenshot(join(pictures, to), { format: 'webp', quality: 90 })
    }
  } finally {
    await chrome.close()
  }

  rmSync(OUTPUT, { recursive: true, force: true })
  mkdirSync(dirname(OUTPUT), { recursive: true })
  cpSync(pictures, OUTPUT, { recursive: true })
  // Why: last, so a copy cut short is never taken for a whole one.
  writeFileSync(STAMP, stamp)
  console.log(`✅ ${books.length} books' covers and ${drawings.length} drawings in ${OUTPUT}`)
} finally {
  rmSync(work, { recursive: true, force: true })
}
