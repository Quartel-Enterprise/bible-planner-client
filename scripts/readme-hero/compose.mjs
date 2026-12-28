// Draws the README's opening image from the captures (scripts/readme-hero/generate.sh): hero.html lays the devices
// out, and a headless Chrome photographs it, dark and light, as WebP with its transparency.
//
//   node scripts/readme-hero/compose.mjs <captures folder> <output folder>
import { access, readFile, writeFile } from 'node:fs/promises'
import { pathToFileURL } from 'node:url'
import { join, resolve } from 'node:path'
import { launchChrome } from '../store-screenshots/chrome.mjs'

const [captures, output] = process.argv.slice(2).map((path) => path && resolve(path))
if (!captures || !output) {
  console.error('Usage: compose.mjs <captures folder> <output folder>')
  process.exit(1)
}
// hero.html's size in CSS pixels (its {{width}} and {{height}}), photographed at twice that: sharp on a Retina display at the README's width.
const WIDTH = 1280
const HEIGHT = 1010
const SCALE = 2
const QUALITY = 90
const template = await readFile(join(import.meta.dirname, 'hero.html'), 'utf8')
const favicon = pathToFileURL(resolve(import.meta.dirname, '../../shared/icons/bible_planner_logo.png'))

// The device each capture goes in (hero.html's classes). generate.sh refuses to draw without all of them; run by hand,
// this leaves out a device whose captures aren't there, for a draft on a machine that can't make them all.
const DEVICES = {
  android: 'android',
  ios: 'iphone',
  mac: 'mac',
  windows: 'windows',
  web: 'web',
  wear: 'wear',
  watch: 'applewatch',
}
// The watches' screens are dark in either theme.
const DARK_ONLY = ['wear', 'watch']
// Versioned here, and not among the captures: only Windows can make them (capture-windows.ps1).
const WINDOWS = join(import.meta.dirname, 'windows')

function captureOf(platform, theme) {
  if (platform === 'windows') return join(WINDOWS, `${theme}.png`)
  return join(captures, `${platform}-${DARK_ONLY.includes(platform) ? 'dark' : theme}.png`)
}

async function missingDevices(theme) {
  const missing = []
  for (const [platform, device] of Object.entries(DEVICES)) {
    const file = captureOf(platform, theme)
    try {
      await access(file)
    } catch {
      console.warn(`No ${file}: the ${platform} device is left out`)
      missing.push(`.${device}`)
    }
  }
  return missing
}

const chrome = await launchChrome()
try {
  for (const theme of ['dark', 'light']) {
    await chrome.setViewport(WIDTH, HEIGHT, SCALE, theme === 'dark')
    // Why: the page gets its images written in, not read from its address, so it runs no script at all.
    const missing = await missingDevices(theme)
    const slots = {
      width: WIDTH,
      height: HEIGHT,
      theme,
      captures: pathToFileURL(captures).href,
      windows: pathToFileURL(WINDOWS).href,
      favicon: favicon.href,
      missing: missing.length === 0 ? '' : `${missing.join(', ')} { display: none; }`,
    }
    const page = join(captures, `hero-${theme}.html`)
    await writeFile(
      page,
      template.replace(/\{\{(\w+)\}\}/g, (_, name) => slots[name]),
    )
    await chrome.open(pathToFileURL(page).href)
    await chrome.waitFor(
      // Why: a left-out device's images have no file to load, and it isn't drawn anyway.
      `document.readyState === 'complete' && [...document.images].every((image) => !image.checkVisibility() || (image.complete && image.naturalWidth > 0))`,
    )
    // Why: the page clips what runs past its edges, so a layout too large would cut a device off silently.
    const cut = await chrome.evaluate(
      `[...document.querySelectorAll('.device')].filter((device) => {
        if (!device.checkVisibility()) return false
        const { top, left, bottom, right } = device.getBoundingClientRect()
        return top < 0 || left < 0 || bottom > innerHeight || right > innerWidth
      }).map((device) => device.className)`,
    )
    if (cut.length > 0) throw new Error(`hero.html runs past ${WIDTH}x${HEIGHT}, cutting: ${cut.join('; ')}`)
    const file = join(output, `readme-hero-${theme}.webp`)
    await chrome.screenshot(file, { format: 'webp', quality: QUALITY })
    console.log(`Wrote ${file}`)
  }
} finally {
  await chrome.close()
}
