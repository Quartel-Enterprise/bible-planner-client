import type { Route } from './model'

/*
 * The kinds drawn as a dialog over the screen below them instead of in its place: the alert dialogs, the routes the
 * other UIs draw as a sheet or a picker dialog, and the verse selection panel, which floats over the reader without
 * covering it.
 */
const dialogKinds: ReadonlySet<string> = new Set([
  'delete_notes',
  'theme',
  'app_language',
  'contact_support',
  'edit_plan_start_date',
  'study_suggestion',
  'reader_appearance',
  'verse_selection',
  'verse_note',
  'delete_highlight_color',
  'add_notes_free_warning',
  'day_reading_complete',
  'pending_bible_updates',
  'delete_version',
  'donation',
  'pix_qr',
  'login',
  'login_warning',
  'login_sync_nudge',
  'paywall_teaser',
  'congrats',
  'subscription_details',
  'account_details',
  'rename_device',
  'edit_profile',
  'edit_name',
  'edit_photo_source',
  'expanded_photo',
  'logout',
  'delete_account',
  'delete_all_progress',
  'share_verse',
  'share_verse_image',
  'listening_player',
])

/*
 * The kinds that are a dialog on a wide window only, and a screen on a phone: a day, or the Bible versions, hold too
 * little to take a wide window. The host draws them in the same place either way, so resizing across the width keeps
 * their state.
 */
const wideDialogKinds: ReadonlySet<string> = new Set(['day', 'bible_version'])

/*
 * The window from which those kinds are dialogs: as wide as the one from which the app shows its sidebar, and tall
 * enough for a dialog, which leaves out a phone on its side.
 */
export const WIDE_LAYOUT_QUERY = '(min-width: 768px) and (min-height: 480px)'

export function isWideDialogRoute(route: Route): boolean {
  return wideDialogKinds.has(route.kind)
}

export function isDialogRoute(route: Route, isWide = false): boolean {
  return dialogKinds.has(route.kind) || (isWide && isWideDialogRoute(route))
}

/*
 * The kinds drawn inside the main screen right below them instead of in its place: a book opens beside the books on a
 * wide window, and a series beside the Episodes list, so the navigation stays in view. Each belongs to the tab that
 * lists it (tabOfKind in src/app/mainTabs.ts), which the main screen draws it with. A series also opens from a book's
 * page, over the book rather than the main screen, and is a screen of its own there.
 */
const panelKinds: ReadonlySet<string> = new Set(['book_details', 'episode_series'])

/** Whether the entry at index is drawn as a panel of the main screen right below it. */
export function isPanelAt(stack: readonly Route[], index: number): boolean {
  const route = stack[index]
  return route !== undefined && panelKinds.has(route.kind) && stack[index - 1]?.kind === 'main'
}

/** The index of the top screen: the last entry that isn't a dialog. */
export function topScreenIndex(stack: readonly Route[], isWide = false): number {
  for (let index = stack.length - 1; index >= 0; index--) {
    const route = stack[index]
    if (route && !isDialogRoute(route, isWide)) return index
  }
  return -1
}

/**
 * The index of the screen that shows: the top screen, or the main screen below it when the top one is a panel, which
 * leaves the screen it is drawn in showing, with its scroll position and focus.
 */
export function shownScreenIndex(stack: readonly Route[], isWide = false): number {
  const topIndex = topScreenIndex(stack, isWide)
  return isPanelAt(stack, topIndex) ? topIndex - 1 : topIndex
}

/*
 * The kinds of screen drawn inside the app's frame, with the main tabs around them: the main screen and the screens of
 * the reading flow pushed over it, with the studies of a day and of a chapter, the chat, the paywall, the annotations,
 * the release notes, the Bible versions, a series opened from a book's page and an episode's watch page. The others still fill the page, as they did before the
 * frame. hasBottomBar says whether the phone keeps the tabs under the screen: the reader, with a bar of its own there,
 * and the chat, whose composer needs the height, don't. The tab a framed screen keeps marked comes from tabsByKind
 * (src/app/mainTabs.ts), so a new framed kind is listed there too when its tab doesn't come from the screens under it.
 */
const framedKinds: ReadonlyMap<string, { hasBottomBar: boolean }> = new Map([
  ['main', { hasBottomBar: true }],
  ['day', { hasBottomBar: true }],
  ['read', { hasBottomBar: false }],
  ['day_study', { hasBottomBar: true }],
  ['chapter_study', { hasBottomBar: true }],
  ['chat', { hasBottomBar: false }],
  ['paywall', { hasBottomBar: true }],
  ['annotations', { hasBottomBar: true }],
  ['release_notes', { hasBottomBar: true }],
  ['bible_version', { hasBottomBar: true }],
  ['episode_series', { hasBottomBar: true }],
  // Why: the watch page sits in the frame under its breadcrumb, as on the desktop and phone boards (F9WebWatch).
  ['episode_player', { hasBottomBar: true }],
  // Why: a share link drawn over the main screen (useEpisodeLink), where every tab, its own included, leaves it.
  ['episode_link', { hasBottomBar: true }],
])

/** How the frame is drawn around a screen of this kind, undefined for a screen that fills the page. */
export function frameOf(kind: string | undefined): { hasBottomBar: boolean } | undefined {
  return kind === undefined ? undefined : framedKinds.get(kind)
}
