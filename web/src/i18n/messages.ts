/** The languages the app ships, as BCP 47 tags (the Android resource folders values, values-pt-rBR, values-es). */
export const locales = ['en', 'pt-BR', 'es'] as const

export type Locale = (typeof locales)[number]

/** A string that changes with a count, like Android's plurals: one and other are all three languages need. */
export type Plural = (count: number) => string

/** What the episode player's keys do, by the shared EpisodePlayerShortcut's key. */
export type EpisodePlayerShortcutKey =
  | 'play_pause'
  | 'skip_backward_short'
  | 'skip_forward_short'
  | 'skip_backward'
  | 'skip_forward'
  | 'seek_to_start'
  | 'seek_to_end'
  | 'seek_to_percent'
  | 'slower'
  | 'faster'
  | 'previous_episode'
  | 'next_episode'
  | 'full_screen'
  | 'theater_mode'
  | 'minimize'
  | 'subtitles'
  | 'transcript'
  | 'mute'
  | 'volume_up'
  | 'volume_down'
  | 'shortcuts_list'

/** The reading plan's motivation messages, by the key ReadingPlanPresenter gives (without the book milestones). */
export type MotivationKey =
  | 'overall_zero'
  | 'overall_early_start'
  | 'overall_building_solid'
  | 'overall_approaching_third'
  | 'overall_past_thirty'
  | 'overall_halfway'
  | 'overall_more_than_half'
  | 'overall_three_quarters'
  | 'overall_final_stretch'
  | 'overall_almost_there'
  | 'overall_completed'
  | 'streak_1'
  | 'streak_3'
  | 'streak_7'
  | 'streak_14'
  | 'streak_30'
  | 'streak_100'
  | 'day_not_started'
  | 'day_started'
  | 'day_completed'
  | 'day_one_overdue'
  | 'day_multiple_overdue'
  | 'milestone_entered_new_testament'
  | 'milestone_first_book_completed'

/** The Plans tab. Book names aren't here: they come from the shared resources through loadBookNames(). */
export interface ReadingPlanMessages {
  planOrder: string
  moreOptions: string
  editStartDay: string
  deleteProgress: string
  noProgressToDelete: string
  ok: string
  orderChronological: string
  orderBooks: string
  progressTitle: string
  progressDaysCompleted: (read: number, total: number) => string
  progressDaysRemaining: (remaining: number) => string
  streakDays: Plural
  noReadForDays: Plural
  weekNumber: (week: number) => string
  weekProgressSummary: (read: number, total: number) => string
  dayNumber: (day: number) => string
  dayRead: (day: number) => string
  todayBadge: string
  chipOverdue: string
  heroKicker: { new: string; today: string; ahead: string; behind: string; caughtUp: string }
  heroTomorrowDay: (day: number) => string
  heroNextDay: (day: number) => string
  heroDayOfTotal: (day: number, total: number) => string
  heroBehindDay: (day: number, date: string) => string
  heroCaughtUpNote: string
  heroNewNote: string
  heroSkipToToday: (day: number, reading: string) => string
  daysAheadNote: Plural
  daysBehindReassure: Plural
  heroRead: { start: string; readNow: string; readAhead: string; continue: string; resume: string }
  markAsRead: string
  doneTitle: string
  doneSubtitle: Plural
  section: { current: string; currentBehind: string; upcoming: string; completed: string }
  seeMoreWeeks: Plural
  seeLess: string
  motivation: Record<MotivationKey, string>
  motivationOnlyOneBookLeft: (book: string) => string
  motivationBookCompleted: (book: string) => string
}

/*
 * The Books tab. Book names, group titles and testament titles aren't here: the names come localized in the state, and
 * the titles from the shared resources through loadBookTitles().
 */
export interface BooksMessages {
  search: string
  searchPlaceholder: string
  clearSearch: string
  testament: string
  testamentAll: string
  filterOptions: Record<BookFilterKey, string>
  viewOptions: string
  layout: string
  layoutOptions: Record<BookLayoutKey, string>
  /** A grid option while the columns are fixed, which names them. */
  gridColumns: (count: number) => string
  favorite: string
  completed: string
  progress: (chapters: string, percentage: string) => string
  booksCount: Plural
  emptyTitle: string
  emptyMessage: string
  searchGoTo: string
  passageChapter: (chapter: number, count: number) => string
  passageNoVersion: string
  chapterRead: string
  chapterNotFound: (book: string, count: number, chapter: number) => string
  verseNotFound: (book: string, chapter: number, count: number, verse: number) => string
  voiceSearch: string
  voiceListening: string
  voiceHint: string
  voiceNotUnderstood: string
  voiceNotUnderstoodMessage: string
  voiceCancel: string
  voiceRetry: string
  microphone: string
  microphoneDeniedTitle: string
  microphoneDeniedMessage: string
  microphoneDeniedDismiss: string
}

/** The filters, layouts and sort orders, by the keys BooksPresenter gives. */
export type BookFilterKey = 'only_read' | 'only_unread' | 'favorites'
export type BookGridLayoutKey = 'grid' | 'grid_medium' | 'grid_dense'
export type BookLayoutKey = 'list' | BookGridLayoutKey
/** The name orders every searchable list offers, by the keys the presenters give. */
export type NameSortKey = 'alphabetical_ascending' | 'alphabetical_descending'

/**
 * The sort and filter menus beside a list's search field and the card of a corrected search, shared by the Books and
 * Episodes tabs and the Bible versions.
 */
export interface ListOptionsMessages {
  sort: string
  sortBy: string
  sortOptions: Record<NameSortKey, string>
  filter: string
  /** "Showing <name> · you typed “<typed>”": the name, in bold, goes between searchShowingBefore and searchShowingAfter. */
  searchShowingBefore: string
  searchShowingAfter: (typed: string) => string
  searchDidYouMean: string
}

/** The day screen, from the SwiftUI screen's Day.strings and Day.stringsdict. */
export interface DayMessages {
  dayTitle: (day: number) => string
  weekTitle: (week: number) => string
  askAi: string
  markDayRead: string
  markDayUnread: string
  passagesSection: string
  passagesProgress: (read: number, total: number) => string
  versesRange: (start: number, end: number) => string
  statusRead: string
  statusUnread: string
  /** The X of the day shown as a dialog. */
  closeDay: string
  markPassageRead: (passage: string) => string
  markPassageUnread: (passage: string) => string
  studyTitle: string
  plannedReadDate: string
  completedDate: string
  noDateSet: string
  editCompletedDate: string
  edit: string
  selectTime: string
  notes: string
  notesPlaceholder: string
  clearNotes: string
  nothingToDelete: string
  failedToToggleChapter: string
  ok: string
  cancel: string
  done: string
}

/** The confirmation before a day's notes are deleted, from android/feature/delete_notes' strings.xml. */
export interface DeleteNotesMessages {
  title: string
  message: string
  cancel: string
  confirm: string
}

/** What a route the web doesn't draw yet shows, with a way back. */
export interface UnsupportedRouteMessages {
  title: string
  message: string
  back: string
}

/** The reader (a Bible chapter), from feature/read's strings.xml. */
export interface ReadMessages {
  chapterTitle: (book: string, chapter: number) => string
  /** The web's: the accessible names of the row of buttons that act on the chapter, and of the chapters around it. */
  actions: string
  chapters: string
  readerAppearance: string
  chapterStudy: string
  changeBibleVersion: string
  moreOptions: string
  annotations: string
  verticalReading: string
  readingRuler: string
  /** The reading ruler's own controls: its handle, the band's height and the way out. */
  rulerHandle: string
  rulerHeight: string
  rulerLines: (lines: number) => string
  rulerDecreaseHeight: string
  rulerIncreaseHeight: string
  rulerDismiss: string
  /** The band's place, as the handle's slider reads it out: its line and how many it can be on. */
  rulerPosition: (line: number, lines: number) => string
  previousChapter: string
  nextChapter: string
  markAsRead: string
  statusRead: string
  markAsUnreadHint: string
  highlighted: string
  openNote: string
  openHandwrittenNote: string
  phraseHighlighted: string
  undoPhraseHighlight: string
  /** The hint for a touch screen, and for a mouse. */
  phraseHint: string
  phraseHintMouse: string
  /** Read by screen readers alone, before the text. */
  phraseKeyboardHelp: string
  dismissPhraseHint: string
  studyCardTitle: string
  studyCardSubtitle: string
  studyCardSubtitleWithChapter: (chapter: string) => string
  unknownError: string
  retry: string
  chapterNotDownloaded: (book: string, chapter: number, version: string) => string
  downloadVersion: string
  downloadVersionWithSize: (size: string) => string
  downloadingProgress: (percent: string) => string
  pausedProgress: (percent: string) => string
  resumeDownload: string
  sizeProgress: (downloaded: string, total: string) => string
  statusWithSize: (status: string, size: string) => string
  manageBibleVersions: string
}

/** Why a chapter can't play, as the listening status names it in lower case ("needs_connection"). */
export type ListeningUnavailableKey =
  | 'needs_connection'
  | 'needs_sign_in'
  | 'version_unavailable'
  | 'audio_unavailable'
  | 'narration_paused'
  | 'limit_reached'

/** The sleep timer's options, as ListeningSleepTimerOption's keys. */
export const sleepTimerOptionKeys = ['off', 'fifteen_minutes', 'thirty_minutes', 'end_of_chapter'] as const
export type SleepTimerOptionKey = (typeof sleepTimerOptionKeys)[number]

/** Listening to a chapter: the reader's listen buttons and mini players, and the player sheet. */
export interface ListeningMessages {
  listen: string
  listenToChapter: string
  /** The accessible name of the mini player's region. */
  nowPlaying: string
  openPlayer: string
  preparing: string
  pausedAt: (verse: string) => string
  backToVerse: (verse: string) => string
  beingRead: string
  close: string
  dismiss: string
  finishOfferTitle: (chapter: string) => string
  finishOfferContinuing: (chapter: string) => string
  finishOfferDone: string
  markAsRead: string
  interruptedTitle: string
  resume: string
  unlock: string
  lockedTitle: (chapter: string) => string
  lockedBody: string
  miniDay: (index: number, count: number, remaining: string) => string
  miniFinished: string
  miniNotLoaded: string
  miniPaused: (remaining: string) => string
  miniPlaying: (version: string, remaining: string) => string
  nextVerse: string
  previousVerse: string
  previousChapter: string
  nextChapter: string
  pause: string
  play: string
  sleepTimerEnded: string
  retry: string
  signIn: string
  /** The title takes the version's abbreviation, which only the unavailable version's names. */
  unavailable: Record<ListeningUnavailableKey, { title: (version: string) => string; body: string }>
  verseReference: (book: string, chapter: number, verse: number) => string
  sheetSubtitle: (version: string, verses: number, total: string) => string
  aiVoice: string
  autoNext: string
  autoNextOn: (chapter: string) => string
  autoNextOff: string
  lockedSheet: (chapter: string) => string
  verseOf: (index: number, count: number) => string
  timeRemaining: (elapsed: string, remaining: string) => string
  position: string
  sleepTimer: string
  sleepTimerPausesIn: (time: string) => string
  sleepTimerStopsAtEnd: string
  sleepTimerOptions: Record<SleepTimerOptionKey, string>
  speed: string
  speedOption: (speed: string) => string
  wordHighlight: string
  wordHighlightOn: string
  wordHighlightOff: string
}

/** The theme, contrast and color scheme keys the presenters give ("dark", "medium", "high_contrast"). */
export type ThemeKey = 'light' | 'dark' | 'system'
export type ContrastKey = 'standard' | 'medium' | 'high'
export type ColorSchemeKey = 'dynamic_colors' | 'standard_contrast' | 'medium_contrast' | 'high_contrast'

/** The profile's snackbars, by the key ProfilePresenter gives. */
export type ProfileMessageKey =
  | 'no_progress_to_delete'
  | 'login_requires_internet'
  | 'logout_requires_internet'
  | 'delete_account_requires_internet'
  | 'up_to_date'
  | 'update_check_failed'

/** What went wrong connecting a watch, by the status ConnectWatchPresenter gives. */
export type ConnectWatchProblemKey = 'invalid_code' | 'too_many_attempts' | 'account_without_email' | 'failed' | 'offline'

/** The connect watch sheet, from android/feature/connect_watch's strings.xml. */
export interface ConnectWatchMessages {
  title: string
  description: string
  codeLabel: string
  connect: string
  connecting: string
  connected: (deviceName: string) => string
  problems: Record<ConnectWatchProblemKey, string>
}

/** The Profile tab, from the SwiftUI screen's Profile.strings and Profile.stringsdict. */
export interface ProfileMessages {
  title: string
  preferences: string
  themeOption: string
  appLanguageOption: string
  bibleVersionOption: string
  startDate: string
  connectWatchOption: string
  studySuggestionOption: string
  studySuggestion: { dialog: string; banner: string; disabled: string }
  supportSection: string
  connectionOption: string
  contactSupportOption: string
  rateAppOption: string
  rateStore: { message: string; playStore: string; appStore: string; cancel: string }
  appSection: string
  checkForUpdatesOption: string
  checkForUpdatesChecking: string
  releaseNotesOption: string
  releaseNotesSubtitle: string
  /** The web's and the Mac's: the row that opens the dialog to get the phone app. */
  getMobileAppOption: string
  getMobileAppSubtitle: string
  socialSection: string
  instagram: string
  accountDataSection: string
  deleteProgressOption: string
  deleteProgressSubtitle: string
  deleteAccountOption: string
  deleteAccountSubtitle: string
  logout: string
  privacyPolicy: string
  termsOfService: string
  privacyOptions: string
  appVersion: (version: string) => string
  proAndSupport: string
  proSection: string
  becomePro: string
  becomeProSubtitle: string
  youArePro: string
  proDescription: string
  proEnded: string
  paymentFailedKeepPro: string
  paymentFailedGetProBack: string
  donateOption: string
  donateSubtitle: string
  themes: Record<ThemeKey, string>
  colorSchemes: Record<ColorSchemeKey, string>
  todayDate: (date: string) => string
  loggedOutTitle: string
  loggedOutSubtitle: string
  noName: string
  editProfile: string
  photo: string
  accountErrorTitle: string
  accountErrorSubtitle: string
  signIn: string
  annotationsOption: string
  annotationsSummaryEmpty: string
  highlightCount: Plural
  savedCount: Plural
  noteCount: Plural
  otherVersionCount: (count: number, version: string) => string
  messages: Record<ProfileMessageKey, string>
  ok: string
}

/** The theme and app language sheets, from the SwiftUI sheets' Preferences.strings. */
export interface PreferencesMessages {
  themeTitle: string
  appearance: string
  themes: Record<ThemeKey, string>
  dynamicColors: string
  dynamicColorsInfo: string
  contrast: string
  contrasts: Record<ContrastKey, string>
  coverAnimations: string
  coverAnimationsDescription: string
  themeSyncDescription: string
  languageTitle: string
  languageSyncDescription: string
  syncTitle: string
}

/** The platforms the support email names, by the key ContactSupportPresenter gives. */
export type PlatformKey = 'android' | 'ios' | 'desktop' | 'web'

/** The contact support sheet, from the SwiftUI sheet's ContactSupport.strings. */
export interface ContactSupportMessages {
  title: string
  description: string
  emailTo: string
  diagnosticsHeader: string
  appVersionLabel: string
  platformLabel: string
  languageLabel: string
  accountLabel: string
  subscriptionLabel: string
  accountNotConnected: string
  subscriptions: { free: string; pro: string }
  platforms: Record<PlatformKey, string>
  openEmail: string
  copyEmail: string
  emailCopied: string
  /** What the sheet says instead where support answers on WhatsApp too. */
  channelsDescription: string
  addressLabel: string
  messageDiagnosticsHeader: string
  emailOnlyAccountLabel: string
  whatsApp: string
  email: string
}

/** The annotation types, periods and highlight color presets, by the keys AnnotationsPresenter gives. */
export type AnnotationTypeKey = 'all' | 'highlights' | 'saved' | 'notes'
export type AnnotationPeriodKey = 'any' | 'today' | 'last_7_days' | 'last_30_days' | 'custom'
export type HighlightPresetKey = 'teal' | 'green' | 'yellow' | 'pink' | 'orange' | 'purple'
/** Why a typed color code names no color, by the key VerseSelectionPresenter gives. */
export type ColorCodeErrorKey = 'not_a_code' | 'rgb_out_of_range'

/** The annotations route, from android/feature/annotations' strings.xml. */
export interface AnnotationsMessages {
  title: string
  search: string
  searchPlaceholder: string
  clearSearch: string
  itemCount: Plural
  types: Record<AnnotationTypeKey, string>
  filterBook: string
  allBooks: string
  filterDate: string
  periods: Record<AnnotationPeriodKey, string>
  highlightColorSection: string
  colorFilter: (color: string) => string
  colors: Record<HighlightPresetKey | 'custom', string>
  clearFilters: string
  rangeStart: string
  rangeEnd: string
  apply: string
  cancel: string
  today: string
  yesterday: string
  openInChapter: string
  addNote: string
  editNote: string
  share: string
  remove: string
  moreOptions: string
  emptyTitle: string
  emptyBody: string
  noResultsTitle: string
  noResultsQuery: (query: string) => string
  noResultsQueryHint: string
  noResultsFiltersHint: string
  noResultsClear: string
  removeTitle: (passage: string) => string
  removeBody: string
  removed: string
  ok: string
  otherVersionsEmptyTitle: string
  otherVersionsEmptyBody: string
  useVersion: (version: string) => string
  otherVersionCount: (count: number, version: string) => string
}

/** The verse selection panel and its custom color removal, from the SwiftUI panel's Verse.strings. */
export interface VerseSelectionMessages {
  reference: (book: string, chapter: number, verses: string) => string
  close: string
  phraseSelected: string
  wholeVerse: string
  palette: string
  saveVerses: string
  savedVerses: string
  addNote: string
  viewNote: string
  share: string
  copy: string
  copied: string
  proOnly: string
  colors: Record<HighlightPresetKey, string>
  /** A custom swatch's name, by its place among the custom colors from 1. */
  customColorNumber: (number: number) => string
  addCustomColor: string
  customColorHint: string
  removeCustomColor: string
  hue: string
  saturationBrightness: string
  saturation: string
  brightness: string
  colorCode: string
  colorCodeErrors: Record<ColorCodeErrorKey, string>
  cancel: string
  applyColor: string
}

/** The custom color removal, from the SwiftUI alert's Verse.strings. */
export interface DeleteHighlightColorMessages {
  title: string
  message: string
  keepHighlights: string
  deleteAll: string
  cancel: string
  removedKept: string
  removed: string
}

/** What a note has written by hand, which a browser only shows: in the note editor, the reader's margin and a list. */
export interface NoteDrawingMessages {
  /** Names the drawing, and stands for it while there is none to show. */
  handwritten: string
  readOnlyHint: string
  notDownloaded: string
  unsupported: string
  clear: string
  clearTitle: string
  clearBody: string
  clearConfirm: string
  cancel: string
  margin: string
  marginVerses: (verses: string) => string
}

/** The verse note editor, from the SwiftUI sheet's VerseNote.strings. */
export interface VerseNoteMessages {
  title: string
  editTitle: string
  phraseReference: (passage: string) => string
  delete: string
  deleteTitle: (passage: string) => string
  deleteBody: string
  deleteBodyWithHandwriting: string
  deleteConfirm: string
  cancel: string
  save: string
  placeholder: string
  /** Over the text field of a note that also has something written by hand. */
  text: string
}

/** The free notes limit warning, from the SwiftUI alert's Pro.strings. */
export interface AddNotesFreeWarningMessages {
  title: string
  dayMessage: (limit: number) => string
  verseMessage: (limit: number) => string
  seePlans: string
  cancel: string
}

/** The share sheet and the image composer it opens. */
export interface ShareVerseMessages {
  title: string
  asText: string
  asTextDescription: string
  asImage: string
  asImageDescription: string
  imageTitle: string
  typography: string
  background: string
  share: string
  appName: string
  addStreak: string
  removeStreak: string
  removeWatermark: string
  showWatermark: string
  customColor: string
  /** The ShareCardBackground names' labels, for screen readers. */
  backgrounds: Record<string, string>
  hue: string
  lightness: string
  download: string
  imageSaved: string
  imageSaveFailed: string
  photoLoadFailed: string
  proOnly: string
  copied: string
  /** The web's: neither the browser's share nor the clipboard took the text. */
  textShareFailed: string
  /** The web's: the card's PNG couldn't be drawn. */
  imageRenderFailed: string
  streakDays: Plural
  /** The ShareCardFont names' labels, for screen readers. */
  fonts: Record<string, string>
}

/** Every user-facing string of the React app. A missing translation is a type error. */
export interface Messages {
  appName: string
  /** The banner over a tab that runs an older version than the site has. */
  newVersion: { available: string; reload: string }
  loading: string
  /** The accessible name of a dialog's X. */
  close: string
  /** The web's: the accessible name of the main tabs' navigation rail and bottom bar. */
  mainNavigation: string
  /** The web's: the accessible name of the breadcrumb of a screen inside the app's frame. */
  breadcrumb: string
  /** The back button of a framed screen opened from one the breadcrumb can't name. */
  back: string
  /** Said to screen readers after the text of a link that opens in a new tab. */
  opensInNewTab: string
  /** The first sync after a sign-in, from androidApp's sync_status_* strings. */
  syncStatus: { bringingData: string; allSet: string; failed: string }
  tabs: {
    plans: string
    books: string
    episodes: string
    profile: string
  }
  error: {
    message: string
    retry: string
  }
  /** The web's: a tab while another one runs the app. */
  openElsewhere: { title: string; message: string; takeOver: string; closeOthers: string }
  readingPlan: ReadingPlanMessages
  books: BooksMessages
  listOptions: ListOptionsMessages
  episodes: EpisodesMessages
  episodeMiniPlayer: EpisodeMiniPlayerMessages
  episodeLink: EpisodeLinkMessages
  episodePlayer: EpisodePlayerMessages
  day: DayMessages
  deleteNotes: DeleteNotesMessages
  unsupportedRoute: UnsupportedRouteMessages
  read: ReadMessages
  listening: ListeningMessages
  profile: ProfileMessages
  preferences: PreferencesMessages
  contactSupport: ContactSupportMessages
  /** Each language in the UI's language, as the app language sheet lists them. */
  languageNames: Record<Locale, string>
  releaseNotes: ReleaseNotesMessages
  bibleVersion: BibleVersionMessages
  editPlanStartDate: EditPlanStartDateMessages
  studySuggestion: StudySuggestionMessages
  readerAppearance: ReaderAppearanceMessages
  annotations: AnnotationsMessages
  verseSelection: VerseSelectionMessages
  deleteHighlightColor: DeleteHighlightColorMessages
  verseNote: VerseNoteMessages
  noteDrawing: NoteDrawingMessages
  addNotesFreeWarning: AddNotesFreeWarningMessages
  bookDetails: BookDetailsMessages
  cover: CoverMessages
  bookFinale: BookFinaleMessages
  dayReadingComplete: DayReadingCompleteMessages
  pendingBibleUpdates: PendingBibleUpdatesMessages
  deleteVersion: DeleteVersionMessages
  donation: DonationMessages
  mobileApp: MobileAppMessages
  connectWatch: ConnectWatchMessages
  study: StudyMessages
  chat: ChatMessages
  login: LoginMessages
  loginWarning: LoginWarningMessages
  connection: ConnectionMessages
  loginSyncNudge: LoginSyncNudgeMessages
  paymentFailed: PaymentFailedMessages
  paywall: PaywallMessages
  paywallTeaser: PaywallTeaserMessages
  congrats: CongratsMessages
  subscriptionDetails: SubscriptionDetailsMessages
  account: AccountMessages
  shareVerse: ShareVerseMessages
}

// Why: a series counts from its introduction, which people know by its name rather than by a number.
export const INTRODUCTION = 0

function introducedBy(introduction: string, numbered: (episode: number) => string): (episode: number) => string {
  return (episode) => (episode === INTRODUCTION ? introduction : numbered(episode))
}

function introducedInBookBy(
  introduction: string,
  numbered: (episode: number) => string,
): (book: string, episode: number) => string {
  const name = introducedBy(introduction, numbered)
  return (book, episode) => `${book} · ${name(episode)}`
}

function plural(locale: Locale, one: (count: number) => string, other: (count: number) => string): Plural {
  const rules = new Intl.PluralRules(locale)
  return (count) => (rules.select(count) === 'one' ? one(count) : other(count))
}

/*
 * Why: the same translations the other UIs use: appName from androidApp's app_name, the tabs from
 * feature/main's strings.xml, loading from android/designsystem's progress_dialog_loading, the error from
 * feature/paywall's error_unknown and feature/chat's chat_retry, and readingPlan from android/feature/reading_plan's
 * strings.xml (planOrder from the SwiftUI screen's ReadingPlan.strings), books from android/feature/books'
 * strings.xml (the view options, completed, progress, count and empty state from the SwiftUI screen's Books.strings),
 * episodes from android/feature/episodes' and android/designsystem's strings.xml (see EpisodesMessages), day from the
 * SwiftUI screen's Day.strings and Day.stringsdict, and deleteNotes from android/feature/delete_notes' strings.xml.
 * The unsupported route's title extends feature/release_notes' release_notes_tag_upcoming ("Not available yet"), and
 * its message and back come from the web and Day.strings. profile comes from the SwiftUI screen's
 * Profile.strings and Profile.stringsdict, preferences and languageNames from the SwiftUI sheets' Preferences.strings,
 * contactSupport from ContactSupport.strings, and read from feature/read's strings.xml. listening comes from the
 * SwiftUI player's Listening.strings and Listening.stringsdict, with the web's short listen label from the v2 design and
 * nowPlaying from its mini player. annotations comes from
 * android/feature/annotations' strings.xml, today and yesterday from android/designsystem's, and the custom range's
 * start and end labels from Material 3's date range picker. verseSelection and deleteHighlightColor come from the
 * SwiftUI panel's Verse.strings (the custom color hint names the web's right-click instead of a long press alone, and
 * palette is annotations' highlightColorSection), verseNote from VerseNote.strings and addNotesFreeWarning from
 * Pro.strings. shareVerse comes from feature/verse/share's strings.xml, copied from feature/verse/selection_menu's
 * copied_to_clipboard; the background and font names and the hue and lightness labels, which the other UIs leave
 * unlabeled, are the web's, as are the failed text share and card drawing notices, and mainNavigation, which the
 * other UIs leave unlabeled too.
 */
export const messages: Record<Locale, Messages> = {
  en: {
    appName: 'Bible Planner',
    newVersion: { available: 'New version available', reload: 'Reload' },
    loading: 'Loading',
    close: 'Close',
    mainNavigation: 'Main navigation',
    breadcrumb: 'You are here',
    back: 'Back',
    opensInNewTab: '(opens in a new tab)',
    syncStatus: {
      bringingData: 'Bringing your data…',
      allSet: 'All set',
      failed: 'Couldn’t bring all your data yet. We’ll keep trying.',
    },
    tabs: { plans: 'Plans', books: 'Books', episodes: 'Episodes', profile: 'Profile' },
    error: { message: 'Something went wrong. Please try again.', retry: 'Try again' },
    openElsewhere: {
      title: 'Bible Planner is open in another tab',
      message: 'It can only run in one tab at a time.',
      takeOver: 'Use it here',
      closeOthers: 'Close the other tabs of Bible Planner to continue.',
    },
    readingPlan: {
      planOrder: 'Reading order',
      moreOptions: 'More options',
      editStartDay: 'Plan start day',
      deleteProgress: 'Delete progress',
      noProgressToDelete: 'You haven\'t made any progress to delete yet.',
      ok: 'OK',
      orderChronological: 'Chronological Order',
      orderBooks: 'Book Order',
      progressTitle: 'Plan progress',
      progressDaysCompleted: (read, total) => `${String(read)} of ${String(total)} days`,
      progressDaysRemaining: (remaining) => `${String(remaining)} days remaining`,
      streakDays: plural(
        'en',
        (n) => `${String(n)} day in a row`,
        (n) => `${String(n)} days in a row`,
      ),
      noReadForDays: plural(
        'en',
        (n) => `No reading for ${String(n)} day`,
        (n) => `No reading for ${String(n)} days`,
      ),
      weekNumber: (week) => `Week ${String(week)}`,
      weekProgressSummary: (read, total) => `${String(read)} of ${String(total)} days`,
      dayNumber: (day) => `Day ${String(day)}`,
      dayRead: (day) => `Day ${String(day)} read`,
      todayBadge: 'Today',
      chipOverdue: 'Overdue',
      heroKicker: {
        new: 'Your first reading',
        today: "Today's reading",
        ahead: "You're ahead",
        behind: 'Pick up where you left off',
        caughtUp: "You're up to date",
      },
      heroTomorrowDay: (day) => `Tomorrow · Day ${String(day)}`,
      heroNextDay: (day) => `Next · Day ${String(day)}`,
      heroDayOfTotal: (day, total) => `Day ${String(day)} of ${String(total)}`,
      heroBehindDay: (day, date) => `Day ${String(day)} · ${date}`,
      heroCaughtUpNote: 'All caught up! You have already read everything planned for today.',
      heroNewNote: 'Welcome! One chapter at a time — you can do this.',
      heroSkipToToday: (day, reading) => `Skip to today · Day ${String(day)} (${reading})`,
      daysAheadNote: plural(
        'en',
        (n) => `You're ${String(n)} day ahead of plan. Keep your pace.`,
        (n) => `You're ${String(n)} days ahead of plan. Keep your pace.`,
      ),
      daysBehindReassure: plural(
        'en',
        (n) => `You're ${String(n)} day behind — no rush.`,
        (n) => `You're ${String(n)} days behind — no rush.`,
      ),
      heroRead: {
        start: 'Start reading',
        readNow: 'Read now',
        readAhead: 'Read ahead',
        continue: 'Continue reading',
        resume: 'Resume reading',
      },
      markAsRead: 'Mark as read',
      doneTitle: 'Plan complete!',
      doneSubtitle: plural(
        'en',
        (n) => `What an achievement. ${String(n)} day in the Word.`,
        (n) => `What an achievement. ${String(n)} days in the Word.`,
      ),
      section: {
        current: 'This week',
        currentBehind: 'Pick up where you left off',
        upcoming: 'Up next',
        completed: 'Completed',
      },
      seeMoreWeeks: plural(
        'en',
        (n) => `See ${String(n)} more week`,
        (n) => `See ${String(n)} more weeks`,
      ),
      seeLess: 'See less',
      motivation: {
        overall_zero: 'Every journey starts with one page.',
        overall_early_start: 'Great start! The habit is forming.',
        overall_building_solid: "You're building something solid.",
        overall_approaching_third: 'Almost a third done. Keep going!',
        overall_past_thirty: 'Over 30% — impressive.',
        overall_halfway: 'Halfway there!',
        overall_more_than_half: 'Past the halfway mark. Consistency wins.',
        overall_three_quarters: "Three quarters done. Don't stop now.",
        overall_final_stretch: 'The final stretch is near.',
        overall_almost_there: 'Almost there. One last push!',
        overall_completed: 'Plan complete! What an achievement.',
        streak_1: 'First day — the hardest part is over.',
        streak_3: '3 days in a row. The habit is forming.',
        streak_7: "A whole week. You're consistent!",
        streak_14: 'Two weeks straight. What discipline!',
        streak_30: 'A month of faithfulness. Extraordinary.',
        streak_100: '100 days. This is life-changing.',
        day_not_started: "Today hasn't happened yet — there's still time.",
        day_started: 'You started your day in the Word.',
        day_completed: "Today's mission done!",
        day_one_overdue: 'Starting over takes courage too.',
        day_multiple_overdue: 'No guilt — get back to your rhythm.',
        milestone_entered_new_testament: "You've reached the New Testament!",
        milestone_first_book_completed: 'First book completed in the plan!',
      },
      motivationOnlyOneBookLeft: (book) => `Only ${book} left to go.`,
      motivationBookCompleted: (book) => `You finished ${book}. Next chapter!`,
    },
    books: {
      search: 'Search',
      searchPlaceholder: 'Search book...',
      clearSearch: 'Clear search',
      testament: 'Testament',
      testamentAll: 'All',
      filterOptions: { only_read: 'Read', only_unread: 'Unread', favorites: 'Favorites' },
      viewOptions: 'View Options',
      layout: 'Layout',
      layoutOptions: { list: 'List', grid: 'Spacious grid', grid_medium: 'Medium grid', grid_dense: 'Dense grid' },
      gridColumns: (count) => `Grid · ${String(count)} columns`,
      favorite: 'Favorite',
      completed: 'Completed',
      progress: (chapters, percentage) => `${chapters} chapters, ${percentage}`,
      booksCount: plural(
        'en',
        (n) => `${String(n)} book`,
        (n) => `${String(n)} books`,
      ),
      emptyTitle: 'No Books Found',
      emptyMessage: 'Try another search or turn off a filter.',
      searchGoTo: 'Go to',
      passageChapter: (chapter, count) => `Chapter ${String(chapter)} of ${String(count)}`,
      passageNoVersion: 'Download a Bible version to see the verse text here.',
      chapterRead: 'Chapter read',
      chapterNotFound: (book, count, chapter) =>
        `${book} goes up to chapter ${String(count)}. There is no chapter ${String(chapter)}.`,
      verseNotFound: (book, chapter, count, verse) =>
        `${book} ${String(chapter)} goes up to verse ${String(count)}. There is no verse ${String(verse)}.`,
      voiceSearch: 'Search by voice',
      voiceListening: 'Listening…',
      voiceHint: 'Say a book’s name, like “Psalms”.',
      voiceNotUnderstood: 'Didn’t catch that',
      voiceNotUnderstoodMessage: 'Try again, speaking clearly.',
      voiceCancel: 'Cancel',
      voiceRetry: 'Try again',
      microphone: 'Microphone',
      microphoneDeniedTitle: 'Microphone blocked',
      microphoneDeniedMessage: 'To search by voice, allow this site to use the microphone in your browser’s site settings.',
      microphoneDeniedDismiss: 'OK',
    },
    day: {
      dayTitle: (day) => `Day ${String(day)}`,
      weekTitle: (week) => `Week ${String(week)}`,
      askAi: 'Ask the AI',
      markDayRead: 'Mark as Read',
      markDayUnread: 'Mark as Unread',
      passagesSection: 'Passages',
      passagesProgress: (read, total) =>
        `${String(read)} of ${String(total)} ${total === 1 ? 'passage read' : 'passages read'}`,
      versesRange: (start, end) => `Verses ${String(start)}–${String(end)}`,
      statusRead: 'Read',
      statusUnread: 'Unread',
      closeDay: 'Close',
      markPassageRead: (passage) => `Mark ${passage} as read`,
      markPassageUnread: (passage) => `Mark ${passage} as unread`,
      studyTitle: 'Daily study',
      plannedReadDate: 'Planned Read Date',
      completedDate: 'Completed Date',
      noDateSet: 'No date set',
      editCompletedDate: 'Edit Completed Date',
      edit: 'Edit',
      selectTime: 'Select Time',
      notes: 'Notes',
      notesPlaceholder: "Write your personal notes about the day's passages…",
      clearNotes: 'Clear Notes',
      nothingToDelete: "There's nothing to delete yet",
      failedToToggleChapter: 'Failed to toggle chapter read status',
      ok: 'OK',
      cancel: 'Cancel',
      done: 'Done',
    },
    deleteNotes: {
      title: 'Delete Notes',
      message: 'Are you sure you want to delete the notes for this day? This action cannot be undone.',
      cancel: 'Cancel',
      confirm: 'Delete',
    },
    unsupportedRoute: {
      title: 'Not available on the web yet',
      message: 'For now, this screen is only in the app.',
      back: 'Back',
    },
    read: {
      chapterTitle: (book, chapter) => `${book} ${String(chapter)}`,
      actions: 'Reading actions',
      chapters: 'Chapters',
      readerAppearance: 'Reading appearance',
      chapterStudy: 'Study',
      changeBibleVersion: 'Change Bible Version',
      moreOptions: 'More options',
      annotations: 'Annotations',
      verticalReading: 'Vertical reading',
      readingRuler: 'Reading ruler',
      rulerHandle: 'Drag the reading ruler',
      rulerHeight: 'Band height',
      rulerLines: (lines) => (lines === 1 ? `${String(lines)} line` : `${String(lines)} lines`),
      rulerDecreaseHeight: 'Decrease the band height',
      rulerIncreaseHeight: 'Increase the band height',
      rulerDismiss: 'Turn off the reading ruler',
      rulerPosition: (line, lines) => `Line ${String(line)} of ${String(lines)}`,
      previousChapter: 'Previous',
      nextChapter: 'Next',
      markAsRead: 'Mark as Read',
      statusRead: 'Read',
      markAsUnreadHint: 'Marks the chapter as unread',
      highlighted: 'Highlighted',
      openNote: 'Open note',
      openHandwrittenNote: 'Open handwritten note',
      phraseHighlighted: 'Phrase highlighted',
      undoPhraseHighlight: 'Undo',
      phraseHint: 'Hold a word to highlight just a phrase.',
      phraseHintMouse: 'Drag over the text to highlight just a phrase.',
      phraseKeyboardHelp:
        'To select just a phrase, focus a verse and press Shift with the right or left arrow. Add Alt to move where the phrase starts.',
      dismissPhraseHint: 'Got it',
      studyCardTitle: 'Study this chapter',
      studyCardSubtitle: 'Summary, context and reflections · AI',
      studyCardSubtitleWithChapter: (chapter) => `${chapter} · Summary, context and reflections · AI`,
      unknownError: 'An unknown error occurred.',
      retry: 'Retry',
      chapterNotDownloaded: (book, chapter, version) =>
        `You haven't downloaded “${book} ${String(chapter)}” in the “${version}” version yet.`,
      downloadVersion: 'Download',
      downloadVersionWithSize: (size) => `Download (${size})`,
      downloadingProgress: (percent) => `Downloading ${percent}`,
      pausedProgress: (percent) => `Paused ${percent}`,
      resumeDownload: 'Resume download',
      sizeProgress: (downloaded, total) => `${downloaded} of ${total}`,
      statusWithSize: (status, size) => `${status} · ${size}`,
      manageBibleVersions: 'Manage Bible Versions',
    },
    listening: {
      listen: 'Listen',
      listenToChapter: 'Listen to the Chapter',
      nowPlaying: 'Now playing',
      openPlayer: 'Open the Player',
      preparing: 'Preparing the voice…',
      pausedAt: (verse) => `Paused at ${verse}`,
      backToVerse: (verse) => `Back to the Current Verse · ${verse}`,
      beingRead: 'Being read',
      close: 'Stop Listening',
      dismiss: 'Dismiss',
      finishOfferTitle: (chapter) => `${chapter} finished`,
      finishOfferContinuing: (chapter) => `Playing ${chapter}`,
      finishOfferDone: 'You heard the whole chapter',
      markAsRead: 'Mark as Read',
      interruptedTitle: 'Audio interrupted',
      resume: 'Resume',
      unlock: 'Unlock',
      lockedTitle: (chapter) => `Continue in ${chapter}`,
      lockedBody: 'Unlock it to keep listening, or get Pro',
      miniDay: (index, count, remaining) =>
        `Today’s reading · ${String(index)} of ${count === 1 ? '1 chapter' : `${String(count)} chapters`} · ${remaining} left`,
      miniFinished: 'Chapter finished · play to hear it again',
      miniNotLoaded: 'Paused · press play to listen',
      miniPaused: (remaining) => `Paused · ${remaining} left`,
      miniPlaying: (version, remaining) => `${version} · ${remaining} left`,
      nextVerse: 'Next Verse',
      previousVerse: 'Previous Verse',
      previousChapter: 'Previous Chapter',
      nextChapter: 'Next Chapter',
      pause: 'Pause',
      play: 'Play',
      sleepTimerEnded: 'Sleep timer ended · good night',
      retry: 'Try Again',
      signIn: 'Sign In',
      unavailable: {
        needs_connection: { title: () => 'No connection', body: 'Connect to the internet to listen to this chapter' },
        needs_sign_in: { title: () => 'Sign in to listen', body: 'Narrated chapters need an account' },
        version_unavailable: {
          title: (version) => `No narration for ${version}`,
          body: 'Pick another Bible version to listen',
        },
        audio_unavailable: { title: () => 'Audio unavailable', body: 'This chapter couldn’t be loaded right now' },
        narration_paused: {
          title: () => 'Narration paused for now',
          body: 'New chapters come back next month. Chapters already narrated still play.',
        },
        limit_reached: {
          title: () => 'You’ve used today’s free listening',
          body: 'It comes back tomorrow. With Pro you can listen to as many chapters as you want.',
        },
      },
      verseReference: (book, chapter, verse) => `${book} ${String(chapter)}:${String(verse)}`,
      sheetSubtitle: (version, verses, total) => `${version} version · ${String(verses)} verses · ${total}`,
      aiVoice: 'Narrated by AI-generated voices',
      autoNext: 'Continue to the Next Chapter',
      autoNextOn: (chapter) => `When it ends, moves on to ${chapter}`,
      autoNextOff: 'Stops at the end of this chapter',
      lockedSheet: (chapter) => `Unlock ${chapter} to keep listening`,
      verseOf: (index, count) => `Verse ${String(index)} of ${String(count)}`,
      timeRemaining: (elapsed, remaining) => `${elapsed} · ${remaining} left`,
      position: 'Position in the Chapter',
      sleepTimer: 'Sleep Timer',
      sleepTimerPausesIn: (time) => `Pauses in ${time}`,
      sleepTimerStopsAtEnd: 'Stops at the end of this chapter',
      sleepTimerOptions: {
        off: 'Off',
        fifteen_minutes: '15 min',
        thirty_minutes: '30 min',
        end_of_chapter: 'End of Chapter',
      },
      speed: 'Speed',
      speedOption: (speed) => `${speed}×`,
      wordHighlight: 'Highlight the Word Being Read',
      wordHighlightOn: 'Follow the text while you listen',
      wordHighlightOff: 'Only the verse being read is marked',
    },
    profile: {
      title: 'Profile',
      preferences: 'Preferences',
      themeOption: 'Theme',
      appLanguageOption: 'Language',
      bibleVersionOption: 'Bible version',
      startDate: 'Plan start date',
      connectWatchOption: 'Connect watch',
      studySuggestionOption: 'Study suggestion',
      studySuggestion: { dialog: 'Enabled · prominent notice', banner: 'Enabled · discreet banner', disabled: 'Disabled' },
      supportSection: 'Support & comments',
      connectionOption: 'Connection',
      contactSupportOption: 'Contact support',
      rateAppOption: 'Rate the app',
      rateStore: {
        message: 'Which store would you like to rate the app on?',
        playStore: 'Google Play',
        appStore: 'App Store',
        cancel: 'Cancel',
      },
      appSection: 'App',
      checkForUpdatesOption: 'Check for updates',
      checkForUpdatesChecking: 'Checking…',
      releaseNotesOption: 'Release Notes',
      releaseNotesSubtitle: 'See what changed',
      getMobileAppOption: 'Get the phone app',
      getMobileAppSubtitle: 'Android and iPhone',
      socialSection: 'Social',
      instagram: 'Instagram',
      accountDataSection: 'Account and data',
      deleteProgressOption: 'Delete all progress',
      deleteProgressSubtitle: 'Your account and subscription are kept',
      deleteAccountOption: 'Delete account',
      deleteAccountSubtitle: 'Permanently removes your account and all data',
      logout: 'Sign out',
      privacyPolicy: 'Privacy Policy',
      termsOfService: 'Terms of Service',
      privacyOptions: 'Privacy options',
      appVersion: (version) => `Version ${version}`,
      proAndSupport: 'Pro & Support',
      proSection: 'Pro',
      becomePro: 'Become Pro',
      becomeProSubtitle: 'Unlock exclusive features & support our mission.',
      youArePro: 'You\'re Pro',
      proDescription: 'Thank you for your support!',
      proEnded: 'Your Pro ended',
      paymentFailedKeepPro: 'Payment failed. Update it to keep Pro.',
      paymentFailedGetProBack: 'Payment failed. Update it to get Pro back.',
      donateOption: 'Donate',
      donateSubtitle: 'Support our work and help us keep the development.',
      themes: { light: 'Light', dark: 'Dark', system: 'System Default' },
      colorSchemes: {
        dynamic_colors: 'Dynamic colors',
        standard_contrast: 'Standard Contrast',
        medium_contrast: 'Medium Contrast',
        high_contrast: 'High Contrast',
      },
      todayDate: (date) => `Today, ${date}`,
      loggedOutTitle: 'You\'re not logged in',
      loggedOutSubtitle: 'Log in for a better experience.',
      noName: 'User',
      editProfile: 'Edit profile',
      photo: 'Profile photo',
      accountErrorTitle: 'Error',
      accountErrorSubtitle: 'There was an error while logging in.',
      signIn: 'Sign in',
      annotationsOption: 'Annotations',
      annotationsSummaryEmpty: 'Highlights, saved verses and notes',
      highlightCount: plural(
        'en',
        (count) => `${String(count)} highlight`,
        (count) => `${String(count)} highlights`,
      ),
      savedCount: plural(
        'en',
        (count) => `${String(count)} saved`,
        (count) => `${String(count)} saved`,
      ),
      noteCount: plural(
        'en',
        (count) => `${String(count)} note`,
        (count) => `${String(count)} notes`,
      ),
      otherVersionCount: (count, version) =>
        new Intl.PluralRules('en').select(count) === 'one'
          ? `${String(count)} mark in ${version}`
          : `${String(count)} marks in ${version}`,
      messages: {
        no_progress_to_delete: 'No progress to delete',
        login_requires_internet: 'You need an internet connection to sign in',
        logout_requires_internet: 'You need an internet connection to sign out safely',
        delete_account_requires_internet: 'Connect to the internet to delete your account',
        up_to_date: 'You\'re already on the latest version',
        update_check_failed: 'Couldn\'t check for updates. Check your connection and try again.',
      },
      ok: 'OK',
    },
    preferences: {
      themeTitle: 'Theme',
      appearance: 'Appearance',
      themes: { light: 'Light', dark: 'Dark', system: 'System' },
      dynamicColors: 'Dynamic colors',
      dynamicColorsInfo: 'Information',
      contrast: 'Contrast',
      contrasts: { standard: 'Standard', medium: 'Medium', high: 'High' },
      coverAnimations: 'Cover animations',
      coverAnimationsDescription: 'Turn off to keep the covers still',
      themeSyncDescription: 'Saves your theme to your account and applies it to all your devices',
      languageTitle: 'App Language',
      languageSyncDescription: 'Keep your language the same on all your devices',
      syncTitle: 'Sync across devices',
    },
    contactSupport: {
      title: 'Contact support',
      description: 'We\'ll open your email app with a ready message. Just describe the issue and send — support is 100% human, handled by real people.',
      emailTo: 'To',
      diagnosticsHeader: 'Will be included in the email',
      appVersionLabel: 'App version',
      platformLabel: 'Platform',
      languageLabel: 'Language',
      accountLabel: 'Account',
      subscriptionLabel: 'Subscription',
      accountNotConnected: 'Not connected',
      subscriptions: { free: 'Free', pro: 'Pro' },
      platforms: { android: 'Android', ios: 'iOS', desktop: 'Desktop', web: 'Web' },
      openEmail: 'Open email',
      copyEmail: 'Copy email address',
      emailCopied: 'Email copied to clipboard',
      channelsDescription: 'Write by WhatsApp or email. The message is ready, just describe the issue. A real person answers.',
      addressLabel: 'Support email',
      messageDiagnosticsHeader: 'Will be included in the message',
      emailOnlyAccountLabel: 'Account (email only)',
      whatsApp: 'WhatsApp',
      email: 'Email',
    },
    languageNames: { en: 'English', 'pt-BR': 'Portuguese (Brazil)', es: 'Spanish' },
    releaseNotes: {
      title: 'Release Notes',
      openOnGithub: 'Open on GitHub',
      tabs: { latest: 'Latest Update', upcoming: 'Future Versions', past_versions: 'Past Versions' },
      tagLatest: 'LATEST',
      tagUpcoming: 'NOT AVAILABLE YET',
      errorLoading: 'Failed to load release notes. Please try again later.',
      relativeDate: {
        today: 'Today',
        yesterday: 'Yesterday',
        tomorrow: 'Tomorrow',
        daysAgo: plural(
          'en',
          (count) => `${String(count)} day ago`,
          (count) => `${String(count)} days ago`,
        ),
        lastWeek: 'Last week',
        weeksAgo: plural(
          'en',
          (count) => `${String(count)} week ago`,
          (count) => `${String(count)} weeks ago`,
        ),
        lastMonth: 'Last month',
        monthsAgo: plural(
          'en',
          (count) => `${String(count)} month ago`,
          (count) => `${String(count)} months ago`,
        ),
      },
    },
    bibleVersion: {
      title: 'Bible Version',
      description: 'Download to read offline and choose your default version.',
      syncDescription:
        'When on, the version you pick is used on all your devices. When off, each one keeps its own.',
      download: 'Download',
      pause: 'Pause',
      resume: 'Resume',
      delete: 'Delete',
      update: 'Update',
      downloaded: 'Downloaded',
      downloadingProgress: (percent) => `Downloading ${percent}%`,
      pausedProgress: (percent) => `Paused ${percent}%`,
      tapToDownload: 'Tap to download',
      waitingForDownload: 'Chosen on another device. Used here once downloaded.',
      updateAvailable: 'Update available',
      statusWithSize: (status, size) => `${status} · ${size}`,
      sizeProgress: (done, total) => `${done} of ${total}`,
      megabytes: (whole, tenth) => `${String(whole)}.${String(tenth)} MB`,
      loadError: "Couldn't load the Bible versions. Try again.",
      tryAgain: 'Try Again',
      back: 'Back',
      close: 'Close',
      search: 'Search versions',
      clearSearch: 'Clear search',
      filterDownloaded: 'Downloaded',
      filterLanguage: 'Language',
      noResultsTitle: 'No versions found',
      noResultsQuery: (query) => `Nothing matches “${query}”.`,
      noResultsFilters: 'No version matches the filters you picked.',
      clearFilters: 'Clear filters',
    },
    editPlanStartDate: { title: 'Plan start date', ok: 'OK', cancel: 'Cancel' },
    studySuggestion: {
      title: 'Study suggestion',
      scopeNote: 'Applies only to the chapter reading screen.',
      description:
        "When you mark the last chapter planned for the day, the app offers that day's study. It's an analysis that brings together all the passages you read, different from each chapter's study.",
      toggleTitle: 'Show the suggestion',
      toggleSubtitleOn: "When you finish the day's last chapter",
      toggleSubtitleOff: "You won't see the suggestion",
      howItAppears: 'HOW IT APPEARS',
      modes: {
        dialog: {
          title: 'Prominent notice',
          description: "A window covers the screen with the day's summary and the button to generate the study.",
        },
        banner: {
          title: 'Discreet banner',
          description: "A strip at the bottom that doesn't interrupt your reading and goes away when dismissed.",
        },
      },
      messages: {
        enabled: 'Study suggestion enabled',
        disabled: "You won't see the suggestion anymore when you finish the day",
        mode_blocked: 'Enable the suggestion to choose how it appears',
      },
      syncDescription: 'Saves your study suggestion setting to your account and applies it to all your devices',
      ok: 'OK',
    },
    readerAppearance: {
      title: 'Reading appearance',
      textSize: 'Text size',
      textSizeSample: 'A',
      font: 'Font',
      fontPreview: 'Aa',
      fonts: {
        LORA: 'Lora',
        LITERATA: 'Literata',
        GARAMOND: 'Garamond',
        CRIMSON: 'Crimson',
        BITTER: 'Bitter',
        SYSTEM: 'System',
        NUNITO: 'Nunito',
        ATKINSON: 'Atkinson',
        DYSLEXIC: 'Dyslexic',
      },
      noteIcon: 'Note icon',
      noteIconDescription: 'Marks the verses you wrote notes on; tap it to open the note',
      verticalReading: 'Vertical reading',
      verticalReadingDescription: 'Keep going into the next or previous chapter without leaving the screen',
      ruler: 'Reading ruler',
      rulerDescription: 'Starts at the chapter title; drag the handle to move it',
      rulerDescriptionWide: 'The line under the cursor stays in focus',
    },
    login: {
      title: 'Log in',
      continueWith: { google: 'Continue with Google', apple: 'Continue with Apple' },
      testAccount: { free: 'Test account: Free', pro: 'Test account: Pro' },
      notNow: 'Not now',
      errors: {
        connection: "You're offline. Connect and try again.",
        server: "Our server is having trouble. It isn't your internet. Try again in a few minutes.",
        unconfirmed: "We couldn't reach the server. It may be your connection or a problem on our side.",
        slow_network: 'Your internet is slow. Use another network, if you can, and try again.',
        email_required: 'You need to share your email to sign in. Try again and choose to share it.',
        generic: 'Something went wrong. Please try again later.',
      },
      termsBefore: 'By continuing, you agree to our ',
      termsOfService: 'Terms of Service',
      termsBetween: ' and ',
      privacyPolicy: 'Privacy Policy',
      termsAfter: '.',
    },
    loginWarning: {
      title: 'Login required',
      messages: {
        purchase: 'Log in first so your Pro subscription stays linked to your account across all your devices.',
        day_study: 'Log in first so your free AI analyses stay linked to your account across all your devices.',
        chapter_study: 'Log in first so your free AI analyses stay linked to your account across all your devices.',
        ai_chat: 'Log in first so your conversations with the AI stay saved in your account across all your devices.',
        chapter_listening: 'Log in to listen to the chapters narrated with natural voices.',
        preferences_theme: 'Log in first to keep your theme synced across all your devices.',
        preferences_language: 'Log in first to keep your language synced across all your devices.',
        preferences_study_suggestion: 'Log in first to keep your study suggestion setting synced across all your devices.',
        preferences_bible_version: 'Log in first to keep your Bible version synced across all your devices.',
      },
      login: 'Log in',
      dismiss: 'Not now',
    },
    connection: {
      causes: {
        server: {
          title: 'Our server is having trouble',
          message: "It isn't your internet. Try again in a few minutes. You can keep reading.",
        },
        offline: {
          title: "You're offline",
          message: 'Connect to go on.',
        },
        unconfirmed: {
          title: "We couldn't reach the server",
          message: 'It may be your connection or a problem on our side.',
        },
        slow_network: {
          title: 'Your internet is slow',
          message: 'Move closer to the Wi-Fi or use another network, and try again.',
        },
      },
      retry: 'Try again',
      retrying: 'Trying…',
      autoRetry: 'The app tries again when the internet is back.',
      autoRetryAlone: 'The app tries again by itself.',
      understand: "What's going on",
      worksTitle: 'Still working',
      works: 'Reading the versions you downloaded, marking readings and writing notes.',
      savedTitle: 'Saved in this browser',
      saved: 'What you mark and write goes to your account when the connection is back.',
      savedSignedOut: 'What you mark and write stays here. When you sign in, it goes to your account.',
      waitsTitle: 'Needs the connection',
      waits: 'Signing in, downloading versions, studies, chat and audio.',
      tipsTitle: 'What you can try',
      tips: 'Switch between Wi-Fi and mobile data, pause your VPN or ad blocker and reload the page.',
      resolvedTitle: 'The connection is working again',
      close: 'Close',
      noticeUnderstand: 'Learn more',
      lastAttempt: (time) => `Last try: ${time}`,
      noticeSaved: 'What you marked is saved in this browser.',
      noticeSlow: 'Some screens may take a while.',
      serverChapterMessage: "It isn't your internet. You can download and read it once the server is back.",
      readDownloaded: 'Read in a downloaded version',
      storageTitle: 'This browser is out of space',
      storageMessage: "This chapter didn't fit. Free up space and try again.",
      manageVersions: 'Manage downloaded versions',
      sessionLost: 'Your session ended. What you marked is saved in this browser.',
      sessionLostLogin: 'Log in',
      subjects: {
        chapter: "This chapter isn't downloaded yet.",
        study: "The study didn't load.",
        episodes: "The episodes didn't load.",
        versions: "The Bible versions didn't load.",
      },
    },
    loginSyncNudge: {
      title: 'Save your progress',
      message:
        "You're not signed in, so this change is only saved on this device. Log in to back it up and keep it synced across your devices.",
      login: 'Log in',
      notNow: 'Not now',
      dontShowAgain: "Don't show again",
    },
    paymentFailed: {
      title: 'Your payment didn\'t go through',
      until: (a: string) => `The renewal of your Pro subscription couldn't be charged. Update your payment by ${a} to keep Pro.`,
      keep: 'The renewal of your Pro subscription couldn\'t be charged. Update your payment to keep Pro.',
      ended: 'Pro ended because the renewal couldn\'t be charged. Update your payment to get it back.',
      updatePayment: 'Update payment',
      seeSubscription: 'See subscription',
      notNow: 'Not now',
    },
    paywall: {
      titleBecome: 'Become',
      titlePro: 'Pro',
      subtitle: 'Deepen your study without limits.',
      choosePlan: 'Choose your plan',
      whatYouUnlock: 'WHAT YOU UNLOCK',
      features: {
        ai_day_study: {
          title: 'Unlimited daily study',
          description: 'Overview, historical context, and guided questions for every reading.',
        },
        ai_chapter_study: {
          title: 'Unlimited chapter study',
          description: 'Study any chapter of the Bible, as many times as you want.',
        },
        ai_chat: { title: 'Unlimited AI chat', description: 'Ask anything about the Bible and keep the conversation going.' },
        chapter_listening: {
          title: 'Unlimited chapter listening',
          description: 'Hear the chapters narrated by natural voices, with no daily limit.',
        },
        episodes: { title: 'Every episode', description: 'Listen to the full series of every book of the Bible.' },
        ad_free: { title: 'Ad-free', description: 'Read and study without interruptions.' },
        highlight_colors: {
          title: 'Full highlight palette',
          description: 'Unlock every preset color and create your own.',
        },
        share_image_style: {
          title: 'Verse cards your way',
          description: 'Pick any color, use your own photos and share without the Bible Planner mark.',
        },
      },
      unlimitedNotes: {
        title: 'Create Unlimited Notes',
        description: (maxFreeNotes) => `Free plan limited to ${String(maxFreeNotes)} notes.`,
      },
      plans: {
        monthly: { title: 'Monthly', description: 'Flexible, cancel anytime', perPeriod: 'per month', unit: 'month' },
        annual: { title: 'Annual', description: 'Billed annually', perPeriod: 'per year', unit: 'year' },
      },
      savePercent: (percent) => `SAVE ${String(percent)}%`,
      subscribe: 'Subscribe',
      alreadySubscribed: 'Already subscribed?',
      restorePurchase: 'Restore your purchase.',
      autoRenewal: (price, perPeriod) => `Renews automatically at ${price} ${perPeriod} until you cancel.`,
      paymentInfo: (storeName) => `Secure payment via ${storeName}. Cancel anytime.`,
      termsOfService: 'Terms of Service',
      privacyPolicy: 'Privacy Policy',
      finishInBrowser: 'Finish the payment in the tab that opened in your browser. Pro unlocks here on its own.',
      openAgain: 'Open again',
      loadError: 'Unable to load subscription options.',
      errors: {
        purchase_cancelled: () => 'Purchase was cancelled.',
        network: () => 'Network error. Please try again.',
        payment_pending: () => 'Payment is pending approval.',
        restore_purchase_failed: (storeName) => `No active subscription found in the ${storeName}.`,
        browser_checkout_not_confirmed: () =>
          'Purchase not confirmed yet. Finish the checkout in your browser — Pro unlocks automatically.',
        unknown: () => 'Something went wrong. Please try again.',
      },
      ok: 'OK',
    },
    paywallTeaser: {
      subscribe: 'Subscribe to Pro',
      reasons: {
        highlight_custom_color: {
          title: 'More colors with Pro',
          body: 'The first colors stay free. With Pro you get the whole palette and can mix your own colors to tell topics, promises and prayers apart.',
          dismiss: 'Use the free colors',
        },
        chapter_study_limit: {
          title: 'Your free studies are used up',
          body: 'You have used your free chapter studies. With Pro you can study any chapter, as many times as you want — along with unlimited day studies and chat.',
          dismiss: 'Not now',
        },
        chapter_listening_limit: {
          title: "You've used today's free listening",
          body: 'Each day you can unlock chapters to listen to with a short video. With Pro you can listen to any chapter, as many as you want — and keep going into the next one on its own.',
          dismiss: 'Not now',
        },
        chapter_listening_free_limit: {
          title: "You've used today's free listening",
          body: 'Free listening comes back tomorrow. With Pro you can listen to any chapter, as many as you want — and keep going into the next one on its own.',
          dismiss: 'Not now',
        },
        chapter_listening_pro_only: {
          title: 'Listen with Pro',
          body: 'With Pro you can listen to any chapter read by natural voices, as many as you want — and keep going into the next one on its own.',
          dismiss: 'Not now',
        },
        share_image_style: {
          title: 'Make the card yours with Pro',
          body: 'Fonts and the ready-made backgrounds stay free. With Pro you can pick any color, use your own photos and share without the Bible Planner mark.',
          dismiss: 'Use the free styles',
        },
      },
    },
    congrats: {
      title: 'Pro Unlocked',
      message: 'Enjoy full access to all features and exclusive content. Thank you for upgrading!',
      button: 'Start Exploring',
    },
    subscriptionDetails: {
      paymentFailed: 'Payment failed',
      active: 'Active',
      plans: { monthly: 'Pro / Monthly Plan', annual: 'Pro / Annual Plan', unknown: 'Pro Plan' },
      purchaseDate: 'Purchase Date',
      renews: 'Renews',
      origin: 'Origin',
      stores: { play_store: 'Google Play', app_store: 'App Store', web: 'Website' },
      title: 'Subscription',
      canceled: 'Canceled',
      pricePerMonth: (a: string) => `${a} per month`,
      pricePerYear: (a: string) => `${a} per year`,
      proUntil: 'Pro until',
      pendingRowLabel: (a: string) => `From ${a}`,
      pendingBannerAnnual: (a: string) => `Plan change scheduled: on ${a} you move to the annual plan. Until then, nothing changes.`,
      pendingBannerMonthly: (a: string) => `Plan change scheduled: on ${a} you move to the monthly plan. Until then, nothing changes.`,
      undoChange: 'Undo change',
      canceledBanner: (a: string) => `Your subscription won't renew. You stay Pro until ${a}.`,
      reactivate: 'Reactivate subscription',
      grantedTitle: 'Pro · Granted access',
      grantedPrice: 'No charge',
      grantedBanner: 'The Bible Planner team granted this Pro access. As there is no charge, there is no plan to change and no subscription to cancel.',
      since: 'Since',
      validUntil: 'Valid until',
      validity: 'Validity',
      noEndDate: 'No end date',
      websiteBanner: 'You subscribed on the website. Changing plans and canceling happen in the subscriber portal.',
      manageOnWebsite: 'Manage on the website',
      googlePlayBanner: 'You subscribed on Google Play. To change plans or cancel, use Google Play, which also opens on the web.',
      openGooglePlay: 'Open Google Play',
      appStoreOtherAppBanner: 'You subscribed on the App Store in the other Bible Planner app. Your Apple subscriptions list it.',
      appStoreElsewhereBanner: 'You subscribed on the App Store. To change plans or cancel, use an Apple device with the same account.',
      appleSubscriptions: 'Open Apple subscriptions',
      offlineBanner: 'No connection. Changing plans and canceling need the internet.',
      changePlan: 'Change plan',
      annualPlan: 'Annual plan',
      monthlyPlan: 'Monthly plan',
      savePercent: (a: number) => `SAVE ${String(a)}%`,
      switchToAnnual: 'Switch to annual',
      switchToMonthly: 'Switch to monthly',
      noteChargedTodayDaysAdded: 'Starts now. Google Play charges the annual price today and adds the days left on your monthly plan to your year.',
      noteChargedTodayRestRefunded: 'Starts now. The App Store charges the annual price today and refunds the unused part of your month.',
      noteAtNextRenewal: (a: string) => `Starts at your next renewal, on ${a}. Nothing is charged today.`,
      noteSwitchedNowBilledAtRenewal: (a: string) => `Switches now. Nothing is charged today: the monthly price is charged from your next renewal, on ${a}.`,
      notePortal: 'Opens the subscriber portal, where the change is made.',
      manageSection: 'Manage',
      cancelSubscription: 'Cancel subscription',
      billedByGooglePlay: 'Billed by Google Play.',
      billedByAppStore: 'Billed by the App Store.',
      billedByWebsite: 'Billed by the website.',
      freeKicker: 'FREE PLAN',
      freeTitle: 'Become Pro',
      freeSubtitle: 'Go deeper in your study without limits.',
      perkDayStudy: 'Unlimited daily study',
      perkChat: 'Unlimited AI chat',
      perkListening: 'Unlimited chapter listening',
      perkAdFree: 'No ads',
      seePro: 'See Pro',
      confirmSwitchAnnualTitle: 'Switch to the annual plan?',
      confirmSwitchMonthlyTitle: 'Switch to the monthly plan?',
      now: 'Now',
      newPlan: 'New plan',
      confirmBodyChargedTodayDaysAdded: 'The annual plan starts now. Google Play charges its full price today, and the days left on your monthly plan are added to your year, so you don\'t pay for them twice.',
      confirmBodyChargedTodayRestRefunded: 'The annual plan starts now. The App Store charges its price today and refunds the part of this month you haven\'t used.',
      confirmBodyAtNextRenewal: (a: string) => `The monthly plan starts at your next renewal, on ${a}. Nothing is charged today, and you keep everything until then.`,
      confirmBodySwitchedNowBilledAtRenewal: (a: string) => `You move to the monthly plan now and stay Pro without a break. Nothing is charged today: Google Play charges the monthly price from your next renewal, on ${a}.`,
      confirmBodyPortal: 'The change is made in the subscriber portal, in a new tab.',
      confirmChange: 'Confirm change',
      openPortal: 'Open portal',
      notNow: 'Not now',
      cancelTitle: 'Cancel your subscription?',
      cancelBody: (a: string) => `You stay Pro until ${a}. After that, you lose:`,
      cancelKept: 'Your notes, highlights and progress stay saved.',
      keepPro: 'Keep Pro',
      cancelOnGooglePlay: 'Cancel on Google Play',
      cancelOnAppStore: 'Cancel on the App Store',
      cancelInPortal: 'Cancel in the portal',
      cancelNoteGooglePlay: 'Google Play opens your subscription\'s page so you can finish.',
      cancelNoteAppStore: 'The App Store opens right here so you can finish.',
      cancelNotePortal: 'The subscriber portal opens in a new tab.',
      messageChargedToday: 'Done! You\'re on the annual plan now. It was charged today.',
      messageBilledFromRenewal: (a: string) => `Done! You're on the monthly plan now, first charged on ${a}.`,
      messageStartsAtRenewal: (a: string) => `Done! The monthly plan starts at your next renewal, on ${a}.`,
      messageSwitchedMonthly: 'Done! You\'re on the monthly plan now.',
      messageUndoneAnnual: 'Change undone. You stay on the annual plan.',
      messageUndoneMonthly: 'Change undone. You stay on the monthly plan.',
      messageFailed: 'Couldn\'t change the plan. Please try again.',
    },
    annotations: {
      title: 'Annotations',
      search: 'Search',
      searchPlaceholder: 'Search verse, book or note',
      clearSearch: 'Clear search',
      itemCount: plural('en', (n) => `${String(n)} item`, (n) => `${String(n)} items`),
      types: { all: 'All', highlights: 'Highlights', saved: 'Saved', notes: 'Notes' },
      filterBook: 'Book',
      allBooks: 'All books',
      filterDate: 'Date',
      periods: {
        any: 'Any date',
        today: 'Today',
        last_7_days: 'Last 7 days',
        last_30_days: 'Last 30 days',
        custom: 'Custom',
      },
      highlightColorSection: 'Highlight color',
      colorFilter: (color) => `Filter by ${color}`,
      colors: {
        teal: 'Teal',
        green: 'Green',
        yellow: 'Yellow',
        pink: 'Pink',
        orange: 'Orange',
        purple: 'Purple',
        custom: 'custom color',
      },
      clearFilters: 'Clear',
      rangeStart: 'Start date',
      rangeEnd: 'End date',
      apply: 'Apply',
      cancel: 'Cancel',
      today: 'Today',
      yesterday: 'Yesterday',
      openInChapter: 'Open in chapter',
      addNote: 'Add note',
      editNote: 'Edit note',
      share: 'Share',
      remove: 'Remove',
      moreOptions: 'More options',
      emptyTitle: 'Nothing marked yet',
      emptyBody: 'While reading, tap a verse to highlight, save or add a note. Everything shows up here.',
      noResultsTitle: 'No items match these filters',
      noResultsQuery: (query) => `No results for “${query}”`,
      noResultsQueryHint: 'We search the reference, the verse text and the notes.',
      noResultsFiltersHint: 'Try widening the period or changing the type.',
      noResultsClear: 'Clear filters',
      removeTitle: (passage) => `Remove ${passage}?`,
      removeBody: 'Everything you marked on this passage will be removed. The text stays available in the reader.',
      removed: 'Removed from your annotations',
      ok: 'OK',
      otherVersionsEmptyTitle: 'Nothing marked in this version',
      otherVersionsEmptyBody: 'Your marks stay with the Bible version you made them in.',
      useVersion: (version) => `Use ${version}`,
      otherVersionCount: (count, version) =>
        plural('en', (n) => `${String(n)} mark in ${version}`, (n) => `${String(n)} marks in ${version}`)(count),
    },
    verseSelection: {
      reference: (book, chapter, verses) => `${book} ${String(chapter)}:${verses}`,
      close: 'Close',
      phraseSelected: 'Phrase selected',
      wholeVerse: 'Whole verse',
      palette: 'Highlight color',
      saveVerses: 'Save',
      savedVerses: 'Saved',
      addNote: 'Note',
      viewNote: 'View note',
      share: 'Share',
      copy: 'Copy',
      copied: 'Copied to the clipboard',
      proOnly: 'Pro only',
      colors: { teal: 'Teal', green: 'Green', yellow: 'Yellow', pink: 'Pink', orange: 'Orange', purple: 'Purple' },
      customColorNumber: (number) => `Custom color ${String(number)}`,
      addCustomColor: 'Add custom color',
      customColorHint: 'Right-click or press and hold a custom color to remove it from the palette',
      removeCustomColor: 'Remove from the palette',
      hue: 'Hue',
      saturationBrightness: 'Saturation and brightness',
      saturation: 'Saturation',
      brightness: 'Brightness',
      colorCode: 'Color code (hex or RGB)',
      colorCodeErrors: { not_a_code: 'Type a code like #3A7BD5', rgb_out_of_range: 'Each value goes from 0 to 255' },
      cancel: 'Cancel',
      applyColor: 'Apply color',
    },
    deleteHighlightColor: {
      title: 'Delete this color?',
      message:
        'You can take the color out of the palette and keep the highlights already made with it, or delete everything.',
      keepHighlights: 'Delete color, keep highlights',
      deleteAll: 'Delete color and highlights',
      cancel: 'Cancel',
      removedKept: 'Color removed from the palette. Highlights kept',
      removed: 'Custom color removed',
    },
    verseNote: {
      title: 'Note',
      editTitle: 'Edit note',
      phraseReference: (passage) => `${passage} · phrase`,
      delete: 'Delete note',
      deleteTitle: (passage) => `Delete the note on ${passage}?`,
      deleteBody: 'The text of this note will be deleted. The verses stay available in the reader.',
      deleteBodyWithHandwriting:
        'The text and the handwriting of this note will be deleted. The verses stay available in the reader.',
      deleteConfirm: 'Delete',
      cancel: 'Cancel',
      save: 'Save',
      placeholder: 'Write your reflection, prayer or observation about this passage…',
      text: 'Text',
    },
    noteDrawing: {
      handwritten: 'Handwritten',
      readOnlyHint:
        'Handwritten on another device. In this browser you can view and delete it; to write, use the keyboard.',
      notDownloaded:
        'Handwritten on another device, but not in this browser yet. It shows here once you are online and signed in to your account.',
      unsupported: 'Handwritten in a newer version of Bible Planner. Reload the page to see it.',
      clear: 'Clear handwriting',
      clearTitle: 'Clear the handwriting?',
      clearBody: 'The strokes in this note are erased. The typed text stays.',
      clearConfirm: 'Clear',
      cancel: 'Cancel',
      margin: 'Margin · read-only',
      marginVerses: (verses) => `v. ${verses}`,
    },
    addNotesFreeWarning: {
      title: 'Upgrade to Pro',
      dayMessage: (limit) =>
        `Free users can add notes to up to ${String(limit)} days. Subscribe to Pro to add unlimited notes.`,
      verseMessage: (limit) =>
        `Free users can add up to ${String(limit)} verse notes. Subscribe to Pro to add unlimited notes.`,
      seePlans: 'See Plans',
      cancel: 'Cancel',
    },
    listOptions: {
      sort: 'Sort',
      sortBy: 'Sort By',
      sortOptions: {
        alphabetical_ascending: 'Alphabetical (A-Z)',
        alphabetical_descending: 'Alphabetical (Z-A)',
      },
      filter: 'Filter',
      searchShowingBefore: 'Showing ',
      searchShowingAfter: (typed) => ` · you typed “${typed}”`,
      searchDidYouMean: 'Did you mean:',
    },
    episodes: {
      filterOptions: {
        old_testament: 'Old Testament',
        new_testament: 'New Testament',
        not_started: 'Not started',
        in_progress: 'In progress',
        completed: 'Completed',
        downloaded: 'Downloaded',
      },
      filterTestament: 'Testament',
      filterProgress: 'Progress',
      filterDownloads: 'Downloads',
      search: 'Search series…',
      clearSearch: 'Clear search',
      continueListening: 'Continue listening',
      startHere: 'Start here',
      forYourReading: (book) => `For your reading of ${book}`,
      upNext: 'Up next',
      listenAgainTitle: 'Listen again',
      about: 'Each book of the Bible as a series of episodes, with its story and its context.',
      aboutFree: 'The introductions are free.',
      startFree: (minutes) => `Start · Free · ${String(minutes)} min`,
      continueBook: (book) => `Continue ${book}`,
      freeIntroduction: 'Free introduction',
      pro: 'Pro',
      partIntroduction: 'Introduction',
      partRange: (first, last) => `Episodes ${String(first)}–${String(last)}`,
      durationMinutes: (minutes) => `${String(minutes)} min`,
      chaptersRange: (first, last) => `Chapters ${String(first)}–${String(last)}`,
      chapter: (chapter) => `Chapter ${String(chapter)}`,
      episodeNumber: introducedBy('Introduction', (episode) => `Ep. ${String(episode)}`),
      statePro: 'Pro episode',
      stateListened: 'Completed',
      statePlaying: 'Playing',
      statePaused: 'Paused',
      emptySearch: 'No series found',
      searchEpisodes: 'Episodes',
      voiceHint: 'Say a book or a chapter, like “Genesis 3”.',
      failed: "Couldn't load the episodes. Try again.",
      appCheckFailed: "Couldn't verify this copy of the app, so the episodes can't load. Update the app and try again.",
      partialFailed: "Some series couldn't load.",
      retry: 'Retry',
      back: 'Back',
      close: 'Close',
      notPublished: "This series isn't available yet.",
      episodesCount: plural(
        'en',
        (n) => `${String(n)} episode`,
        (n) => `${String(n)} episodes`,
      ),
      continueEpisode: introducedBy('Continue · Introduction', (episode) => `Continue · Ep. ${String(episode)}`),
      startEpisode: introducedBy('Start · Introduction', (episode) => `Start · Ep. ${String(episode)}`),
      listenAgain: 'Listen again',
      progress: (listened, total, percent) =>
        `${String(listened)} / ${String(total)} completed · ${String(percent)}%`,
      playbackFailed: "Couldn't play this episode.",
      moreOptions: 'More options',
      markListened: 'Mark as completed',
      markNotListened: 'Mark as not completed',
      comingSoon: 'Coming soon',
      comingSoonBody: 'This book\'s episodes are on the way.',
      seriesCompleted: 'Series complete',
      seriesCompletedTitle: (book) => `You finished ${book}!`,
      seriesCompletedMessage: plural(
        'en',
        () => "You heard the series' only episode to the end.",
        (n) => `You heard all ${String(n)} episodes of the series to the end.`,
      ),
      seriesCompletedOk: 'Amen',
    },
    episodeLink: {
      continueInApp: 'Continue in the app',
      open: 'Open',
      proEpisode: (episode) => `Episode ${String(episode)} · Pro`,
      learnPro: 'See Pro',
      listenIntro: 'Listen to the introduction',
      unavailableTitle: "This episode isn't available",
      unavailableMessage: "The link may be incomplete, or the episode isn't published yet.",
      seeEpisodes: 'See episodes',
    },
    episodeMiniPlayer: {
      nowPlaying: 'Episode playing',
      position: 'Position',
      openPlayer: 'Open the episode player',
      play: 'Play',
      pause: 'Pause',
      retry: 'Try again',
      listenAgain: 'Listen again',
      stop: 'Stop episode',
      show: 'Show the mini player',
    },
    episodePlayer: {
      title: introducedInBookBy('Introduction', (episode) => `Episode ${String(episode)}`),
      episode: introducedBy('Introduction', (episode) => `Episode ${String(episode)}`),
      episodeOf: (episode, count) =>
        introducedBy('Introduction', (number) => `Episode ${String(number)} of ${String(count)}`)(episode),
      chapter: (book, chapter) => `${book} ${String(chapter)}`,
      chapters: (book, first, last) => `${book} ${String(first)}–${String(last)}`,
      position: 'Position',
      positionValue: (elapsed, remaining) => `${elapsed}, ${remaining} left`,
      play: 'Play',
      pause: 'Pause',
      skipBackward: 'Back 10 seconds',
      skipForward: 'Forward 10 seconds',
      speed: 'Speed',
      speedValue: (speed) => `${speed}×`,
      speedSlower: 'Slower',
      speedFaster: 'Faster',
      speedNormal: 'Normal',
      speedNormalValue: (speed) => `${speed}×, normal`,
      subtitles: 'Subtitles',
      showSubtitles: 'Show subtitles',
      showSpeaker: 'Show who is speaking',
      showSpeakerDescription: 'Puts the name of who speaks before each subtitle.',
      audioLanguage: 'Audio language',
      audioLanguageDescription: 'When you switch, the episode continues at the same line.',
      sleepTimer: 'Sleep timer',
      sleepTimerOptions: {
        off: 'Off',
        fifteen_minutes: '15 minutes',
        thirty_minutes: '30 minutes',
        end_of_chapter: 'End of episode',
      },
      sleepTimerRemaining: (time) => `${time} left`,
      speaking: (name) => `${name} speaking`,
      subtitleSpeaker: (name) => `${name}:`,
      quote: (text) => `“${text}”`,
      openReference: (reference) => `Open ${reference} in the reader`,
      loading: 'Loading episode…',
      offlineTitle: 'No connection',
      offlineBody: 'Connect to the internet to listen to this episode.',
      failedTitle: "Couldn't load this episode",
      failedBody: 'Try again in a moment.',
      stopped: "This episode isn't playing right now.",
      retry: 'Try again',
      finished: 'Episode finished',
      nextCountdown: (episode, seconds) => `Episode ${String(episode)} · starts in ${String(seconds)} s`,
      nextPro: (episode) => `Episode ${String(episode)} · Pro`,
      nextTitle: (title) => `Next: ${title}`,
      listenNow: 'Listen now',
      listenAgain: 'Listen again',
      cancel: 'Cancel',
      seePro: 'See Pro',
      transcript: 'Transcript',
      like: 'Like',
      dislike: 'Dislike',
      transcriptHint: 'Select a line to jump to it',
      fullScreen: 'Full screen',
      exitFullScreen: 'Exit full screen',
      theaterMode: 'Theater mode',
      exitTheaterMode: 'Default view',
      mute: 'Mute',
      unmute: 'Unmute',
      volume: 'Volume',
      backToSettings: 'Back to settings',
      minimize: 'Minimize player',
      settings: 'Player settings',
      subtitlesOn: 'Subtitles: on',
      subtitlesOff: 'Subtitles: off',
      hideSubtitles: 'Hide subtitles',
      audioOnly: 'Audio only',
      autoplay: 'Autoplay',
      autoplayOn: 'Autoplay is on',
      autoplayOff: 'Autoplay is off',
      previousEpisode: 'Previous episode',
      nextEpisode: 'Next episode',
      episodes: 'Episodes',
      episodesOf: (book) => `Episodes of ${book}`,
      finishedCount: (finished, total) => `${String(finished)} / ${String(total)} completed`,
      openTranscript: 'Open transcript',
      closeTranscript: 'Close transcript',
      parts: 'In this episode',
      partCurrent: 'Playing now',
      shortcuts: 'Keyboard shortcuts',
      shortcutsHint: 'Choose a key to change it.',
      shortcutEdit: {
        change: (shortcut, key) => `Change ${shortcut}: ${key}`,
        pressKey: 'Press a key',
        noKey: 'No key',
        unsupported: 'Use a single key, alone or with Shift.',
        reserved: (key) => `The ${key} key can’t be used for another action.`,
        conflict: (key, shortcut) => `${key} is already used by “${shortcut}”.`,
        replace: 'Replace',
        restore: 'Restore default keys',
      },
      shortcutsVolumeNote: '↑ and ↓ change the volume after a click on the video. Anywhere else they scroll the page.',
      shortcutGroups: {
        playback: 'Playback',
        picture_and_sound: 'Picture and sound',
      },
      shortcutNames: {
        play_pause: 'Play or pause',
        skip_backward_short: 'Go back 5 seconds',
        skip_forward_short: 'Go forward 5 seconds',
        skip_backward: 'Go back 10 seconds',
        skip_forward: 'Go forward 10 seconds',
        seek_to_start: 'Go to the start',
        seek_to_end: 'Go to the end',
        seek_to_percent: 'Go to a point in the episode (0–90%)',
        slower: 'Slower',
        faster: 'Faster',
        previous_episode: 'Previous episode',
        next_episode: 'Next episode',
        full_screen: 'Full screen',
        theater_mode: 'Theater mode',
        minimize: 'Minimize player',
        subtitles: 'Subtitles',
        transcript: 'Transcript',
        mute: 'Mute',
        volume_up: 'Volume up',
        volume_down: 'Volume down',
        shortcuts_list: 'Keyboard shortcuts',
      },
      keyOr: 'or',
      keyNames: {
        space: 'Space',
        left: 'Left arrow',
        right: 'Right arrow',
        up: 'Up arrow',
        down: 'Down arrow',
        digits: '0 to 9',
      },
      controlsShortcuts: 'Player',
      episodeActions: 'Episode',
      linkActions: 'Link',
      share: 'Share',
      shareEpisode: 'Share episode',
      episodeLink: 'Episode link',
      copy: 'Copy',
      copied: 'Copied',
      shareVia: 'Share via…',
      startAt: (time) => `Start at ${time}`,
      copyLink: 'Copy episode link',
      copyLinkAt: (time) => `Copy link at this moment (${time})`,
      linkCopied: 'Link copied',
      linkCopyFailed: "Couldn't copy the link",
    },
    bookDetails: {
      back: 'Back',
      close: 'Close',
      favorite: 'Favorite',
      readingProgress: 'Reading Progress',
      readCount: (read, total) => `${String(read)} / ${String(total)} read`,
      coverReadCount: (read, total) => `${String(read)} of ${String(total)} read`,
      synopsis: 'Synopsis',
      showMore: 'Show More',
      showLess: 'Show Less',
      chapters: 'Chapters',
      markAllAsRead: 'Mark All as Read',
      markAllAsUnread: 'Mark All as Unread',
      unmarkAllTitle: 'Mark all as unread?',
      unmarkAllMessage: (chapters, book) =>
        plural(
          'en',
          () => `The chapter of ${book} goes back to unread.`,
          (n) => `The ${String(n)} chapters of ${book} go back to unread.`,
        )(chapters),
      unmarkAllCancel: 'Cancel',
      unmarkAllConfirm: 'Unmark',
      chapterRead: 'Read',
      chapterUnread: 'Unread',
      episodesSeries: plural(
        'en',
        (n) => `Series · ${String(n)} episode`,
        (n) => `Series · ${String(n)} episodes`,
      ),
    },
    cover: {
      passages: (first, second, third) => {
        if (second === undefined) return `Inspired by ${first}`
        if (third === undefined) return `Inspired by ${first} and ${second}`
        return `Inspired by ${first}, ${second} and ${third}`
      },
      replayFinale: "Play the cover's finale again",
    },
    bookFinale: {
      title: (book) => `You finished ${book}`,
      continue: 'Continue',
    },
    dayReadingComplete: {
      ok: 'OK',
      kickerToday: 'TODAY’S READING COMPLETE',
      kickerOtherDay: (day) => `READING FOR ${day} COMPLETE`,
      titleOnTime: (reading) => `You finished ${reading}`,
      titleOverdue: (day) => `You caught up on ${day}`,
      titleEarly: (day) => `You got ahead to ${day}`,
      bodyOnTime: plural(
        'en',
        () =>
          'This was the last chapter planned for today. The daily study brings the passage together in one place — it’s different from this chapter’s study.',
        (n) =>
          `This was the last chapter planned for today. The daily study brings the ${String(n)} passages together in one place — it’s different from this chapter’s study.`,
      ),
      bodyOverdue: (count, day) =>
        plural(
          'en',
          () =>
            `This was the last chapter planned for ${day}, a reading that was overdue. That day’s study brings the passage together in one place — it’s different from this chapter’s study.`,
          (n) =>
            `This was the last chapter planned for ${day}, a reading that was overdue. That day’s study brings the ${String(n)} passages together in one place — it’s different from this chapter’s study.`,
        )(count),
      bodyEarly: (count, day) =>
        plural(
          'en',
          () =>
            `This was the last chapter planned for ${day}, a reading you got ahead on. That day’s study brings the passage together in one place — it’s different from this chapter’s study.`,
          (n) =>
            `This was the last chapter planned for ${day}, a reading you got ahead on. That day’s study brings the ${String(n)} passages together in one place — it’s different from this chapter’s study.`,
        )(count),
      cardTitleToday: 'Daily study',
      cardTitleOtherDay: (day) => `Study for ${day}`,
      cardSubtitle: (reading, count) =>
        plural(
          'en',
          () => `${reading} · summary, context and reflection for the chapter`,
          (n) => `${reading} · summary, context and reflections for the ${String(n)} chapters`,
        )(count),
      ctaGenerateToday: 'Generate Today’s Study',
      ctaGenerateOtherDay: 'Generate That Day’s Study',
      ctaViewToday: 'View Today’s Study',
      ctaViewOtherDay: 'View That Day’s Study',
      ctaSubscribe: 'Subscribe to Pro',
      ctaUnlock: 'Unlock',
      quotaHint: (remaining, limit) =>
        plural(
          'en',
          (n) => `${String(n)} of ${String(limit)} free analysis left · generating uses 1`,
          (n) => `${String(n)} of ${String(limit)} free analyses left · generating uses 1`,
        )(remaining),
      quotaExhausted: plural(
        'en',
        (n) => `Your ${String(n)} free analysis is used up`,
        (n) => `Your ${String(n)} free analyses are used up`,
      ),
      neverShow: 'Don’t Show Again',
      messages: {
        offline: 'You’re offline right now, so the study can’t be generated.',
        never_show_confirmation:
          'You won’t see this suggestion anymore. You can turn it back on in Profile › Preferences.',
      },
    },
    pendingBibleUpdates: {
      updateAvailable: 'Update available',
      updatesAvailable: 'Updates available',
      description: 'New revisions for versions you downloaded. Choose which to update.',
      update: 'Update',
      updateCount: (count) => `Update (${String(count)})`,
      cancel: 'Cancel',
    },
    deleteVersion: {
      title: 'Delete Bible Version',
      message: 'Are you sure you want to delete this downloaded version?',
      confirm: 'Delete',
      cancel: 'Cancel',
    },
    connectWatch: {
      title: 'Connect watch',
      description: 'Enter the code shown on your watch.',
      codeLabel: 'Watch code',
      connect: 'Connect',
      connecting: 'Connecting',
      connected: (deviceName) => `${deviceName} connected to your account`,
      problems: {
        invalid_code: 'Wrong or expired code. Check the code on your watch.',
        too_many_attempts: 'Too many attempts. Wait a few minutes and try again.',
        account_without_email: 'Your account has no email, so it can’t be connected to a watch.',
        failed: 'Couldn’t connect your watch. Try again.',
        offline: 'No internet. Connect to continue.',
      },
    },
    mobileApp: {
      calloutTitle: 'Take it on your phone',
      calloutSubtitle: 'Android and iPhone',
      calloutDismiss: 'Dismiss',
      title: 'Get the app on your phone',
      description: 'Your plan, notes and highlights go with you when you sign in.',
      qrDescription: 'QR code to download Bible Planner',
      qrInstruction: "Point your phone's camera at the code to open its store.",
      appStore: 'App Store',
      playStore: 'Google Play',
    },
    donation: {
      title: 'Support this project',
      description: 'Your support helps keep the servers running and the word spreading. Every bit helps.',
      sections: {
        bitcoin: { title: 'Bitcoin', description: 'On-chain & Lightning' },
        usdt: { title: 'USDT', description: 'ERC20 / TRC20' },
        pix: { title: 'Brazilian Pix', description: 'Random Key & QR Code' },
        github: { title: 'GitHub Sponsors', description: 'Monthly or one-time' },
      },
      types: {
        btc_onchain: 'On-chain',
        btc_lightning: 'Lightning Network',
        usdt_erc20: 'ERC20',
        usdt_trc20: 'TRC20',
        pix: 'Random Key',
      },
      addressCopied: 'Address copied',
      copyHint: 'Copies the address',
      pixQrCode: 'QR Code',
      pixQrTitle: 'PIX QR Code',
      pixQrDescription: 'PIX QR Code',
      pixQrInstruction: 'Scan this QR code with your banking app',
      share: 'Share',
    },
    study: {
      chapterTitle: 'AI study',
      chapterHeroTitle: 'Chapter study',
      chapterHints: {
        generate: 'Generating uses 1 free analysis',
        generate_pro: 'Generate an overview of this chapter',
        view: 'Generate an overview of this chapter',
      },
      dayTitle: 'Daily study',
      dayHints: {
        generate: 'Generating uses 1 free analysis',
        generate_pro: "Generate an overview of this day's passages",
        view: "Overview of this day's passages",
      },
      buttons: { generate: 'Generate', view: 'View', unlock: 'Unlock', subscribe: 'Subscribe' },
      quotaFree: (count) => `${String(count)} free`,
      proBadge: 'PRO',
      generated: 'Generated',
      exhaustedSubtitle: (count) => `You have used your ${String(count)} free analyses`,
      generatingTitle: 'Preparing your study',
      chapterGeneratingSubtitle: (chapter) =>
        `The AI is reading ${chapter}. This can take up to 1 minute — you can close and come back anytime.`,
      chapterPhases: {
        reading: (chapter) => `Reading ${chapter}`,
        summary: 'Summarizing the chapter',
        context: 'Gathering context and characters',
        questions: 'Preparing reflection questions',
      },
      dayGeneratingSubtitle:
        "The AI is reading today's passages. This can take up to 1 minute — you can close and come back anytime.",
      dayPhases: [
        "Reading today's passages",
        'Summarizing each chapter',
        'Gathering the historical context',
        'Raising common questions',
      ],
      errorTitle: 'Generation failed',
      errorGeneric: 'Could not load the study. Try again.',
      retry: 'Try again',
      sections: {
        summary: 'SUMMARY',
        context: 'CONTEXT',
        outline: 'OUTLINE',
        peopleAndPlaces: 'PEOPLE AND PLACES',
        keyVerse: (reference) => `KEY VERSE · ${reference}`,
        crossReferences: 'CROSS REFERENCES',
        reflection: 'TO REFLECT ON',
      },
      keyVerseCaption: (reference, note) => `${reference} · ${note}`,
      share: 'Share',
      chat: 'Chat',
      disclaimer: 'AI-generated content to support understanding. It does not replace reading the full text.',
      showMore: 'Show more',
      showLess: 'Show less',
      tabs: { summary: 'Summary', context: 'Context', questions: 'Questions' },
      byChapter: 'BY CHAPTER',
      takeaways: 'In summary',
      contextTitle: 'Historical context',
      questionsTitle: 'Common questions',
      chatEntryTitle: 'Ask about this reading',
      chatEntryPlaceholder: (passage) => `Ask anything about ${passage}…`,
      chatEntryHint: "The chat already knows today's context",
      limitReached: "You've used all your free analyses.",
      offline: "You're offline right now, so the study can't be generated.",
      waitForGenerations: plural(
        'en',
        () => 'Wait for the current analysis to finish before generating a new one.',
        (n) => `Wait for the ${String(n)} ongoing analyses to finish before generating a new one.`,
      ),
      ok: 'OK',
    },
    chat: {
      title: 'Assistant',
      newShort: 'New',
      newConversation: 'New conversation',
      conversations: 'Conversations',
      conversationOptions: 'Conversation options',
      contextLoaded: (label) => `Chatting with the context of ${label} loaded`,
      contextEmpty: 'Ask about any reading in your plan or about the Bible',
      contextChip: (label) => `Context of ${label}`,
      welcomeWithContext: (label) =>
        `Hi! I can help you understand today's reading (${label}). Ask anything or tap a suggestion.`,
      welcomeGeneric:
        'Hi! I\'m your study assistant. I can help with what you have read in your plan or with any other question about the Bible. What would you like to talk about?',
      thinking: 'Thinking…',
      suggestionsLabel: 'SUGGESTIONS',
      suggestionBar: (count) => (count === 1 ? 'Suggestion' : `Suggestions (${String(count)})`),
      collapse: 'Collapse',
      expand: 'Expand',
      inputPlaceholderWithContext: (label) => `Ask about ${label}…`,
      inputPlaceholderGeneric: 'Ask about your readings…',
      send: 'Send',
      failedTitle: "The answer didn't come",
      failedMessage: 'Something went wrong. Try again.',
      retry: 'Try again',
      rateLimitTitle: 'Hold on a moment',
      rateLimitMessage:
        'You sent many questions in a row. This helps keep the service stable — you will be able to continue shortly.',
      rateLimitCountdown: (seconds) => `Available in ${String(seconds)}s`,
      cooldownInput: (seconds) => `Wait ${String(seconds)}s to send again`,
      lockedInput: 'Subscribe to keep asking',
      freeQuestionsLeft: plural(
        'en',
        (n) => `${String(n)} free question left`,
        (n) => `${String(n)} free questions left`,
      ),
      searchConversations: 'Search conversations',
      clearSearch: 'Clear search',
      close: 'Close',
      noConversationsFound: 'No conversations found',
      noConversationsTitle: 'No conversations yet',
      noConversationsBody: 'Your conversations with the assistant show up here. Start by asking about today\'s reading.',
      rename: 'Rename',
      confirmRename: 'Confirm',
      delete: 'Delete',
      deleteConfirmation: 'Delete this conversation?',
      cancel: 'Cancel',
      today: 'Today',
      yesterday: 'Yesterday',
      lastSevenDays: 'Last 7 days',
      monthYear: (month, year) => `${month} ${String(year)}`,
      activeNow: 'Active now',
      minutesAgo: plural(
        'en',
        (n) => `${String(n)} min ago`,
        (n) => `${String(n)} min ago`,
      ),
      hoursAgo: plural(
        'en',
        (n) => `${String(n)} hour ago`,
        (n) => `${String(n)} hours ago`,
      ),
    },
    account: {
      ok: 'OK',
      done: 'Done',
      details: {
        title: 'Account details',
        loginMethod: 'Login method',
        loginMethods: { google: 'Google', apple: 'Apple', other: 'Email' },
        lastLogin: 'Last login',
        createdAt: 'Account created on',
        unknown: '—',
        connectedDevices: 'Connected devices',
        devicesActive: plural('en', (n) => `${String(n)} active`, (n) => `${String(n)} active`),
        thisDevice: 'THIS DEVICE',
        deviceOptions: 'Device options',
        rename: 'Rename',
        signOut: 'Sign out',
        logout: 'Sign out of account',
        messages: {
          device_signed_out: 'Session ended on that device',
          action_error: 'Something went wrong. Please try again.',
        },
      },
      relativeTime: {
        justNow: 'Active now',
        minutesAgo: plural('en', (n) => `${String(n)} min ago`, (n) => `${String(n)} min ago`),
        hoursAgo: plural('en', (n) => `${String(n)} hour ago`, (n) => `${String(n)} hours ago`),
      },
      renameDevice: {
        title: 'Rename device',
        label: 'Device name',
        save: 'Save',
        cancel: 'Cancel',
        error: 'Something went wrong. Please try again.',
      },
      editProfile: { title: 'Edit profile', changeName: 'Change name', changeImage: 'Change image' },
      editName: {
        title: 'Your name',
        subtitle: 'How you want to be called in the app.',
        placeholder: 'Type your name',
        cancel: 'Cancel',
        save: 'Save',
        updated: 'Name updated',
      },
      photo: {
        title: 'Profile photo',
        useProvider: 'Use photo from your Google account',
        remove: 'Remove current photo',
        shortProvider: 'Google',
        shortRemove: 'Remove',
        close: 'Close',
        gallery: 'Choose from gallery',
        shortGallery: 'Gallery',
        messages: {
          photo_synced: 'Photo synced from your Google account',
          photo_removed: 'Photo removed',
          photo_updated: 'Profile photo updated',
          photo_unreadable: 'That file could not be read as an image.',
          photo_too_large: 'That image is too large. Pick one under 15 MB.',
        },
      },
      crop: {
        title: 'Adjust photo',
        hint: 'Drag and zoom to frame',
        cancel: 'Cancel',
        flipHorizontal: 'Horizontal',
        flipVertical: 'Vertical',
        rotate: 'Rotate',
        close: 'Close',
        zoom: 'Zoom',
      },
      logout: {
        title: 'Sign out',
        message: 'Are you sure you want to sign out of your account?',
        confirm: 'Sign out',
        cancel: 'Cancel',
        error: "Couldn't sign out. Please try again.",
        signOutAnyway: 'Sign out anyway',
        pendingChangesTitle: "Couldn't sign out",
        pendingChangesMessage: "We couldn't sync your latest changes before signing out. Try again, or stay signed in.",
        syncing: 'Syncing your progress…',
        endingSession: 'Ending session…',
        success: 'You signed out safely',
      },
      deleteAccount: {
        title: 'Delete your account?',
        message: 'This action is permanent and cannot be undone. The following will be deleted:',
        removesProgress: 'Progress, streak and reading plans',
        removesNotes: 'Highlights, notes and AI conversations',
        removesPreferences: 'Preferences and synced data',
        subscriptionWarning: (store) =>
          `Your Pro subscription is not cancelled automatically. Cancel it ${store} before deleting your account.`,
        stores: {
          play_store: 'on Google Play',
          app_store: 'on the App Store',
          web: 'on the website where you subscribed',
        },
        serversNote: 'Your data is permanently removed from our servers the moment you delete the account.',
        confirmationLabel: (keyword) => `Type ${keyword} to confirm`,
        deletingData: 'Removing your data…',
        closing: 'Closing your account…',
        deleted: 'Account deleted',
        confirm: 'Delete account',
        cancel: 'Cancel',
        success: 'Account deleted. We will miss you.',
        error: 'We could not delete your account. Please try again.',
      },
      deleteProgress: {
        title: 'Delete all progress?',
        message: 'This removes from all your devices and from the cloud:',
        messageSignedOut: 'This removes from this device:',
        removesChapters: 'Chapters you have read and your reading streak',
        removesPlans: 'Plans in progress and completed ones',
        keepsAccount: 'Your account, subscription and preferences are kept',
        keepsPreferences: 'Your subscription and preferences are kept',
        deleting: 'Deleting your progress…',
        deleted: 'Progress deleted',
        cancel: 'Cancel',
        confirm: 'Delete',
        error: 'Something went wrong. Please try again.',
      },
    },
    shareVerse: {
      title: 'Share',
      asText: 'As text',
      asTextDescription: 'Send the passage through the system share sheet',
      asImage: 'As an image',
      asImageDescription: 'A card for Stories and WhatsApp status',
      imageTitle: 'Share as an image',
      typography: 'Typography',
      background: 'Background',
      share: 'Share',
      appName: 'Bible Planner',
      addStreak: 'Add streak',
      removeStreak: 'Remove streak',
      removeWatermark: 'Remove mark',
      showWatermark: 'Show mark',
      customColor: 'Custom color',
      backgrounds: {
        VIOLET: 'Violet',
        MIDNIGHT: 'Midnight',
        PARCHMENT: 'Parchment',
        FOREST: 'Forest',
        WINE: 'Wine',
        SUNSET: 'Sunset',
        SKY: 'Sky',
        GRAPHITE: 'Graphite',
      },
      hue: 'Hue',
      lightness: 'Lightness',
      download: 'Save image',
      imageSaved: 'Image saved',
      imageSaveFailed: 'Couldn\'t save the image',
      textShareFailed: 'Couldn\'t share the text',
      imageRenderFailed: 'Couldn\'t create the image',
      photoLoadFailed: 'Couldn\'t open this photo',
      proOnly: 'Pro only',
      copied: 'Copied to the clipboard',
      streakDays: plural(
        'en',
        (count) => `${String(count)} day in a row`,
        (count) => `${String(count)} days in a row`,
      ),
      fonts: {
        LORA: 'Lora',
        PLAYFAIR: 'Playfair Display',
        DM_SERIF: 'DM Serif Display',
        GARAMOND: 'EB Garamond',
        CAVEAT: 'Caveat',
        MONTSERRAT: 'Montserrat',
      },
    },
  },
  'pt-BR': {
    appName: 'Planner Bíblico',
    newVersion: { available: 'Nova versão disponível', reload: 'Recarregar' },
    loading: 'Carregando',
    close: 'Fechar',
    mainNavigation: 'Navegação principal',
    breadcrumb: 'Você está em',
    back: 'Voltar',
    opensInNewTab: '(abre em uma nova aba)',
    syncStatus: {
      bringingData: 'Trazendo seus dados…',
      allSet: 'Tudo pronto',
      failed: 'Ainda não deu para trazer todos os seus dados. Vamos continuar tentando.',
    },
    tabs: { plans: 'Planos', books: 'Livros', episodes: 'Episódios', profile: 'Perfil' },
    error: { message: 'Algo deu errado. Por favor, tente novamente.', retry: 'Tentar novamente' },
    openElsewhere: {
      title: 'O Bible Planner está aberto em outra aba',
      message: 'Ele só funciona em uma aba por vez.',
      takeOver: 'Usar nesta aba',
      closeOthers: 'Feche as outras abas do Bible Planner para continuar.',
    },
    readingPlan: {
      planOrder: 'Ordem de leitura',
      moreOptions: 'Mais opções',
      editStartDay: 'Data de início do plano',
      deleteProgress: 'Excluir progresso',
      noProgressToDelete: 'Você não tem nenhum progresso para excluir ainda.',
      ok: 'OK',
      orderChronological: 'Ordem cronológica',
      orderBooks: 'Ordem dos livros',
      progressTitle: 'Progresso do plano',
      progressDaysCompleted: (read, total) => `${String(read)} de ${String(total)} dias`,
      progressDaysRemaining: (remaining) => `${String(remaining)} dias restantes`,
      streakDays: plural(
        'pt-BR',
        (n) => `${String(n)} dia seguido`,
        (n) => `${String(n)} dias seguidos`,
      ),
      noReadForDays: plural(
        'pt-BR',
        (n) => `Sem leitura há ${String(n)} dia`,
        (n) => `Sem leitura há ${String(n)} dias`,
      ),
      weekNumber: (week) => `Semana ${String(week)}`,
      weekProgressSummary: (read, total) => `${String(read)} de ${String(total)} dias`,
      dayNumber: (day) => `Dia ${String(day)}`,
      dayRead: (day) => `Dia ${String(day)} lido`,
      todayBadge: 'Hoje',
      chipOverdue: 'Atrasado',
      heroKicker: {
        new: 'Sua primeira leitura',
        today: 'Leitura de hoje',
        ahead: 'Você está adiantado',
        behind: 'Continue de onde parou',
        caughtUp: 'Você está em dia',
      },
      heroTomorrowDay: (day) => `Amanhã · Dia ${String(day)}`,
      heroNextDay: (day) => `Próxima · Dia ${String(day)}`,
      heroDayOfTotal: (day, total) => `Dia ${String(day)} de ${String(total)}`,
      heroBehindDay: (day, date) => `Dia ${String(day)} · ${date}`,
      heroCaughtUpNote: 'Tudo em dia! Você já leu o que estava planejado para hoje.',
      heroNewNote: 'Bem-vindo! Um capítulo de cada vez — você consegue.',
      heroSkipToToday: (day, reading) => `Pular para hoje · Dia ${String(day)} (${reading})`,
      daysAheadNote: plural(
        'pt-BR',
        (n) => `Você está ${String(n)} dia à frente do plano. Siga no seu ritmo.`,
        (n) => `Você está ${String(n)} dias à frente do plano. Siga no seu ritmo.`,
      ),
      daysBehindReassure: plural(
        'pt-BR',
        (n) => `Você está ${String(n)} dia atrás — sem pressa.`,
        (n) => `Você está ${String(n)} dias atrás — sem pressa.`,
      ),
      heroRead: {
        start: 'Começar a ler',
        readNow: 'Ler agora',
        readAhead: 'Adiantar leitura',
        continue: 'Continuar leitura',
        resume: 'Retomar leitura',
      },
      markAsRead: 'Marcar como lido',
      doneTitle: 'Plano concluído!',
      doneSubtitle: plural(
        'pt-BR',
        (n) => `Que conquista. ${String(n)} dia na Palavra.`,
        (n) => `Que conquista. ${String(n)} dias na Palavra.`,
      ),
      section: {
        current: 'Esta semana',
        currentBehind: 'Continuar de onde parou',
        upcoming: 'A seguir',
        completed: 'Concluídas',
      },
      seeMoreWeeks: plural(
        'pt-BR',
        (n) => `Ver mais ${String(n)} semana`,
        (n) => `Ver mais ${String(n)} semanas`,
      ),
      seeLess: 'Ver menos',
      motivation: {
        overall_zero: 'Tudo começa com uma página.',
        overall_early_start: 'Ótimo começo! O hábito está nascendo.',
        overall_building_solid: 'Você está construindo algo sólido.',
        overall_approaching_third: 'Quase um terço concluído. Continue!',
        overall_past_thirty: 'Você já passou de 30%! Impressionante.',
        overall_halfway: 'Metade do caminho percorrido!',
        overall_more_than_half: 'Mais da metade. A consistência é sua.',
        overall_three_quarters: 'Três quartos concluídos. Não pare agora.',
        overall_final_stretch: 'A reta final está chegando.',
        overall_almost_there: 'Quase lá. Um último esforço!',
        overall_completed: 'Plano concluído! Que conquista.',
        streak_1: 'Primeiro dia — o mais difícil já passou.',
        streak_3: '3 dias seguidos. O hábito está começando.',
        streak_7: 'Uma semana inteira. Você é constante!',
        streak_14: 'Duas semanas sem parar. Que disciplina!',
        streak_30: 'Um mês de fidelidade. Extraordinário.',
        streak_100: '100 dias. Isso é transformação de vida.',
        day_not_started: 'Hoje ainda não foi — tem tempo.',
        day_started: 'Você começou o dia na Palavra.',
        day_completed: 'Missão do dia cumprida!',
        day_one_overdue: 'Recomeçar também é coragem.',
        day_multiple_overdue: 'Sem culpa — volte ao seu ritmo.',
        milestone_entered_new_testament: 'Você chegou ao Novo Testamento!',
        milestone_first_book_completed: 'Primeiro livro concluído no plano!',
      },
      motivationOnlyOneBookLeft: (book) => `Apenas ${book} pela frente.`,
      motivationBookCompleted: (book) => `Você terminou ${book}. Próximo capítulo!`,
    },
    books: {
      search: 'Buscar',
      searchPlaceholder: 'Buscar livro...',
      clearSearch: 'Limpar busca',
      testament: 'Testamento',
      testamentAll: 'Todos',
      filterOptions: { only_read: 'Lidos', only_unread: 'Não lidos', favorites: 'Favoritos' },
      viewOptions: 'Opções de exibição',
      layout: 'Layout',
      layoutOptions: { list: 'Lista', grid: 'Grade espaçada', grid_medium: 'Grade média', grid_dense: 'Grade densa' },
      gridColumns: (count) => `Grade · ${String(count)} colunas`,
      favorite: 'Favorito',
      completed: 'Concluído',
      progress: (chapters, percentage) => `${chapters} capítulos, ${percentage}`,
      booksCount: plural(
        'pt-BR',
        (n) => `${String(n)} livro`,
        (n) => `${String(n)} livros`,
      ),
      emptyTitle: 'Nenhum livro encontrado',
      emptyMessage: 'Tente outra busca ou desative um filtro.',
      searchGoTo: 'Ir para',
      passageChapter: (chapter, count) => `Capítulo ${String(chapter)} de ${String(count)}`,
      passageNoVersion: 'Baixe uma versão da Bíblia para ver o texto do versículo aqui.',
      chapterRead: 'Capítulo lido',
      chapterNotFound: (book, count, chapter) =>
        `${book} vai até o capítulo ${String(count)}. Não existe o capítulo ${String(chapter)}.`,
      verseNotFound: (book, chapter, count, verse) =>
        `${book} ${String(chapter)} vai até o versículo ${String(count)}. Não existe o versículo ${String(verse)}.`,
      voiceSearch: 'Buscar por voz',
      voiceListening: 'Ouvindo…',
      voiceHint: 'Diga o nome de um livro, como “Salmos”.',
      voiceNotUnderstood: 'Não entendi',
      voiceNotUnderstoodMessage: 'Tente novamente, falando com clareza.',
      voiceCancel: 'Cancelar',
      voiceRetry: 'Tentar novamente',
      microphone: 'Microfone',
      microphoneDeniedTitle: 'Microfone bloqueado',
      microphoneDeniedMessage: 'Para buscar por voz, permita que este site use o microfone nas configurações do navegador.',
      microphoneDeniedDismiss: 'OK',
    },
    day: {
      dayTitle: (day) => `Dia ${String(day)}`,
      weekTitle: (week) => `Semana ${String(week)}`,
      askAi: 'Pergunte à IA',
      markDayRead: 'Marcar como lido',
      markDayUnread: 'Marcar como não lido',
      passagesSection: 'Passagens',
      passagesProgress: (read, total) =>
        `${String(read)} de ${String(total)} ${total === 1 ? 'passagem lida' : 'passagens lidas'}`,
      versesRange: (start, end) => `Versículos ${String(start)}–${String(end)}`,
      statusRead: 'Lido',
      statusUnread: 'Não lido',
      closeDay: 'Fechar',
      markPassageRead: (passage) => `Marcar ${passage} como lido`,
      markPassageUnread: (passage) => `Marcar ${passage} como não lido`,
      studyTitle: 'Estudo do dia',
      plannedReadDate: 'Data de leitura programada',
      completedDate: 'Data de conclusão',
      noDateSet: 'Nenhuma data definida',
      editCompletedDate: 'Editar data de conclusão',
      edit: 'Editar',
      selectTime: 'Selecionar hora',
      notes: 'Anotações',
      notesPlaceholder: 'Escreva suas anotações pessoais sobre as passagens do dia…',
      clearNotes: 'Limpar anotações',
      nothingToDelete: 'Não há nada para excluir ainda',
      failedToToggleChapter: 'Falha ao alternar o status de leitura do capítulo',
      ok: 'OK',
      cancel: 'Cancelar',
      done: 'Concluir',
    },
    deleteNotes: {
      title: 'Excluir anotações',
      message: 'Tem certeza de que deseja excluir as anotações deste dia? Esta ação não pode ser desfeita.',
      cancel: 'Cancelar',
      confirm: 'Excluir',
    },
    unsupportedRoute: {
      title: 'Não disponível na web ainda',
      message: 'Por enquanto, esta tela só está no app.',
      back: 'Voltar',
    },
    read: {
      chapterTitle: (book, chapter) => `${book} ${String(chapter)}`,
      actions: 'Ações da leitura',
      chapters: 'Capítulos',
      readerAppearance: 'Aparência da leitura',
      chapterStudy: 'Estudo',
      changeBibleVersion: 'Mudar versão da Bíblia',
      moreOptions: 'Mais opções',
      annotations: 'Marcações',
      verticalReading: 'Leitura vertical',
      readingRuler: 'Régua de leitura',
      rulerHandle: 'Arrastar a régua de leitura',
      rulerHeight: 'Altura da faixa',
      rulerLines: (lines) => (lines === 1 ? `${String(lines)} linha` : `${String(lines)} linhas`),
      rulerDecreaseHeight: 'Diminuir a altura da faixa',
      rulerIncreaseHeight: 'Aumentar a altura da faixa',
      rulerDismiss: 'Desligar a régua de leitura',
      rulerPosition: (line, lines) => `Linha ${String(line)} de ${String(lines)}`,
      previousChapter: 'Anterior',
      nextChapter: 'Próximo',
      markAsRead: 'Marcar como lido',
      statusRead: 'Lido',
      markAsUnreadHint: 'Marca o capítulo como não lido',
      highlighted: 'Destacado',
      openNote: 'Abrir anotação',
      openHandwrittenNote: 'Abrir anotação escrita à mão',
      phraseHighlighted: 'Trecho destacado',
      undoPhraseHighlight: 'Desfazer',
      phraseHint: 'Segure numa palavra para destacar só um trecho.',
      phraseHintMouse: 'Arraste sobre o texto para destacar só um trecho.',
      phraseKeyboardHelp:
        'Para selecionar só um trecho, vá até um versículo e pressione Shift com a seta para a direita ou para a esquerda. Use também Alt para mudar o início do trecho.',
      dismissPhraseHint: 'Entendi',
      studyCardTitle: 'Estudar este capítulo',
      studyCardSubtitle: 'Resumo, contexto e reflexões · IA',
      studyCardSubtitleWithChapter: (chapter) => `${chapter} · Resumo, contexto e reflexões · IA`,
      unknownError: 'Ocorreu um erro desconhecido.',
      retry: 'Tentar novamente',
      chapterNotDownloaded: (book, chapter, version) =>
        `Você ainda não baixou “${book} ${String(chapter)}” na versão “${version}”.`,
      downloadVersion: 'Baixar',
      downloadVersionWithSize: (size) => `Baixar (${size})`,
      downloadingProgress: (percent) => `Baixando ${percent}`,
      pausedProgress: (percent) => `Pausado ${percent}`,
      resumeDownload: 'Continuar download',
      sizeProgress: (downloaded, total) => `${downloaded} de ${total}`,
      statusWithSize: (status, size) => `${status} · ${size}`,
      manageBibleVersions: 'Gerenciar versões da Bíblia',
    },
    listening: {
      listen: 'Ouvir',
      listenToChapter: 'Ouvir o capítulo',
      nowPlaying: 'Tocando agora',
      openPlayer: 'Abrir o player',
      preparing: 'Preparando a voz…',
      pausedAt: (verse) => `Pausado em ${verse}`,
      backToVerse: (verse) => `Voltar ao versículo atual · ${verse}`,
      beingRead: 'Sendo lido',
      close: 'Parar de ouvir',
      dismiss: 'Dispensar',
      finishOfferTitle: (chapter) => `${chapter} concluído`,
      finishOfferContinuing: (chapter) => `Tocando ${chapter}`,
      finishOfferDone: 'Você ouviu o capítulo inteiro',
      markAsRead: 'Marcar como lido',
      interruptedTitle: 'Áudio interrompido',
      resume: 'Retomar',
      unlock: 'Liberar',
      lockedTitle: (chapter) => `Continuar em ${chapter}`,
      lockedBody: 'Libere para continuar ouvindo ou assine o Pro',
      miniDay: (index, count, remaining) =>
        `Leitura de hoje · ${String(index)} de ${count === 1 ? '1 capítulo' : `${String(count)} capítulos`} · ${remaining} restantes`,
      miniFinished: 'Capítulo concluído · toque para ouvir de novo',
      miniNotLoaded: 'Pausado · toque em play para ouvir',
      miniPaused: (remaining) => `Pausado · ${remaining} restantes`,
      miniPlaying: (version, remaining) => `${version} · ${remaining} restantes`,
      nextVerse: 'Próximo versículo',
      previousVerse: 'Versículo anterior',
      previousChapter: 'Capítulo anterior',
      nextChapter: 'Próximo capítulo',
      pause: 'Pausar',
      play: 'Tocar',
      sleepTimerEnded: 'Timer encerrado · boa noite',
      retry: 'Tentar novamente',
      signIn: 'Entrar',
      unavailable: {
        needs_connection: { title: () => 'Sem conexão', body: 'Conecte-se à internet para ouvir este capítulo' },
        needs_sign_in: { title: () => 'Entre para ouvir', body: 'Os capítulos narrados precisam de uma conta' },
        version_unavailable: {
          title: (version) => `Sem narração para a ${version}`,
          body: 'Escolha outra versão da Bíblia para ouvir',
        },
        audio_unavailable: { title: () => 'Áudio indisponível', body: 'Não foi possível carregar este capítulo agora' },
        narration_paused: {
          title: () => 'Narração pausada por enquanto',
          body: 'Novos capítulos voltam no mês que vem. Os já narrados continuam tocando.',
        },
        limit_reached: {
          title: () => 'Você já usou a escuta grátis de hoje',
          body: 'Ela volta amanhã. Com o Pro você ouve quantos capítulos quiser.',
        },
      },
      verseReference: (book, chapter, verse) => `${book} ${String(chapter)}:${String(verse)}`,
      sheetSubtitle: (version, verses, total) => `Versão ${version} · ${String(verses)} versículos · ${total}`,
      aiVoice: 'Narrado por vozes geradas por IA',
      autoNext: 'Continuar no próximo capítulo',
      autoNextOn: (chapter) => `Ao terminar, segue para ${chapter}`,
      autoNextOff: 'Para ao fim deste capítulo',
      lockedSheet: (chapter) => `Libere ${chapter} para continuar ouvindo`,
      verseOf: (index, count) => `Versículo ${String(index)} de ${String(count)}`,
      timeRemaining: (elapsed, remaining) => `${elapsed} · ${remaining} restantes`,
      position: 'Posição no capítulo',
      sleepTimer: 'Timer para dormir',
      sleepTimerPausesIn: (time) => `Pausa em ${time}`,
      sleepTimerStopsAtEnd: 'Para ao terminar este capítulo',
      sleepTimerOptions: {
        off: 'Desligado',
        fifteen_minutes: '15 min',
        thirty_minutes: '30 min',
        end_of_chapter: 'Fim do capítulo',
      },
      speed: 'Velocidade',
      speedOption: (speed) => `${speed}×`,
      wordHighlight: 'Destacar a palavra lida',
      wordHighlightOn: 'Acompanhe no texto enquanto ouve',
      wordHighlightOff: 'Só o versículo lido fica marcado',
    },
    profile: {
      title: 'Perfil',
      preferences: 'Preferências',
      themeOption: 'Tema',
      appLanguageOption: 'Idioma',
      bibleVersionOption: 'Versão da Bíblia',
      startDate: 'Data de início do plano',
      connectWatchOption: 'Conectar relógio',
      studySuggestionOption: 'Sugestão de estudo',
      studySuggestion: { dialog: 'Ativada · aviso em destaque', banner: 'Ativada · banner discreto', disabled: 'Desativada' },
      supportSection: 'Suporte e comentários',
      connectionOption: 'Conexão',
      contactSupportOption: 'Contatar suporte',
      rateAppOption: 'Avaliar o app',
      rateStore: {
        message: 'Em qual loja você quer avaliar o app?',
        playStore: 'Google Play',
        appStore: 'App Store',
        cancel: 'Cancelar',
      },
      appSection: 'App',
      checkForUpdatesOption: 'Buscar atualizações',
      checkForUpdatesChecking: 'Buscando…',
      releaseNotesOption: 'Notas de atualização',
      releaseNotesSubtitle: 'Veja o que mudou',
      getMobileAppOption: 'Baixar o app no celular',
      getMobileAppSubtitle: 'Android e iPhone',
      socialSection: 'Social',
      instagram: 'Instagram',
      accountDataSection: 'Conta e dados',
      deleteProgressOption: 'Excluir todo o progresso',
      deleteProgressSubtitle: 'Sua conta e assinatura são mantidas',
      deleteAccountOption: 'Excluir conta',
      deleteAccountSubtitle: 'Remove permanentemente sua conta e todos os dados',
      logout: 'Sair',
      privacyPolicy: 'Política de Privacidade',
      termsOfService: 'Termos de Serviço',
      privacyOptions: 'Opções de privacidade',
      appVersion: (version) => `Versão ${version}`,
      proAndSupport: 'Pro e suporte',
      proSection: 'Pro',
      becomePro: 'Seja Pro',
      becomeProSubtitle: 'Desbloqueie recursos exclusivos e apoie nossa missão.',
      youArePro: 'Você é Pro',
      proDescription: 'Obrigado pelo seu apoio!',
      proEnded: 'Seu Pro acabou',
      paymentFailedKeepPro: 'O pagamento falhou. Atualize para continuar Pro.',
      paymentFailedGetProBack: 'O pagamento falhou. Atualize para ter o Pro de volta.',
      donateOption: 'Doar',
      donateSubtitle: 'Apoie nosso trabalho e nos ajude a manter o desenvolvimento.',
      themes: { light: 'Claro', dark: 'Escuro', system: 'Padrão do sistema' },
      colorSchemes: {
        dynamic_colors: 'Cores dinâmicas',
        standard_contrast: 'Contraste padrão',
        medium_contrast: 'Contraste médio',
        high_contrast: 'Alto contraste',
      },
      todayDate: (date) => `Hoje, ${date}`,
      loggedOutTitle: 'Você não está logado',
      loggedOutSubtitle: 'Faça login para ter uma melhor experiência.',
      noName: 'Usuário',
      editProfile: 'Editar perfil',
      photo: 'Foto do perfil',
      accountErrorTitle: 'Erro',
      accountErrorSubtitle: 'Ocorreu um erro ao entrar na sua conta.',
      signIn: 'Entrar',
      annotationsOption: 'Marcações',
      annotationsSummaryEmpty: 'Destaques, versículos salvos e anotações',
      highlightCount: plural(
        'pt-BR',
        (count) => `${String(count)} destaque`,
        (count) => `${String(count)} destaques`,
      ),
      savedCount: plural(
        'pt-BR',
        (count) => `${String(count)} salvo`,
        (count) => `${String(count)} salvos`,
      ),
      noteCount: plural(
        'pt-BR',
        (count) => `${String(count)} anotação`,
        (count) => `${String(count)} anotações`,
      ),
      otherVersionCount: (count, version) =>
        new Intl.PluralRules('pt-BR').select(count) === 'one'
          ? `${String(count)} marcação em ${version}`
          : `${String(count)} marcações em ${version}`,
      messages: {
        no_progress_to_delete: 'Não há progresso para excluir',
        login_requires_internet: 'Você precisa de internet para entrar',
        logout_requires_internet: 'Você precisa de internet para sair com segurança',
        delete_account_requires_internet: 'Conecte-se à internet para excluir sua conta',
        up_to_date: 'Você já está na versão mais recente',
        update_check_failed: 'Não foi possível buscar atualizações. Verifique sua conexão e tente novamente.',
      },
      ok: 'OK',
    },
    preferences: {
      themeTitle: 'Tema',
      appearance: 'Aparência',
      themes: { light: 'Claro', dark: 'Escuro', system: 'Sistema' },
      dynamicColors: 'Cores dinâmicas',
      dynamicColorsInfo: 'Informação',
      contrast: 'Contraste',
      contrasts: { standard: 'Padrão', medium: 'Médio', high: 'Alto' },
      coverAnimations: 'Animações das capas',
      coverAnimationsDescription: 'Desative para deixar as capas paradas',
      themeSyncDescription: 'Salva seu tema na conta e aplica em todos os dispositivos',
      languageTitle: 'Idioma do aplicativo',
      languageSyncDescription: 'Mantenha seu idioma igual em todos os seus dispositivos',
      syncTitle: 'Sincronizar entre dispositivos',
    },
    contactSupport: {
      title: 'Contatar suporte',
      description: 'Vamos abrir seu app de e-mail com uma mensagem pronta. É só descrever o problema e enviar — o atendimento é 100% humanizado, feito por pessoas de verdade.',
      emailTo: 'Para',
      diagnosticsHeader: 'Será incluído no e-mail',
      appVersionLabel: 'Versão do app',
      platformLabel: 'Plataforma',
      languageLabel: 'Idioma',
      accountLabel: 'Conta',
      subscriptionLabel: 'Assinatura',
      accountNotConnected: 'Não conectada',
      subscriptions: { free: 'Gratuita', pro: 'Pro' },
      platforms: { android: 'Android', ios: 'iOS', desktop: 'Desktop', web: 'Web' },
      openEmail: 'Abrir e-mail',
      copyEmail: 'Copiar endereço de e-mail',
      emailCopied: 'E-mail copiado para a área de transferência',
      channelsDescription: 'Escreva por WhatsApp ou e-mail. A mensagem já vai pronta, é só descrever o problema. Quem responde é uma pessoa de verdade.',
      addressLabel: 'E-mail do suporte',
      messageDiagnosticsHeader: 'Será incluído na mensagem',
      emailOnlyAccountLabel: 'Conta (só no e-mail)',
      whatsApp: 'WhatsApp',
      email: 'E-mail',
    },
    languageNames: { en: 'Inglês', 'pt-BR': 'Português (Brasil)', es: 'Espanhol' },
    releaseNotes: {
      title: 'Notas de atualização',
      openOnGithub: 'Abrir no GitHub',
      tabs: { latest: 'Última atualização', upcoming: 'Versões futuras', past_versions: 'Versões anteriores' },
      tagLatest: 'RECENTE',
      tagUpcoming: 'NÃO DISPONÍVEL AINDA',
      errorLoading: 'Falha ao carregar as notas de atualização. Por favor, tente novamente mais tarde.',
      relativeDate: {
        today: 'Hoje',
        yesterday: 'Ontem',
        tomorrow: 'Amanhã',
        daysAgo: plural(
          'pt-BR',
          (count) => `${String(count)} dia atrás`,
          (count) => `${String(count)} dias atrás`,
        ),
        lastWeek: 'Semana passada',
        weeksAgo: plural(
          'pt-BR',
          (count) => `${String(count)} semana atrás`,
          (count) => `${String(count)} semanas atrás`,
        ),
        lastMonth: 'Mês passado',
        monthsAgo: plural(
          'pt-BR',
          (count) => `${String(count)} mês atrás`,
          (count) => `${String(count)} meses atrás`,
        ),
      },
    },
    bibleVersion: {
      title: 'Versão da Bíblia',
      description: 'Baixe para ler offline e escolha sua versão padrão.',
      syncDescription:
        'Quando ativo, a versão que você escolhe vale em todos os seus dispositivos. Quando não, cada um mantém a sua.',
      download: 'Baixar',
      pause: 'Pausar',
      resume: 'Retomar',
      delete: 'Excluir',
      update: 'Atualizar',
      downloaded: 'Baixado',
      downloadingProgress: (percent) => `Baixando ${percent}%`,
      pausedProgress: (percent) => `Pausado ${percent}%`,
      tapToDownload: 'Toque para baixar',
      waitingForDownload: 'Escolhida em outro aparelho. Será usada aqui depois de baixada.',
      updateAvailable: 'Atualização disponível',
      statusWithSize: (status, size) => `${status} · ${size}`,
      sizeProgress: (done, total) => `${done} de ${total}`,
      megabytes: (whole, tenth) => `${String(whole)},${String(tenth)} MB`,
      loadError: 'Não foi possível carregar as versões da Bíblia. Tente novamente.',
      tryAgain: 'Tentar novamente',
      back: 'Voltar',
      close: 'Fechar',
      search: 'Buscar versões',
      clearSearch: 'Limpar busca',
      filterDownloaded: 'Baixadas',
      filterLanguage: 'Idioma',
      noResultsTitle: 'Nenhuma versão encontrada',
      noResultsQuery: (query) => `Nada corresponde a “${query}”.`,
      noResultsFilters: 'Nenhuma versão corresponde aos filtros escolhidos.',
      clearFilters: 'Limpar filtros',
    },
    editPlanStartDate: { title: 'Data de início do plano', ok: 'OK', cancel: 'Cancelar' },
    studySuggestion: {
      title: 'Sugestão de estudo',
      scopeNote: 'Vale apenas para a tela de leitura do capítulo.',
      description:
        'Ao marcar o último capítulo programado para o dia, o app oferece o estudo daquele dia. É uma análise que reúne todas as passagens lidas, diferente do estudo de cada capítulo.',
      toggleTitle: 'Mostrar a sugestão',
      toggleSubtitleOn: 'Ao concluir o último capítulo do dia',
      toggleSubtitleOff: 'Você não verá a sugestão',
      howItAppears: 'COMO APARECE',
      modes: {
        dialog: {
          title: 'Aviso em destaque',
          description: 'Uma janela cobre a tela com o resumo do dia e o botão de gerar o estudo.',
        },
        banner: {
          title: 'Banner discreto',
          description: 'Uma faixa no rodapé que não interrompe a leitura e some ao ser dispensada.',
        },
      },
      messages: {
        enabled: 'Sugestão de estudo ativada',
        disabled: 'Você não verá mais a sugestão ao concluir o dia',
        mode_blocked: 'Ative a sugestão para escolher como ela aparece',
      },
      syncDescription: 'Salva sua sugestão de estudo na conta e aplica em todos os dispositivos',
      ok: 'OK',
    },
    readerAppearance: {
      title: 'Aparência da leitura',
      textSize: 'Tamanho do texto',
      textSizeSample: 'A',
      font: 'Fonte',
      fontPreview: 'Aa',
      fonts: {
        LORA: 'Lora',
        LITERATA: 'Literata',
        GARAMOND: 'Garamond',
        CRIMSON: 'Crimson',
        BITTER: 'Bitter',
        SYSTEM: 'Sistema',
        NUNITO: 'Nunito',
        ATKINSON: 'Atkinson',
        DYSLEXIC: 'Dislexia',
      },
      noteIcon: 'Ícone de anotações',
      noteIconDescription: 'Marca os versículos anotados; toque para abrir',
      verticalReading: 'Leitura vertical',
      verticalReadingDescription: 'Continue no capítulo seguinte ou no anterior sem sair da tela',
      ruler: 'Régua de leitura',
      rulerDescription: 'Começa no título do capítulo; arraste a alça para mover',
      rulerDescriptionWide: 'A linha sob o cursor fica em foco',
    },
    login: {
      title: 'Fazer login',
      continueWith: { google: 'Continuar com Google', apple: 'Continuar com Apple' },
      testAccount: { free: 'Conta de teste: Free', pro: 'Conta de teste: Pro' },
      notNow: 'Agora não',
      errors: {
        connection: 'Você está sem internet. Conecte-se e tente de novo.',
        server: 'Nosso servidor está com problema. Não é a sua internet. Tente de novo em alguns minutos.',
        unconfirmed: 'Não conseguimos falar com o servidor. Pode ser a sua conexão ou um problema nosso.',
        slow_network: 'Sua internet está lenta. Se puder, use outra rede e tente de novo.',
        email_required: 'Você precisa compartilhar seu e-mail para entrar. Tente novamente e escolha compartilhá-lo.',
        generic: 'Algo deu errado. Por favor, tente novamente mais tarde.',
      },
      termsBefore: 'Ao continuar, você concorda com nossos ',
      termsOfService: 'Termos de Serviço',
      termsBetween: ' e ',
      privacyPolicy: 'Política de Privacidade',
      termsAfter: '.',
    },
    loginWarning: {
      title: 'Login necessário',
      messages: {
        purchase:
          'Faça login primeiro para que sua assinatura Pro fique vinculada à sua conta em todos os seus dispositivos.',
        day_study:
          'Faça login primeiro para que suas análises grátis de IA fiquem vinculadas à sua conta em todos os seus dispositivos.',
        chapter_study:
          'Faça login primeiro para que suas análises grátis de IA fiquem vinculadas à sua conta em todos os seus dispositivos.',
        ai_chat:
          'Faça login primeiro para que suas conversas com a IA fiquem salvas na sua conta em todos os seus dispositivos.',
        chapter_listening: 'Faça login para ouvir os capítulos narrados com vozes naturais.',
        preferences_theme: 'Faça login primeiro para manter seu tema sincronizado em todos os seus dispositivos.',
        preferences_language: 'Faça login primeiro para manter seu idioma sincronizado em todos os seus dispositivos.',
        preferences_study_suggestion:
          'Faça login primeiro para manter sua sugestão de estudo sincronizada em todos os seus dispositivos.',
        preferences_bible_version: 'Faça login primeiro para manter sua versão da Bíblia sincronizada em todos os seus dispositivos.',
      },
      login: 'Fazer login',
      dismiss: 'Agora não',
    },
    connection: {
      causes: {
        server: {
          title: 'Nosso servidor está com problema',
          message: 'Não é a sua internet. Tente de novo em alguns minutos. Você pode continuar lendo.',
        },
        offline: {
          title: 'Você está sem internet',
          message: 'Conecte-se para continuar.',
        },
        unconfirmed: {
          title: 'Não conseguimos falar com o servidor',
          message: 'Pode ser a sua conexão ou um problema nosso.',
        },
        slow_network: {
          title: 'Sua internet está lenta',
          message: 'Aproxime-se do Wi-Fi ou use outra rede e tente de novo.',
        },
      },
      retry: 'Tentar novamente',
      retrying: 'Tentando…',
      autoRetry: 'O app tenta de novo quando a internet voltar.',
      autoRetryAlone: 'O app tenta de novo sozinho.',
      understand: 'Entenda o que está acontecendo',
      worksTitle: 'Continua funcionando',
      works: 'Ler as versões baixadas, marcar leituras e escrever notas.',
      savedTitle: 'Salvo neste navegador',
      saved: 'O que você marca e escreve vai para a sua conta quando a conexão voltar.',
      savedSignedOut: 'O que você marca e escreve fica aqui. Quando você entrar na conta, vai para ela.',
      waitsTitle: 'Precisa da conexão',
      waits: 'Entrar na conta, baixar versões, estudos, chat e áudio.',
      tipsTitle: 'Você pode tentar',
      tips: 'Trocar entre Wi-Fi e dados móveis, pausar a VPN ou o bloqueador de anúncios e recarregar a página.',
      resolvedTitle: 'A conexão voltou a funcionar',
      close: 'Fechar',
      noticeUnderstand: 'Entenda',
      lastAttempt: (time) => `Última tentativa: ${time}`,
      noticeSaved: 'O que você marcou está salvo neste navegador.',
      noticeSlow: 'Algumas telas podem demorar.',
      serverChapterMessage: 'Não é a sua internet. Quando o servidor voltar, você consegue baixar e ler.',
      readDownloaded: 'Ler em uma versão baixada',
      storageTitle: 'Falta espaço neste navegador',
      storageMessage: 'Este capítulo não coube. Libere espaço e tente de novo.',
      manageVersions: 'Gerenciar versões baixadas',
      sessionLost: 'Sua sessão terminou. O que você marcou está salvo neste navegador.',
      sessionLostLogin: 'Entrar',
      subjects: {
        chapter: 'Este capítulo ainda não foi baixado.',
        study: 'O estudo não abriu.',
        episodes: 'Os episódios não carregaram.',
        versions: 'As versões da Bíblia não carregaram.',
      },
    },
    loginSyncNudge: {
      title: 'Salve seu progresso',
      message:
        'Você não está conectado, então esta alteração fica salva apenas neste dispositivo. Faça login para fazer backup e mantê-la sincronizada em todos os seus dispositivos.',
      login: 'Fazer login',
      notNow: 'Agora não',
      dontShowAgain: 'Não mostrar novamente',
    },
    paymentFailed: {
      title: 'Seu pagamento não foi aprovado',
      until: (a: string) => `Não foi possível cobrar a renovação da sua assinatura Pro. Atualize o pagamento até ${a} para continuar Pro.`,
      keep: 'Não foi possível cobrar a renovação da sua assinatura Pro. Atualize o pagamento para continuar Pro.',
      ended: 'O Pro acabou porque não foi possível cobrar a renovação. Atualize o pagamento para ter o Pro de volta.',
      updatePayment: 'Atualizar pagamento',
      seeSubscription: 'Ver assinatura',
      notNow: 'Agora não',
    },
    paywall: {
      titleBecome: 'Seja',
      titlePro: 'Pro',
      subtitle: 'Aprofunde seu estudo sem limites.',
      choosePlan: 'Escolha seu plano',
      whatYouUnlock: 'O QUE VOCÊ DESBLOQUEIA',
      features: {
        ai_day_study: {
          title: 'Estudo do dia ilimitado',
          description: 'Visão geral, contexto histórico e perguntas guiadas para cada leitura.',
        },
        ai_chapter_study: {
          title: 'Estudo de capítulo ilimitado',
          description: 'Estude qualquer capítulo da Bíblia, quantas vezes quiser.',
        },
        ai_chat: { title: 'Chat com IA ilimitado', description: 'Pergunte o que quiser sobre a Bíblia e siga a conversa.' },
        chapter_listening: {
          title: 'Ouvir capítulos ilimitado',
          description: 'Ouça os capítulos narrados por vozes naturais, sem limite diário.',
        },
        episodes: { title: 'Todos os episódios', description: 'Ouça a série completa de cada livro da Bíblia.' },
        ad_free: { title: 'Sem anúncios', description: 'Leia e estude sem interrupções.' },
        highlight_colors: {
          title: 'Paleta de destaques completa',
          description: 'Libere todas as cores prontas e crie as suas próprias.',
        },
        share_image_style: {
          title: 'Cards de versículo do seu jeito',
          description: 'Escolha qualquer cor, use suas próprias fotos e compartilhe sem a marca do Bible Planner.',
        },
      },
      unlimitedNotes: {
        title: 'Criar anotações ilimitadas',
        description: (maxFreeNotes) => `Plano gratuito limitado a ${String(maxFreeNotes)} anotações.`,
      },
      plans: {
        monthly: { title: 'Mensal', description: 'Flexível, cancele quando quiser', perPeriod: 'por mês', unit: 'mês' },
        annual: { title: 'Anual', description: 'Cobrado anualmente', perPeriod: 'por ano', unit: 'ano' },
      },
      savePercent: (percent) => `ECONOMIZE ${String(percent)}%`,
      subscribe: 'Assinar',
      alreadySubscribed: 'Já é assinante?',
      restorePurchase: 'Restaure sua compra.',
      autoRenewal: (price, perPeriod) => `Renova automaticamente por ${price} ${perPeriod} até você cancelar.`,
      paymentInfo: (storeName) => `Pagamento seguro via ${storeName}. Cancele a qualquer momento.`,
      termsOfService: 'Termos de Serviço',
      privacyPolicy: 'Política de Privacidade',
      finishInBrowser: 'Conclua o pagamento na aba que abriu no navegador. O Pro é liberado aqui sozinho.',
      openAgain: 'Abrir de novo',
      loadError: 'Não foi possível carregar as opções de assinatura.',
      errors: {
        purchase_cancelled: () => 'A compra foi cancelada.',
        network: () => 'Erro de rede. Por favor, tente novamente.',
        payment_pending: () => 'O pagamento está pendente de aprovação.',
        restore_purchase_failed: (storeName) => `Nenhuma assinatura ativa encontrada na ${storeName}.`,
        browser_checkout_not_confirmed: () =>
          'Compra ainda não confirmada. Conclua o pagamento no navegador — o Pro é liberado automaticamente.',
        unknown: () => 'Algo deu errado. Por favor, tente novamente.',
      },
      ok: 'OK',
    },
    paywallTeaser: {
      subscribe: 'Assinar o Pro',
      reasons: {
        highlight_custom_color: {
          title: 'Mais cores com o Pro',
          body: 'As primeiras cores continuam grátis. Com o Pro você usa a paleta inteira e cria cores próprias para separar temas, promessas e orações.',
          dismiss: 'Usar as cores grátis',
        },
        chapter_study_limit: {
          title: 'Seus estudos grátis acabaram',
          body: 'Você já usou seus estudos de capítulo grátis. Com o Pro você estuda qualquer capítulo, quantas vezes quiser — além do estudo do dia e do chat sem limites.',
          dismiss: 'Agora não',
        },
        chapter_listening_limit: {
          title: 'Você já usou a escuta grátis de hoje',
          body: 'A cada dia você libera capítulos para ouvir assistindo a um vídeo curto. Com o Pro você ouve qualquer capítulo, quantos quiser — e segue para o próximo sozinho.',
          dismiss: 'Agora não',
        },
        chapter_listening_free_limit: {
          title: 'Você já usou a escuta grátis de hoje',
          body: 'A escuta grátis volta amanhã. Com o Pro você ouve qualquer capítulo, quantos quiser — e segue para o próximo sozinho.',
          dismiss: 'Agora não',
        },
        chapter_listening_pro_only: {
          title: 'Ouça com o Pro',
          body: 'Com o Pro você ouve qualquer capítulo narrado por vozes naturais, quantos quiser — e segue para o próximo sozinho.',
          dismiss: 'Agora não',
        },
        share_image_style: {
          title: 'Deixe o card com a sua cara no Pro',
          body: 'As fontes e os fundos prontos continuam grátis. Com o Pro você escolhe qualquer cor, usa suas próprias fotos e compartilha sem a marca do Bible Planner.',
          dismiss: 'Usar os estilos grátis',
        },
      },
    },
    congrats: {
      title: 'Pro desbloqueado',
      message: 'Aproveite o acesso total a todos os recursos e conteúdos exclusivos. Obrigado por assinar!',
      button: 'Começar a explorar',
    },
    subscriptionDetails: {
      paymentFailed: 'Pagamento recusado',
      active: 'Ativo',
      plans: { monthly: 'Pro / Plano mensal', annual: 'Pro / Plano anual', unknown: 'Plano Pro' },
      purchaseDate: 'Data da compra',
      renews: 'Renova em',
      origin: 'Origem',
      stores: { play_store: 'Google Play', app_store: 'App Store', web: 'Site' },
      title: 'Assinatura',
      canceled: 'Cancelada',
      pricePerMonth: (a: string) => `${a} por mês`,
      pricePerYear: (a: string) => `${a} por ano`,
      proUntil: 'Pro até',
      pendingRowLabel: (a: string) => `A partir de ${a}`,
      pendingBannerAnnual: (a: string) => `Troca agendada: em ${a} você passa para o plano anual. Até lá, nada muda.`,
      pendingBannerMonthly: (a: string) => `Troca agendada: em ${a} você passa para o plano mensal. Até lá, nada muda.`,
      undoChange: 'Desfazer troca',
      canceledBanner: (a: string) => `Sua assinatura não vai renovar. Você continua Pro até ${a}.`,
      reactivate: 'Reativar assinatura',
      grantedTitle: 'Pro · Acesso concedido',
      grantedPrice: 'Sem cobrança',
      grantedBanner: 'Este acesso Pro foi liberado pela equipe do Bible Planner. Como não há cobrança, não há plano para trocar nem assinatura para cancelar.',
      since: 'Desde',
      validUntil: 'Válido até',
      validity: 'Validade',
      noEndDate: 'Sem data para acabar',
      websiteBanner: 'Você assinou pelo site. Trocar de plano e cancelar são feitos no portal do assinante.',
      manageOnWebsite: 'Gerenciar no site',
      googlePlayBanner: 'Você assinou pela Google Play. Para trocar de plano ou cancelar, use a Google Play, que também abre na web.',
      openGooglePlay: 'Abrir Google Play',
      appStoreOtherAppBanner: 'Você assinou pela App Store no outro app do Bible Planner. Ela aparece nas suas assinaturas da Apple.',
      appStoreElsewhereBanner: 'Você assinou pela App Store. Para trocar de plano ou cancelar, use um aparelho Apple com a mesma conta.',
      appleSubscriptions: 'Abrir assinaturas da Apple',
      offlineBanner: 'Sem conexão. Trocar de plano e cancelar precisam de internet.',
      changePlan: 'Trocar de plano',
      annualPlan: 'Plano anual',
      monthlyPlan: 'Plano mensal',
      savePercent: (a: number) => `ECONOMIZE ${String(a)}%`,
      switchToAnnual: 'Mudar para o anual',
      switchToMonthly: 'Mudar para o mensal',
      noteChargedTodayDaysAdded: 'Vale na hora. A Google Play cobra o plano anual hoje e soma ao seu ano os dias que faltam do plano mensal.',
      noteChargedTodayRestRefunded: 'Vale na hora. A App Store cobra o plano anual hoje e devolve a parte do mês que você não usou.',
      noteAtNextRenewal: (a: string) => `Começa na próxima renovação, em ${a}. Nada é cobrado hoje.`,
      noteSwitchedNowBilledAtRenewal: (a: string) => `Vale na hora. Nada é cobrado hoje: o valor mensal é cobrado a partir da próxima renovação, em ${a}.`,
      notePortal: 'Abre o portal do assinante, onde a troca é feita.',
      manageSection: 'Gerenciar',
      cancelSubscription: 'Cancelar assinatura',
      billedByGooglePlay: 'Cobrança feita pela Google Play.',
      billedByAppStore: 'Cobrança feita pela App Store.',
      billedByWebsite: 'Cobrança feita pelo site.',
      freeKicker: 'PLANO GRÁTIS',
      freeTitle: 'Seja Pro',
      freeSubtitle: 'Aprofunde seu estudo sem limites.',
      perkDayStudy: 'Estudo do dia ilimitado',
      perkChat: 'Chat com IA ilimitado',
      perkListening: 'Ouvir capítulos ilimitado',
      perkAdFree: 'Sem anúncios',
      seePro: 'Conhecer o Pro',
      confirmSwitchAnnualTitle: 'Mudar para o plano anual?',
      confirmSwitchMonthlyTitle: 'Mudar para o plano mensal?',
      now: 'Agora',
      newPlan: 'Novo plano',
      confirmBodyChargedTodayDaysAdded: 'O plano anual começa agora. A Google Play cobra o valor cheio hoje, e os dias que faltam do plano mensal são somados ao seu ano, para você não pagar por eles duas vezes.',
      confirmBodyChargedTodayRestRefunded: 'O plano anual começa agora. A App Store cobra o valor hoje e devolve a parte deste mês que você não usou.',
      confirmBodyAtNextRenewal: (a: string) => `O plano mensal começa na próxima renovação, em ${a}. Nada é cobrado hoje, e você mantém tudo até lá.`,
      confirmBodySwitchedNowBilledAtRenewal: (a: string) => `Você passa para o plano mensal agora e segue Pro sem interrupção. Nada é cobrado hoje: a Google Play cobra o valor mensal a partir da próxima renovação, em ${a}.`,
      confirmBodyPortal: 'A troca é feita no portal do assinante, em uma nova aba.',
      confirmChange: 'Confirmar troca',
      openPortal: 'Abrir portal',
      notNow: 'Agora não',
      cancelTitle: 'Cancelar a assinatura?',
      cancelBody: (a: string) => `Você continua Pro até ${a}. Depois disso, deixa de ter:`,
      cancelKept: 'Suas anotações, destaques e progresso continuam salvos.',
      keepPro: 'Manter o Pro',
      cancelOnGooglePlay: 'Cancelar na Google Play',
      cancelOnAppStore: 'Cancelar na App Store',
      cancelInPortal: 'Cancelar no portal',
      cancelNoteGooglePlay: 'A Google Play abre na página da sua assinatura para você concluir.',
      cancelNoteAppStore: 'A App Store abre aqui mesmo para você concluir.',
      cancelNotePortal: 'O portal do assinante abre em uma nova aba.',
      messageChargedToday: 'Pronto! Agora você está no plano anual. A cobrança foi feita hoje.',
      messageBilledFromRenewal: (a: string) => `Pronto! Agora você está no plano mensal, com a primeira cobrança em ${a}.`,
      messageStartsAtRenewal: (a: string) => `Pronto! O plano mensal começa na próxima renovação, em ${a}.`,
      messageSwitchedMonthly: 'Pronto! Agora você está no plano mensal.',
      messageUndoneAnnual: 'Troca desfeita. Você segue no plano anual.',
      messageUndoneMonthly: 'Troca desfeita. Você segue no plano mensal.',
      messageFailed: 'Não foi possível trocar o plano. Tente novamente.',
    },
    annotations: {
      title: 'Marcações',
      search: 'Buscar',
      searchPlaceholder: 'Buscar versículo, livro ou anotação',
      clearSearch: 'Limpar busca',
      itemCount: plural('pt-BR', (n) => `${String(n)} item`, (n) => `${String(n)} itens`),
      types: { all: 'Todos', highlights: 'Destaques', saved: 'Salvos', notes: 'Anotações' },
      filterBook: 'Livro',
      allBooks: 'Todos os livros',
      filterDate: 'Data',
      periods: {
        any: 'Qualquer data',
        today: 'Hoje',
        last_7_days: 'Últimos 7 dias',
        last_30_days: 'Últimos 30 dias',
        custom: 'Personalizado',
      },
      highlightColorSection: 'Cor do destaque',
      colorFilter: (color) => `Filtrar por ${color}`,
      colors: {
        teal: 'turquesa',
        green: 'verde',
        yellow: 'amarelo',
        pink: 'rosa',
        orange: 'laranja',
        purple: 'roxo',
        custom: 'cor personalizada',
      },
      clearFilters: 'Limpar',
      rangeStart: 'Data de início',
      rangeEnd: 'Data de término',
      apply: 'Aplicar',
      cancel: 'Cancelar',
      today: 'Hoje',
      yesterday: 'Ontem',
      openInChapter: 'Abrir no capítulo',
      addNote: 'Adicionar anotação',
      editNote: 'Editar anotação',
      share: 'Compartilhar',
      remove: 'Remover',
      moreOptions: 'Mais opções',
      emptyTitle: 'Nada marcado ainda',
      emptyBody: 'Durante a leitura, toque em um versículo para destacar, salvar ou anotar. Tudo aparece aqui.',
      noResultsTitle: 'Nenhum item com esses filtros',
      noResultsQuery: (query) => `Nenhum resultado para “${query}”`,
      noResultsQueryHint: 'Buscamos na referência, no texto do versículo e nas anotações.',
      noResultsFiltersHint: 'Tente ampliar o período ou trocar o tipo.',
      noResultsClear: 'Limpar filtros',
      removeTitle: (passage) => `Remover ${passage}?`,
      removeBody: 'Tudo o que você marcou nesta passagem será removido. O texto continua disponível na leitura.',
      removed: 'Removido das suas marcações',
      ok: 'OK',
      otherVersionsEmptyTitle: 'Nada marcado nesta versão',
      otherVersionsEmptyBody: 'Suas marcações ficam na versão da Bíblia em que foram feitas.',
      useVersion: (version) => `Usar ${version}`,
      otherVersionCount: (count, version) =>
        plural('pt-BR', (n) => `${String(n)} marcação em ${version}`, (n) => `${String(n)} marcações em ${version}`)(
          count,
        ),
    },
    verseSelection: {
      reference: (book, chapter, verses) => `${book} ${String(chapter)}:${verses}`,
      close: 'Fechar',
      phraseSelected: 'Trecho selecionado',
      wholeVerse: 'Versículo inteiro',
      palette: 'Cor do destaque',
      saveVerses: 'Salvar',
      savedVerses: 'Salvo',
      addNote: 'Anotação',
      viewNote: 'Ver anotação',
      share: 'Compartilhar',
      copy: 'Copiar',
      copied: 'Copiado para a área de transferência',
      proOnly: 'Só no Pro',
      colors: {
        teal: 'Azul-petróleo',
        green: 'Verde',
        yellow: 'Amarelo',
        pink: 'Rosa',
        orange: 'Laranja',
        purple: 'Roxo',
      },
      customColorNumber: (number) => `Cor personalizada ${String(number)}`,
      addCustomColor: 'Adicionar cor personalizada',
      customColorHint: 'Clique com o botão direito ou segure uma cor personalizada para removê-la da paleta',
      removeCustomColor: 'Remover da paleta',
      hue: 'Matiz',
      saturationBrightness: 'Saturação e brilho',
      saturation: 'Saturação',
      brightness: 'Brilho',
      colorCode: 'Código da cor (hex ou RGB)',
      colorCodeErrors: { not_a_code: 'Digite um código como #3A7BD5', rgb_out_of_range: 'Cada valor vai de 0 a 255' },
      cancel: 'Cancelar',
      applyColor: 'Aplicar cor',
    },
    deleteHighlightColor: {
      title: 'Excluir esta cor?',
      message: 'Você pode tirar a cor da paleta mantendo os destaques já feitos com ela, ou excluir tudo.',
      keepHighlights: 'Excluir cor e manter destaques',
      deleteAll: 'Excluir cor e destaques',
      cancel: 'Cancelar',
      removedKept: 'Cor removida da paleta. Destaques mantidos',
      removed: 'Cor personalizada removida',
    },
    verseNote: {
      title: 'Anotação',
      editTitle: 'Editar anotação',
      phraseReference: (passage) => `${passage} · trecho`,
      delete: 'Excluir anotação',
      deleteTitle: (passage) => `Excluir a anotação de ${passage}?`,
      deleteBody: 'O texto desta anotação será excluído. Os versículos continuam disponíveis na leitura.',
      deleteBodyWithHandwriting:
        'O texto e o que foi escrito à mão nesta anotação serão excluídos. Os versículos continuam disponíveis na leitura.',
      deleteConfirm: 'Excluir',
      cancel: 'Cancelar',
      save: 'Salvar',
      placeholder: 'Escreva sua reflexão, oração ou observação sobre este trecho…',
      text: 'Texto',
    },
    noteDrawing: {
      handwritten: 'Escrito à mão',
      readOnlyHint:
        'Escrito à mão em outro aparelho. Neste navegador dá para ver e apagar; para escrever, use o teclado.',
      notDownloaded:
        'Escrito à mão em outro aparelho, mas ainda não chegou a este navegador. Aparece aqui quando houver internet e a sua conta estiver conectada.',
      unsupported: 'Escrito à mão em uma versão mais nova do Bible Planner. Recarregue a página para ver.',
      clear: 'Limpar escrita',
      clearTitle: 'Limpar o que foi escrito?',
      clearBody: 'Os traços desta anotação são apagados. O texto digitado continua.',
      clearConfirm: 'Limpar',
      cancel: 'Cancelar',
      margin: 'Margem · só leitura',
      marginVerses: (verses) => `v. ${verses}`,
    },
    addNotesFreeWarning: {
      title: 'Assine o Pro',
      dayMessage: (limit) =>
        `Usuários gratuitos podem adicionar anotações em até ${String(limit)} dias. Assine o Pro para adicionar anotações ilimitadas.`,
      verseMessage: (limit) =>
        `Usuários gratuitos podem adicionar até ${String(limit)} anotações em versículos. Assine o Pro para adicionar anotações ilimitadas.`,
      seePlans: 'Ver planos',
      cancel: 'Cancelar',
    },
    listOptions: {
      sort: 'Ordenar',
      sortBy: 'Ordenar por',
      sortOptions: {
        alphabetical_ascending: 'Alfabética (A-Z)',
        alphabetical_descending: 'Alfabética (Z-A)',
      },
      filter: 'Filtrar',
      searchShowingBefore: 'Mostrando ',
      searchShowingAfter: (typed) => ` · você digitou “${typed}”`,
      searchDidYouMean: 'Você quis dizer:',
    },
    episodes: {
      filterOptions: {
        old_testament: 'Antigo Testamento',
        new_testament: 'Novo Testamento',
        not_started: 'Não iniciadas',
        in_progress: 'Em andamento',
        completed: 'Concluídas',
        downloaded: 'Baixadas',
      },
      filterTestament: 'Testamento',
      filterProgress: 'Progresso',
      filterDownloads: 'Downloads',
      search: 'Buscar série…',
      clearSearch: 'Limpar busca',
      continueListening: 'Continue ouvindo',
      startHere: 'Comece por aqui',
      forYourReading: (book) => `Para a sua leitura de ${book}`,
      upNext: 'Ouça a seguir',
      listenAgainTitle: 'Ouça de novo',
      about: 'Cada livro da Bíblia em uma série de episódios, com a história e o contexto.',
      aboutFree: 'As introduções são grátis.',
      startFree: (minutes) => `Começar · Grátis · ${String(minutes)} min`,
      continueBook: (book) => `Continue ${book}`,
      freeIntroduction: 'Introdução grátis',
      pro: 'Pro',
      partIntroduction: 'Introdução',
      partRange: (first, last) => `Episódios ${String(first)}–${String(last)}`,
      durationMinutes: (minutes) => `${String(minutes)} min`,
      chaptersRange: (first, last) => `Capítulos ${String(first)}–${String(last)}`,
      chapter: (chapter) => `Capítulo ${String(chapter)}`,
      episodeNumber: introducedBy('Introdução', (episode) => `Ep. ${String(episode)}`),
      statePro: 'Episódio Pro',
      stateListened: 'Concluído',
      statePlaying: 'Tocando',
      statePaused: 'Pausado',
      emptySearch: 'Nenhuma série encontrada',
      searchEpisodes: 'Episódios',
      voiceHint: 'Diga um livro ou um capítulo, como “Gênesis 3”.',
      failed: 'Não foi possível carregar os episódios. Tente novamente.',
      appCheckFailed:
        'Não foi possível verificar esta cópia do app, então os episódios não podem carregar. Atualize o app e tente novamente.',
      partialFailed: 'Algumas séries não puderam ser carregadas.',
      retry: 'Tentar novamente',
      back: 'Voltar',
      close: 'Fechar',
      notPublished: 'Esta série ainda não está disponível.',
      episodesCount: plural(
        'pt-BR',
        (n) => `${String(n)} episódio`,
        (n) => `${String(n)} episódios`,
      ),
      continueEpisode: introducedBy('Continuar · Introdução', (episode) => `Continuar · Ep. ${String(episode)}`),
      startEpisode: introducedBy('Começar · Introdução', (episode) => `Começar · Ep. ${String(episode)}`),
      listenAgain: 'Ouvir de novo',
      progress: (listened, total, percent) =>
        `${String(listened)} / ${String(total)} concluídos · ${String(percent)}%`,
      playbackFailed: 'Não foi possível tocar este episódio.',
      moreOptions: 'Mais opções',
      markListened: 'Marcar como concluído',
      markNotListened: 'Marcar como não concluído',
      comingSoon: 'Em breve',
      comingSoonBody: 'Os episódios deste livro estão a caminho.',
      seriesCompleted: 'Série concluída',
      seriesCompletedTitle: (book) => `Você concluiu ${book}!`,
      seriesCompletedMessage: plural(
        'pt-BR',
        () => 'Você ouviu o episódio da série até o fim.',
        (n) => `Você ouviu os ${String(n)} episódios da série até o fim.`,
      ),
      seriesCompletedOk: 'Amém',
    },
    episodeLink: {
      continueInApp: 'Continue no app',
      open: 'Abrir',
      proEpisode: (episode) => `Episódio ${String(episode)} · Pro`,
      learnPro: 'Conhecer o Pro',
      listenIntro: 'Ouvir a introdução',
      unavailableTitle: 'Este episódio não está disponível',
      unavailableMessage: 'O link pode estar incompleto, ou o episódio ainda não foi publicado.',
      seeEpisodes: 'Ver episódios',
    },
    episodeMiniPlayer: {
      nowPlaying: 'Episódio tocando',
      position: 'Posição',
      openPlayer: 'Abrir o player do episódio',
      play: 'Reproduzir',
      pause: 'Pausar',
      retry: 'Tentar novamente',
      listenAgain: 'Ouvir de novo',
      stop: 'Parar episódio',
      show: 'Mostrar o mini player',
    },
    episodePlayer: {
      title: introducedInBookBy('Introdução', (episode) => `Episódio ${String(episode)}`),
      episode: introducedBy('Introdução', (episode) => `Episódio ${String(episode)}`),
      episodeOf: (episode, count) =>
        introducedBy('Introdução', (number) => `Episódio ${String(number)} de ${String(count)}`)(episode),
      chapter: (book, chapter) => `${book} ${String(chapter)}`,
      chapters: (book, first, last) => `${book} ${String(first)}–${String(last)}`,
      position: 'Posição',
      positionValue: (elapsed, remaining) => `${elapsed}, faltam ${remaining}`,
      play: 'Tocar',
      pause: 'Pausar',
      skipBackward: 'Voltar 10 segundos',
      skipForward: 'Avançar 10 segundos',
      speed: 'Velocidade',
      speedValue: (speed) => `${speed}×`,
      speedSlower: 'Mais devagar',
      speedFaster: 'Mais rápido',
      speedNormal: 'Normal',
      speedNormalValue: (speed) => `${speed}×, normal`,
      subtitles: 'Legenda',
      showSubtitles: 'Mostrar legenda',
      showSpeaker: 'Mostrar quem está falando',
      showSpeakerDescription: 'Põe o nome de quem fala antes de cada legenda.',
      audioLanguage: 'Idioma do áudio',
      audioLanguageDescription: 'Ao trocar, o episódio continua na mesma fala.',
      sleepTimer: 'Timer para dormir',
      sleepTimerOptions: {
        off: 'Desligado',
        fifteen_minutes: '15 minutos',
        thirty_minutes: '30 minutos',
        end_of_chapter: 'Fim do episódio',
      },
      sleepTimerRemaining: (time) => `Faltam ${time}`,
      speaking: (name) => `${name} falando`,
      subtitleSpeaker: (name) => `${name}:`,
      quote: (text) => `“${text}”`,
      openReference: (reference) => `Abrir ${reference} no leitor`,
      loading: 'Carregando episódio…',
      offlineTitle: 'Sem conexão',
      offlineBody: 'Conecte-se à internet para ouvir este episódio.',
      failedTitle: 'Não foi possível carregar o episódio',
      failedBody: 'Tente novamente daqui a pouco.',
      stopped: 'Este episódio não está tocando agora.',
      retry: 'Tentar novamente',
      finished: 'Episódio concluído',
      nextCountdown: (episode, seconds) => `Episódio ${String(episode)} · começa em ${String(seconds)} s`,
      nextPro: (episode) => `Episódio ${String(episode)} · Pro`,
      nextTitle: (title) => `Próximo: ${title}`,
      listenNow: 'Ouvir agora',
      listenAgain: 'Ouvir de novo',
      cancel: 'Cancelar',
      seePro: 'Conhecer o Pro',
      transcript: 'Transcrição',
      like: 'Gostei',
      dislike: 'Não gostei',
      transcriptHint: 'Selecione uma frase para ir até ela',
      fullScreen: 'Tela cheia',
      exitFullScreen: 'Sair da tela cheia',
      theaterMode: 'Modo teatro',
      exitTheaterMode: 'Visualização padrão',
      mute: 'Desativar som',
      unmute: 'Ativar som',
      volume: 'Volume',
      backToSettings: 'Voltar às configurações',
      minimize: 'Minimizar player',
      settings: 'Ajustes do player',
      subtitlesOn: 'Legenda: ligada',
      subtitlesOff: 'Legenda: desligada',
      hideSubtitles: 'Ocultar legenda',
      audioOnly: 'Só áudio',
      autoplay: 'Reprodução automática',
      autoplayOn: 'Reprodução automática ativada',
      autoplayOff: 'Reprodução automática desativada',
      previousEpisode: 'Episódio anterior',
      nextEpisode: 'Próximo episódio',
      episodes: 'Episódios',
      episodesOf: (book) => `Episódios de ${book}`,
      finishedCount: (finished, total) => `${String(finished)} / ${String(total)} concluídos`,
      openTranscript: 'Abrir transcrição',
      closeTranscript: 'Fechar transcrição',
      parts: 'Neste episódio',
      partCurrent: 'Tocando agora',
      shortcuts: 'Atalhos de teclado',
      shortcutsHint: 'Escolha uma tecla para trocá-la.',
      shortcutEdit: {
        change: (shortcut, key) => `Trocar ${shortcut}: ${key}`,
        pressKey: 'Aperte uma tecla',
        noKey: 'Sem tecla',
        unsupported: 'Use uma tecla só, sozinha ou com Shift.',
        reserved: (key) => `A tecla ${key} não pode ser usada em outra ação.`,
        conflict: (key, shortcut) => `A tecla ${key} já é usada em “${shortcut}”.`,
        replace: 'Substituir',
        restore: 'Restaurar teclas padrão',
      },
      shortcutsVolumeNote: '↑ e ↓ mudam o volume depois de um clique no vídeo. Fora dele, rolam a página.',
      shortcutGroups: {
        playback: 'Reprodução',
        picture_and_sound: 'Imagem e som',
      },
      shortcutNames: {
        play_pause: 'Reproduzir ou pausar',
        skip_backward_short: 'Voltar 5 segundos',
        skip_forward_short: 'Avançar 5 segundos',
        skip_backward: 'Voltar 10 segundos',
        skip_forward: 'Avançar 10 segundos',
        seek_to_start: 'Ir para o início',
        seek_to_end: 'Ir para o fim',
        seek_to_percent: 'Ir para um ponto do episódio (0–90%)',
        slower: 'Mais devagar',
        faster: 'Mais rápido',
        previous_episode: 'Episódio anterior',
        next_episode: 'Próximo episódio',
        full_screen: 'Tela cheia',
        theater_mode: 'Modo teatro',
        minimize: 'Minimizar player',
        subtitles: 'Legendas',
        transcript: 'Transcrição',
        mute: 'Silenciar',
        volume_up: 'Aumentar o volume',
        volume_down: 'Diminuir o volume',
        shortcuts_list: 'Atalhos de teclado',
      },
      keyOr: 'ou',
      keyNames: {
        space: 'Espaço',
        left: 'Seta para a esquerda',
        right: 'Seta para a direita',
        up: 'Seta para cima',
        down: 'Seta para baixo',
        digits: '0 a 9',
      },
      controlsShortcuts: 'Player',
      episodeActions: 'Episódio',
      linkActions: 'Link',
      share: 'Compartilhar',
      shareEpisode: 'Compartilhar episódio',
      episodeLink: 'Link do episódio',
      copy: 'Copiar',
      copied: 'Copiado',
      shareVia: 'Compartilhar por…',
      startAt: (time) => `Começar em ${time}`,
      copyLink: 'Copiar link do episódio',
      copyLinkAt: (time) => `Copiar link neste momento (${time})`,
      linkCopied: 'Link copiado',
      linkCopyFailed: 'Não foi possível copiar o link',
    },
    bookDetails: {
      back: 'Voltar',
      close: 'Fechar',
      favorite: 'Favorito',
      readingProgress: 'Progresso de leitura',
      readCount: (read, total) => `${String(read)} / ${String(total)} lidos`,
      coverReadCount: (read, total) =>
        plural(
          'pt-BR',
          (n) => `${String(n)} de ${String(total)} lido`,
          (n) => `${String(n)} de ${String(total)} lidos`,
        )(read),
      synopsis: 'Sinopse',
      showMore: 'Ver mais',
      showLess: 'Ver menos',
      chapters: 'Capítulos',
      markAllAsRead: 'Marcar todos como lidos',
      markAllAsUnread: 'Marcar todos como não lidos',
      unmarkAllTitle: 'Marcar todos como não lidos?',
      unmarkAllMessage: (chapters, book) =>
        plural(
          'pt-BR',
          () => `O capítulo de ${book} volta a ficar como não lido.`,
          (n) => `Os ${String(n)} capítulos de ${book} voltam a ficar como não lidos.`,
        )(chapters),
      unmarkAllCancel: 'Cancelar',
      unmarkAllConfirm: 'Desmarcar',
      chapterRead: 'Lido',
      chapterUnread: 'Não lido',
      episodesSeries: plural(
        'pt-BR',
        (n) => `Série · ${String(n)} episódio`,
        (n) => `Série · ${String(n)} episódios`,
      ),
    },
    cover: {
      passages: (first, second, third) => {
        if (second === undefined) return `Inspirada em ${first}`
        if (third === undefined) return `Inspirada em ${first} e ${second}`
        return `Inspirada em ${first}, ${second} e ${third}`
      },
      replayFinale: 'Ver o final da capa de novo',
    },
    bookFinale: {
      title: (book) => `Você terminou ${book}`,
      continue: 'Continuar',
    },
    dayReadingComplete: {
      ok: 'OK',
      kickerToday: 'LEITURA DE HOJE CONCLUÍDA',
      kickerOtherDay: (day) => `LEITURA DE ${day} CONCLUÍDA`,
      titleOnTime: (reading) => `Você terminou ${reading}`,
      titleOverdue: (day) => `Você colocou ${day} em dia`,
      titleEarly: (day) => `Você se adiantou até ${day}`,
      bodyOnTime: plural(
        'pt-BR',
        () =>
          'Este era o último capítulo programado para hoje. O estudo do dia reúne a passagem em um só lugar — ele é diferente do estudo deste capítulo.',
        (n) =>
          `Este era o último capítulo programado para hoje. O estudo do dia reúne as ${String(n)} passagens em um só lugar — ele é diferente do estudo deste capítulo.`,
      ),
      bodyOverdue: (count, day) =>
        plural(
          'pt-BR',
          () =>
            `Este era o último capítulo programado para ${day}, uma leitura que estava atrasada. O estudo daquele dia reúne a passagem em um só lugar — ele é diferente do estudo deste capítulo.`,
          (n) =>
            `Este era o último capítulo programado para ${day}, uma leitura que estava atrasada. O estudo daquele dia reúne as ${String(n)} passagens em um só lugar — ele é diferente do estudo deste capítulo.`,
        )(count),
      bodyEarly: (count, day) =>
        plural(
          'pt-BR',
          () =>
            `Este era o último capítulo programado para ${day}, uma leitura adiantada. O estudo daquele dia reúne a passagem em um só lugar — ele é diferente do estudo deste capítulo.`,
          (n) =>
            `Este era o último capítulo programado para ${day}, uma leitura adiantada. O estudo daquele dia reúne as ${String(n)} passagens em um só lugar — ele é diferente do estudo deste capítulo.`,
        )(count),
      cardTitleToday: 'Estudo do dia',
      cardTitleOtherDay: (day) => `Estudo de ${day}`,
      cardSubtitle: (reading, count) =>
        plural(
          'pt-BR',
          () => `${reading} · resumo, contexto e reflexão do capítulo`,
          (n) => `${reading} · resumo, contexto e reflexões dos ${String(n)} capítulos`,
        )(count),
      ctaGenerateToday: 'Gerar estudo do dia',
      ctaGenerateOtherDay: 'Gerar estudo desse dia',
      ctaViewToday: 'Ver estudo do dia',
      ctaViewOtherDay: 'Ver estudo desse dia',
      ctaSubscribe: 'Assinar o Pro',
      ctaUnlock: 'Desbloquear',
      quotaHint: (remaining, limit) =>
        plural(
          'pt-BR',
          (n) => `${String(n)} de ${String(limit)} análise grátis restante · gerar usa 1`,
          (n) => `${String(n)} de ${String(limit)} análises grátis restantes · gerar usa 1`,
        )(remaining),
      quotaExhausted: plural(
        'pt-BR',
        (n) => `Sua ${String(n)} análise grátis acabou`,
        (n) => `Suas ${String(n)} análises grátis acabaram`,
      ),
      neverShow: 'Não mostrar novamente',
      messages: {
        offline: 'Você está sem internet no momento, por isso não é possível gerar o estudo.',
        never_show_confirmation: 'Você não verá mais essa sugestão. Pode reativar em Perfil › Preferências.',
      },
    },
    pendingBibleUpdates: {
      updateAvailable: 'Atualização disponível',
      updatesAvailable: 'Atualizações disponíveis',
      description: 'Novas revisões para versões que você baixou. Escolha quais atualizar.',
      update: 'Atualizar',
      updateCount: (count) => `Atualizar (${String(count)})`,
      cancel: 'Cancelar',
    },
    deleteVersion: {
      title: 'Excluir versão da Bíblia',
      message: 'Tem certeza de que deseja excluir esta versão baixada?',
      confirm: 'Excluir',
      cancel: 'Cancelar',
    },
    connectWatch: {
      title: 'Conectar relógio',
      description: 'Digite o código que aparece no relógio.',
      codeLabel: 'Código do relógio',
      connect: 'Conectar',
      connecting: 'Conectando',
      connected: (deviceName) => `${deviceName} conectado à sua conta`,
      problems: {
        invalid_code: 'Código errado ou vencido. Confira o código no relógio.',
        too_many_attempts: 'Muitas tentativas. Espere alguns minutos e tente novamente.',
        account_without_email: 'Sua conta não tem e-mail, então não dá para conectá-la a um relógio.',
        failed: 'Não foi possível conectar o relógio. Tente novamente.',
        offline: 'Sem internet. Conecte-se para continuar.',
      },
    },
    mobileApp: {
      calloutTitle: 'Leve no celular',
      calloutSubtitle: 'Android e iPhone',
      calloutDismiss: 'Dispensar',
      title: 'Baixe o app no celular',
      description: 'Seu plano, suas anotações e seus destaques acompanham você quando você entra na sua conta.',
      qrDescription: 'QR Code para baixar o Planner Bíblico',
      qrInstruction: 'Aponte a câmera do celular para o código e abra a loja.',
      appStore: 'App Store',
      playStore: 'Google Play',
    },
    donation: {
      title: 'Apoie este projeto',
      description:
        'Seu apoio ajuda a manter os servidores funcionando e a palavra se espalhando. Cada contribuição ajuda.',
      sections: {
        bitcoin: { title: 'Bitcoin', description: 'On-chain e Lightning' },
        usdt: { title: 'USDT', description: 'ERC20 / TRC20' },
        pix: { title: 'PIX', description: 'Chave aleatória e QR Code' },
        github: { title: 'GitHub Sponsors', description: 'Mensal ou pagamento único' },
      },
      types: {
        btc_onchain: 'On-chain',
        btc_lightning: 'Lightning Network',
        usdt_erc20: 'ERC20',
        usdt_trc20: 'TRC20',
        pix: 'Chave aleatória',
      },
      addressCopied: 'Endereço copiado',
      copyHint: 'Copia o endereço',
      pixQrCode: 'QR Code',
      pixQrTitle: 'QR Code PIX',
      pixQrDescription: 'QR Code PIX',
      pixQrInstruction: 'Escaneie este QR Code com seu aplicativo bancário',
      share: 'Compartilhar',
    },
    study: {
      chapterTitle: 'Estudo com IA',
      chapterHeroTitle: 'Estudo do capítulo',
      chapterHints: {
        generate: 'Gerar usa 1 análise grátis',
        generate_pro: 'Gere uma visão geral deste capítulo',
        view: 'Gere uma visão geral deste capítulo',
      },
      dayTitle: 'Estudo do dia',
      dayHints: {
        generate: 'Gerar usa 1 análise grátis',
        generate_pro: 'Gere uma visão geral das passagens deste dia',
        view: 'Visão geral das passagens deste dia',
      },
      buttons: { generate: 'Gerar', view: 'Ver', unlock: 'Desbloquear', subscribe: 'Assinar' },
      quotaFree: (count) => `${String(count)} grátis`,
      proBadge: 'PRO',
      generated: 'Gerado',
      exhaustedSubtitle: (count) => `Suas ${String(count)} análises grátis acabaram`,
      generatingTitle: 'Preparando seu estudo',
      chapterGeneratingSubtitle: (chapter) =>
        `A IA está lendo ${chapter}. Isso pode levar até 1 minuto — pode fechar e voltar quando quiser.`,
      chapterPhases: {
        reading: (chapter) => `Lendo ${chapter}`,
        summary: 'Resumindo o capítulo',
        context: 'Levantando contexto e personagens',
        questions: 'Preparando perguntas de reflexão',
      },
      dayGeneratingSubtitle:
        'A IA está lendo as passagens de hoje. Isso pode levar até 1 minuto — pode fechar e voltar quando quiser.',
      dayPhases: [
        'Lendo as passagens de hoje',
        'Resumindo cada capítulo',
        'Reunindo o contexto histórico',
        'Levantando perguntas comuns',
      ],
      errorTitle: 'A geração falhou',
      errorGeneric: 'Não foi possível carregar o estudo. Tente novamente.',
      retry: 'Tentar novamente',
      sections: {
        summary: 'RESUMO',
        context: 'CONTEXTO',
        outline: 'ESTRUTURA',
        peopleAndPlaces: 'PERSONAGENS E LUGARES',
        keyVerse: (reference) => `VERSÍCULO-CHAVE · ${reference}`,
        crossReferences: 'REFERÊNCIAS CRUZADAS',
        reflection: 'PARA REFLETIR',
      },
      keyVerseCaption: (reference, note) => `${reference} · ${note}`,
      share: 'Compartilhar',
      chat: 'Conversar',
      disclaimer: 'Conteúdo gerado por IA para apoiar o entendimento. Não substitui a leitura do texto completo.',
      showMore: 'Ver mais',
      showLess: 'Ver menos',
      tabs: { summary: 'Resumo', context: 'Contexto', questions: 'Perguntas' },
      byChapter: 'POR CAPÍTULO',
      takeaways: 'Em resumo',
      contextTitle: 'Contexto histórico',
      questionsTitle: 'Perguntas comuns',
      chatEntryTitle: 'Pergunte sobre esta leitura',
      chatEntryPlaceholder: (passage) => `Pergunte qualquer coisa sobre ${passage}…`,
      chatEntryHint: 'O chat já conhece o contexto de hoje',
      limitReached: 'Você já usou todas as suas análises grátis.',
      offline: 'Você está sem internet no momento, por isso não é possível gerar o estudo.',
      waitForGenerations: plural(
        'pt-BR',
        () => 'Aguarde a análise em andamento terminar antes de gerar uma nova.',
        (n) => `Aguarde as ${String(n)} análises em andamento terminarem antes de gerar uma nova.`,
      ),
      ok: 'OK',
    },
    chat: {
      title: 'Assistente',
      newShort: 'Nova',
      newConversation: 'Nova conversa',
      conversations: 'Conversas',
      conversationOptions: 'Opções da conversa',
      contextLoaded: (label) => `Conversa com o contexto de ${label} carregado`,
      contextEmpty: 'Pergunte sobre qualquer leitura do seu plano ou sobre a Bíblia',
      contextChip: (label) => `Contexto de ${label}`,
      welcomeWithContext: (label) =>
        `Olá! Posso ajudar você a entender a leitura de hoje (${label}). Pergunte o que quiser ou toque em uma sugestão.`,
      welcomeGeneric:
        'Olá! Sou seu assistente de estudos. Posso ajudar com base no que você já leu no seu plano ou com qualquer outra dúvida sobre a Bíblia. Sobre o que quer conversar?',
      thinking: 'Pensando…',
      suggestionsLabel: 'SUGESTÕES',
      suggestionBar: (count) => (count === 1 ? 'Sugestão' : `Sugestões (${String(count)})`),
      collapse: 'Colapsar',
      expand: 'Expandir',
      inputPlaceholderWithContext: (label) => `Pergunte sobre ${label}…`,
      inputPlaceholderGeneric: 'Pergunte sobre suas leituras…',
      send: 'Enviar',
      failedTitle: 'A resposta não chegou',
      failedMessage: 'Algo deu errado. Tente novamente.',
      retry: 'Tentar novamente',
      rateLimitTitle: 'Aguarde um momento',
      rateLimitMessage:
        'Você enviou muitas perguntas em sequência. Isso ajuda a manter o serviço estável — em instantes você poderá continuar.',
      rateLimitCountdown: (seconds) => `Disponível em ${String(seconds)}s`,
      cooldownInput: (seconds) => `Aguarde ${String(seconds)}s para enviar novamente`,
      lockedInput: 'Assine para continuar perguntando',
      freeQuestionsLeft: plural(
        'pt-BR',
        (n) => `${String(n)} pergunta grátis restante`,
        (n) => `${String(n)} perguntas grátis restantes`,
      ),
      searchConversations: 'Buscar conversas',
      clearSearch: 'Limpar busca',
      close: 'Fechar',
      noConversationsFound: 'Nenhuma conversa encontrada',
      noConversationsTitle: 'Nenhuma conversa ainda',
      noConversationsBody: 'Suas conversas com o assistente aparecem aqui. Comece perguntando sobre a leitura de hoje.',
      rename: 'Renomear',
      confirmRename: 'Confirmar',
      delete: 'Excluir',
      deleteConfirmation: 'Excluir esta conversa?',
      cancel: 'Cancelar',
      today: 'Hoje',
      yesterday: 'Ontem',
      lastSevenDays: 'Últimos 7 dias',
      monthYear: (month, year) => `${month} de ${String(year)}`,
      activeNow: 'Ativo agora',
      minutesAgo: plural(
        'pt-BR',
        (n) => `há ${String(n)} min`,
        (n) => `há ${String(n)} min`,
      ),
      hoursAgo: plural(
        'pt-BR',
        (n) => `há ${String(n)} hora`,
        (n) => `há ${String(n)} horas`,
      ),
    },
    account: {
      ok: 'OK',
      done: 'Concluir',
      details: {
        title: 'Detalhes da conta',
        loginMethod: 'Método de login',
        loginMethods: { google: 'Google', apple: 'Apple', other: 'E-mail' },
        lastLogin: 'Último login',
        createdAt: 'Conta criada em',
        unknown: '—',
        connectedDevices: 'Dispositivos conectados',
        devicesActive: plural('pt-BR', (n) => `${String(n)} ativo`, (n) => `${String(n)} ativos`),
        thisDevice: 'ESTE APARELHO',
        deviceOptions: 'Opções do dispositivo',
        rename: 'Renomear',
        signOut: 'Sair',
        logout: 'Sair da conta',
        messages: {
          device_signed_out: 'Sessão encerrada nesse aparelho',
          action_error: 'Algo deu errado. Tente novamente.',
        },
      },
      relativeTime: {
        justNow: 'Ativo agora',
        minutesAgo: plural('pt-BR', (n) => `há ${String(n)} min`, (n) => `há ${String(n)} min`),
        hoursAgo: plural('pt-BR', (n) => `há ${String(n)} hora`, (n) => `há ${String(n)} horas`),
      },
      renameDevice: {
        title: 'Renomear dispositivo',
        label: 'Nome do dispositivo',
        save: 'Salvar',
        cancel: 'Cancelar',
        error: 'Algo deu errado. Tente novamente.',
      },
      editProfile: { title: 'Editar perfil', changeName: 'Alterar nome', changeImage: 'Alterar imagem' },
      editName: {
        title: 'Seu nome',
        subtitle: 'Como você quer ser chamado no app.',
        placeholder: 'Digite seu nome',
        cancel: 'Cancelar',
        save: 'Salvar',
        updated: 'Nome atualizado',
      },
      photo: {
        title: 'Foto do perfil',
        useProvider: 'Usar foto da conta Google',
        remove: 'Remover foto atual',
        shortProvider: 'Google',
        shortRemove: 'Remover',
        close: 'Fechar',
        gallery: 'Escolher da galeria',
        shortGallery: 'Galeria',
        messages: {
          photo_synced: 'Foto sincronizada da conta Google',
          photo_removed: 'Foto removida',
          photo_updated: 'Foto de perfil atualizada',
          photo_unreadable: 'Não foi possível ler esse arquivo como imagem.',
          photo_too_large: 'Essa imagem é muito grande. Escolha uma com menos de 15 MB.',
        },
      },
      crop: {
        title: 'Ajustar foto',
        hint: 'Arraste e use o zoom para enquadrar',
        cancel: 'Cancelar',
        flipHorizontal: 'Horizontal',
        flipVertical: 'Vertical',
        rotate: 'Girar',
        close: 'Fechar',
        zoom: 'Zoom',
      },
      logout: {
        title: 'Sair da conta',
        message: 'Tem certeza de que deseja sair da sua conta?',
        confirm: 'Sair',
        cancel: 'Cancelar',
        error: 'Não foi possível sair. Tente novamente.',
        signOutAnyway: 'Sair mesmo assim',
        pendingChangesTitle: 'Não foi possível sair',
        pendingChangesMessage:
          'Não conseguimos sincronizar suas últimas alterações antes de sair. Tente novamente ou continue conectado.',
        syncing: 'Sincronizando seu progresso…',
        endingSession: 'Encerrando sessão…',
        success: 'Você saiu com segurança',
      },
      deleteAccount: {
        title: 'Excluir sua conta?',
        message: 'Esta ação é permanente e não pode ser desfeita. Serão excluídos:',
        removesProgress: 'Progresso, sequência e planos de leitura',
        removesNotes: 'Destaques, anotações e conversas com a IA',
        removesPreferences: 'Preferências e dados sincronizados',
        subscriptionWarning: (store) =>
          `Sua assinatura Pro não é cancelada automaticamente. Cancele ${store} antes de excluir a conta.`,
        stores: { play_store: 'na Google Play', app_store: 'na App Store', web: 'no site onde você assinou' },
        serversNote: 'Seus dados são removidos permanentemente dos nossos servidores no momento da exclusão.',
        confirmationLabel: (keyword) => `Digite ${keyword} para confirmar`,
        deletingData: 'Removendo seus dados…',
        closing: 'Encerrando sua conta…',
        deleted: 'Conta excluída',
        confirm: 'Excluir conta',
        cancel: 'Cancelar',
        success: 'Conta excluída. Sentiremos sua falta.',
        error: 'Não foi possível excluir sua conta. Tente novamente.',
      },
      deleteProgress: {
        title: 'Excluir todo o progresso?',
        message: 'Remove de todos os seus dispositivos e da nuvem:',
        messageSignedOut: 'Remove deste dispositivo:',
        removesChapters: 'Capítulos lidos e sequência de leitura',
        removesPlans: 'Planos em andamento e concluídos',
        keepsAccount: 'Sua conta, assinatura e preferências são mantidas',
        keepsPreferences: 'Sua assinatura e preferências são mantidas',
        deleting: 'Excluindo seu progresso…',
        deleted: 'Progresso excluído',
        cancel: 'Cancelar',
        confirm: 'Excluir',
        error: 'Algo deu errado. Tente novamente.',
      },
    },
    shareVerse: {
      title: 'Compartilhar',
      asText: 'Como texto',
      asTextDescription: 'Enviar o trecho pelo compartilhamento do sistema',
      asImage: 'Como imagem',
      asImageDescription: 'Cartão para Stories e status do WhatsApp',
      imageTitle: 'Compartilhar como imagem',
      typography: 'Tipografia',
      background: 'Fundo',
      share: 'Compartilhar',
      appName: 'Bible Planner',
      addStreak: 'Adicionar sequência',
      removeStreak: 'Remover sequência',
      removeWatermark: 'Remover marca',
      showWatermark: 'Mostrar marca',
      customColor: 'Cor personalizada',
      backgrounds: {
        VIOLET: 'Violeta',
        MIDNIGHT: 'Meia-noite',
        PARCHMENT: 'Pergaminho',
        FOREST: 'Floresta',
        WINE: 'Vinho',
        SUNSET: 'Pôr do sol',
        SKY: 'Céu',
        GRAPHITE: 'Grafite',
      },
      hue: 'Matiz',
      lightness: 'Luminosidade',
      download: 'Salvar imagem',
      imageSaved: 'Imagem salva',
      imageSaveFailed: 'Não foi possível salvar a imagem',
      textShareFailed: 'Não foi possível compartilhar o texto',
      imageRenderFailed: 'Não foi possível criar a imagem',
      photoLoadFailed: 'Não foi possível abrir essa foto',
      proOnly: 'Só no Pro',
      copied: 'Copiado para a área de transferência',
      streakDays: plural(
        'pt-BR',
        (count) => `${String(count)} dia seguido`,
        (count) => `${String(count)} dias seguidos`,
      ),
      fonts: {
        LORA: 'Lora',
        PLAYFAIR: 'Playfair Display',
        DM_SERIF: 'DM Serif Display',
        GARAMOND: 'EB Garamond',
        CAVEAT: 'Caveat',
        MONTSERRAT: 'Montserrat',
      },
    },
  },
  es: {
    appName: 'Planner Bíblico',
    newVersion: { available: 'Nueva versión disponible', reload: 'Recargar' },
    loading: 'Cargando',
    close: 'Cerrar',
    mainNavigation: 'Navegación principal',
    breadcrumb: 'Estás en',
    back: 'Volver',
    opensInNewTab: '(se abre en una pestaña nueva)',
    syncStatus: {
      bringingData: 'Trayendo tus datos…',
      allSet: 'Todo listo',
      failed: 'Aún no pudimos traer todos tus datos. Seguiremos intentándolo.',
    },
    tabs: { plans: 'Planes', books: 'Libros', episodes: 'Episodios', profile: 'Perfil' },
    error: { message: 'Algo salió mal. Por favor, inténtalo de nuevo.', retry: 'Intentar de nuevo' },
    openElsewhere: {
      title: 'Bible Planner está abierto en otra pestaña',
      message: 'Solo funciona en una pestaña a la vez.',
      takeOver: 'Usar aquí',
      closeOthers: 'Cierra las otras pestañas de Bible Planner para continuar.',
    },
    readingPlan: {
      planOrder: 'Orden de lectura',
      moreOptions: 'Más opciones',
      editStartDay: 'Día de inicio del plan',
      deleteProgress: 'Eliminar progreso',
      noProgressToDelete: 'Aún no tienes ningún progreso para eliminar.',
      ok: 'Aceptar',
      orderChronological: 'Orden Cronológico',
      orderBooks: 'Orden de los Libros',
      progressTitle: 'Progreso del plan',
      progressDaysCompleted: (read, total) => `${String(read)} de ${String(total)} días`,
      progressDaysRemaining: (remaining) => `${String(remaining)} días restantes`,
      streakDays: plural(
        'es',
        (n) => `${String(n)} día seguido`,
        (n) => `${String(n)} días seguidos`,
      ),
      noReadForDays: plural(
        'es',
        (n) => `Sin lectura hace ${String(n)} día`,
        (n) => `Sin lectura hace ${String(n)} días`,
      ),
      weekNumber: (week) => `Semana ${String(week)}`,
      weekProgressSummary: (read, total) => `${String(read)} de ${String(total)} días`,
      dayNumber: (day) => `Día ${String(day)}`,
      dayRead: (day) => `Día ${String(day)} leído`,
      todayBadge: 'Hoy',
      chipOverdue: 'Atrasado',
      heroKicker: {
        new: 'Tu primera lectura',
        today: 'Lectura de hoy',
        ahead: 'Vas adelantado',
        behind: 'Continúa donde lo dejaste',
        caughtUp: 'Estás al día',
      },
      heroTomorrowDay: (day) => `Mañana · Día ${String(day)}`,
      heroNextDay: (day) => `Próxima · Día ${String(day)}`,
      heroDayOfTotal: (day, total) => `Día ${String(day)} de ${String(total)}`,
      heroBehindDay: (day, date) => `Día ${String(day)} · ${date}`,
      heroCaughtUpNote: '¡Todo al día! Ya leíste todo lo planeado para hoy.',
      heroNewNote: '¡Bienvenido! Un capítulo a la vez — tú puedes.',
      heroSkipToToday: (day, reading) => `Saltar a hoy · Día ${String(day)} (${reading})`,
      daysAheadNote: plural(
        'es',
        (n) => `Vas ${String(n)} día adelantado. Sigue tu ritmo.`,
        (n) => `Vas ${String(n)} días adelantado. Sigue tu ritmo.`,
      ),
      daysBehindReassure: plural(
        'es',
        (n) => `Vas ${String(n)} día atrasado — sin prisa.`,
        (n) => `Vas ${String(n)} días atrasado — sin prisa.`,
      ),
      heroRead: {
        start: 'Empezar a leer',
        readNow: 'Leer ahora',
        readAhead: 'Leer por adelantado',
        continue: 'Continuar lectura',
        resume: 'Retomar lectura',
      },
      markAsRead: 'Marcar como leído',
      doneTitle: '¡Plan completado!',
      doneSubtitle: plural(
        'es',
        (n) => `Qué logro. ${String(n)} día en la Palabra.`,
        (n) => `Qué logro. ${String(n)} días en la Palabra.`,
      ),
      section: {
        current: 'Esta semana',
        currentBehind: 'Continúa donde lo dejaste',
        upcoming: 'A continuación',
        completed: 'Completadas',
      },
      seeMoreWeeks: plural(
        'es',
        (n) => `Ver ${String(n)} semana más`,
        (n) => `Ver ${String(n)} semanas más`,
      ),
      seeLess: 'Ver menos',
      motivation: {
        overall_zero: 'Todo empieza con una página.',
        overall_early_start: '¡Gran comienzo! El hábito está naciendo.',
        overall_building_solid: 'Estás construyendo algo sólido.',
        overall_approaching_third: 'Casi un tercio completado. ¡Sigue!',
        overall_past_thirty: '¡Ya pasaste el 30%! Impresionante.',
        overall_halfway: '¡Mitad del camino recorrido!',
        overall_more_than_half: 'Más de la mitad. La constancia es tuya.',
        overall_three_quarters: 'Tres cuartos completados. No pares ahora.',
        overall_final_stretch: 'La recta final se acerca.',
        overall_almost_there: 'Casi lo logras. ¡Un último esfuerzo!',
        overall_completed: '¡Plan completado! Qué logro.',
        streak_1: 'Primer día — lo más difícil ya pasó.',
        streak_3: '3 días seguidos. El hábito está empezando.',
        streak_7: '¡Una semana entera. Eres constante!',
        streak_14: '¡Dos semanas sin parar. Qué disciplina!',
        streak_30: 'Un mes de fidelidad. Extraordinario.',
        streak_100: '100 días. Esto es transformación de vida.',
        day_not_started: 'Hoy aún no — hay tiempo.',
        day_started: 'Empezaste el día en la Palabra.',
        day_completed: '¡Misión del día cumplida!',
        day_one_overdue: 'Volver también es valentía.',
        day_multiple_overdue: 'Sin culpa — vuelve a tu ritmo.',
        milestone_entered_new_testament: '¡Llegaste al Nuevo Testamento!',
        milestone_first_book_completed: '¡Primer libro completado en el plan!',
      },
      motivationOnlyOneBookLeft: (book) => `Solo queda ${book}.`,
      motivationBookCompleted: (book) => `Terminaste ${book}. ¡Próximo capítulo!`,
    },
    books: {
      search: 'Buscar',
      searchPlaceholder: 'Buscar libro...',
      clearSearch: 'Borrar búsqueda',
      testament: 'Testamento',
      testamentAll: 'Todos',
      filterOptions: { only_read: 'Leídos', only_unread: 'No leídos', favorites: 'Favoritos' },
      viewOptions: 'Opciones de visualización',
      layout: 'Diseño',
      layoutOptions: {
        list: 'Lista',
        grid: 'Cuadrícula amplia',
        grid_medium: 'Cuadrícula media',
        grid_dense: 'Cuadrícula densa',
      },
      gridColumns: (count) => `Cuadrícula · ${String(count)} columnas`,
      favorite: 'Favorito',
      completed: 'Completado',
      progress: (chapters, percentage) => `${chapters} capítulos, ${percentage}`,
      booksCount: plural(
        'es',
        (n) => `${String(n)} libro`,
        (n) => `${String(n)} libros`,
      ),
      emptyTitle: 'No se encontraron libros',
      emptyMessage: 'Prueba otra búsqueda o desactiva un filtro.',
      searchGoTo: 'Ir a',
      passageChapter: (chapter, count) => `Capítulo ${String(chapter)} de ${String(count)}`,
      passageNoVersion: 'Descarga una versión de la Biblia para ver aquí el texto del versículo.',
      chapterRead: 'Capítulo leído',
      chapterNotFound: (book, count, chapter) =>
        `${book} llega hasta el capítulo ${String(count)}. No existe el capítulo ${String(chapter)}.`,
      verseNotFound: (book, chapter, count, verse) =>
        `${book} ${String(chapter)} llega hasta el versículo ${String(count)}. No existe el versículo ${String(verse)}.`,
      voiceSearch: 'Buscar por voz',
      voiceListening: 'Escuchando…',
      voiceHint: 'Di el nombre de un libro, como “Salmos”.',
      voiceNotUnderstood: 'No te entendí',
      voiceNotUnderstoodMessage: 'Inténtalo de nuevo, hablando con claridad.',
      voiceCancel: 'Cancelar',
      voiceRetry: 'Reintentar',
      microphone: 'Micrófono',
      microphoneDeniedTitle: 'Micrófono bloqueado',
      microphoneDeniedMessage: 'Para buscar por voz, permite que este sitio use el micrófono en los ajustes del navegador.',
      microphoneDeniedDismiss: 'Aceptar',
    },
    day: {
      dayTitle: (day) => `Día ${String(day)}`,
      weekTitle: (week) => `Semana ${String(week)}`,
      askAi: 'Pregúntale a la IA',
      markDayRead: 'Marcar como leído',
      markDayUnread: 'Marcar como no leído',
      passagesSection: 'Pasajes',
      passagesProgress: (read, total) =>
        `${String(read)} de ${String(total)} ${total === 1 ? 'pasaje leído' : 'pasajes leídos'}`,
      versesRange: (start, end) => `Versículos ${String(start)}–${String(end)}`,
      statusRead: 'Leído',
      statusUnread: 'No leído',
      closeDay: 'Cerrar',
      markPassageRead: (passage) => `Marcar ${passage} como leído`,
      markPassageUnread: (passage) => `Marcar ${passage} como no leído`,
      studyTitle: 'Estudio del día',
      plannedReadDate: 'Fecha de lectura programada',
      completedDate: 'Fecha de finalización',
      noDateSet: 'No hay fecha establecida',
      editCompletedDate: 'Editar fecha de finalización',
      edit: 'Editar',
      selectTime: 'Seleccionar hora',
      notes: 'Notas',
      notesPlaceholder: 'Escribe tus notas personales sobre los pasajes del día…',
      clearNotes: 'Limpiar notas',
      nothingToDelete: 'No hay nada que eliminar todavía',
      failedToToggleChapter: 'No se pudo alternar el estado de lectura del capítulo',
      ok: 'Aceptar',
      cancel: 'Cancelar',
      done: 'Listo',
    },
    deleteNotes: {
      title: 'Eliminar Notas',
      message: '¿Estás seguro de que deseas eliminar las notas de este día? Esta acción no se puede deshacer.',
      cancel: 'Cancelar',
      confirm: 'Eliminar',
    },
    unsupportedRoute: {
      title: 'Aún no disponible en la web',
      message: 'Por ahora, esta pantalla solo está en la app.',
      back: 'Volver',
    },
    read: {
      chapterTitle: (book, chapter) => `${book} ${String(chapter)}`,
      actions: 'Acciones de lectura',
      chapters: 'Capítulos',
      readerAppearance: 'Apariencia de la lectura',
      chapterStudy: 'Estudio',
      changeBibleVersion: 'Cambiar Versión de la Biblia',
      moreOptions: 'Más opciones',
      annotations: 'Anotaciones',
      verticalReading: 'Lectura vertical',
      readingRuler: 'Regla de lectura',
      rulerHandle: 'Arrastrar la regla de lectura',
      rulerHeight: 'Altura de la banda',
      rulerLines: (lines) => (lines === 1 ? `${String(lines)} línea` : `${String(lines)} líneas`),
      rulerDecreaseHeight: 'Reducir la altura de la banda',
      rulerIncreaseHeight: 'Aumentar la altura de la banda',
      rulerDismiss: 'Apagar la regla de lectura',
      rulerPosition: (line, lines) => `Línea ${String(line)} de ${String(lines)}`,
      previousChapter: 'Anterior',
      nextChapter: 'Siguiente',
      markAsRead: 'Marcar como Leído',
      statusRead: 'Leído',
      markAsUnreadHint: 'Marca el capítulo como no leído',
      highlighted: 'Resaltado',
      openNote: 'Abrir nota',
      openHandwrittenNote: 'Abrir nota escrita a mano',
      phraseHighlighted: 'Fragmento resaltado',
      undoPhraseHighlight: 'Deshacer',
      phraseHint: 'Mantén pulsada una palabra para resaltar solo un fragmento.',
      phraseHintMouse: 'Arrastra sobre el texto para resaltar solo un fragmento.',
      phraseKeyboardHelp:
        'Para seleccionar solo un fragmento, ve a un versículo y presiona Shift con la flecha derecha o izquierda. Agrega Alt para cambiar el inicio del fragmento.',
      dismissPhraseHint: 'Entendido',
      studyCardTitle: 'Estudiar este capítulo',
      studyCardSubtitle: 'Resumen, contexto y reflexiones · IA',
      studyCardSubtitleWithChapter: (chapter) => `${chapter} · Resumen, contexto y reflexiones · IA`,
      unknownError: 'Ocurrió un error desconocido.',
      retry: 'Reintentar',
      chapterNotDownloaded: (book, chapter, version) =>
        `Aún no has descargado “${book} ${String(chapter)}” en la versión “${version}”.`,
      downloadVersion: 'Descargar',
      downloadVersionWithSize: (size) => `Descargar (${size})`,
      downloadingProgress: (percent) => `Descargando ${percent}`,
      pausedProgress: (percent) => `Pausado ${percent}`,
      resumeDownload: 'Reanudar descarga',
      sizeProgress: (downloaded, total) => `${downloaded} de ${total}`,
      statusWithSize: (status, size) => `${status} · ${size}`,
      manageBibleVersions: 'Administrar Versiones de la Biblia',
    },
    listening: {
      listen: 'Escuchar',
      listenToChapter: 'Escuchar el Capítulo',
      nowPlaying: 'Reproduciendo ahora',
      openPlayer: 'Abrir el Reproductor',
      preparing: 'Preparando la voz…',
      pausedAt: (verse) => `En pausa en ${verse}`,
      backToVerse: (verse) => `Volver al Versículo Actual · ${verse}`,
      beingRead: 'Leyéndose',
      close: 'Dejar de Escuchar',
      dismiss: 'Descartar',
      finishOfferTitle: (chapter) => `${chapter} terminado`,
      finishOfferContinuing: (chapter) => `Reproduciendo ${chapter}`,
      finishOfferDone: 'Escuchaste el capítulo completo',
      markAsRead: 'Marcar como Leído',
      interruptedTitle: 'Audio interrumpido',
      resume: 'Reanudar',
      unlock: 'Desbloquear',
      lockedTitle: (chapter) => `Continuar en ${chapter}`,
      lockedBody: 'Desbloquéalo para seguir escuchando o hazte Pro',
      miniDay: (index, count, remaining) =>
        `Lectura de hoy · ${String(index)} de ${count === 1 ? '1 capítulo' : `${String(count)} capítulos`} · quedan ${remaining}`,
      miniFinished: 'Capítulo terminado · toca para escucharlo de nuevo',
      miniNotLoaded: 'En pausa · toca play para escuchar',
      miniPaused: (remaining) => `En pausa · quedan ${remaining}`,
      miniPlaying: (version, remaining) => `${version} · quedan ${remaining}`,
      nextVerse: 'Versículo Siguiente',
      previousVerse: 'Versículo Anterior',
      previousChapter: 'Capítulo Anterior',
      nextChapter: 'Capítulo Siguiente',
      pause: 'Pausar',
      play: 'Reproducir',
      sleepTimerEnded: 'Temporizador terminado · buenas noches',
      retry: 'Reintentar',
      signIn: 'Iniciar Sesión',
      unavailable: {
        needs_connection: { title: () => 'Sin conexión', body: 'Conéctate a internet para escuchar este capítulo' },
        needs_sign_in: { title: () => 'Inicia sesión para escuchar', body: 'Los capítulos narrados necesitan una cuenta' },
        version_unavailable: {
          title: (version) => `Sin narración para la ${version}`,
          body: 'Elige otra versión de la Biblia para escuchar',
        },
        audio_unavailable: { title: () => 'Audio no disponible', body: 'No se pudo cargar este capítulo ahora' },
        narration_paused: {
          title: () => 'Narración en pausa por ahora',
          body: 'Los capítulos nuevos vuelven el mes que viene. Los ya narrados siguen sonando.',
        },
        limit_reached: {
          title: () => 'Ya usaste la escucha gratis de hoy',
          body: 'Vuelve mañana. Con Pro escuchas todos los capítulos que quieras.',
        },
      },
      verseReference: (book, chapter, verse) => `${book} ${String(chapter)}:${String(verse)}`,
      sheetSubtitle: (version, verses, total) => `Versión ${version} · ${String(verses)} versículos · ${total}`,
      aiVoice: 'Narrado por voces generadas por IA',
      autoNext: 'Continuar en el Siguiente Capítulo',
      autoNextOn: (chapter) => `Al terminar, sigue con ${chapter}`,
      autoNextOff: 'Se detiene al final de este capítulo',
      lockedSheet: (chapter) => `Desbloquea ${chapter} para seguir escuchando`,
      verseOf: (index, count) => `Versículo ${String(index)} de ${String(count)}`,
      timeRemaining: (elapsed, remaining) => `${elapsed} · quedan ${remaining}`,
      position: 'Posición en el Capítulo',
      sleepTimer: 'Temporizador para Dormir',
      sleepTimerPausesIn: (time) => `Se pausa en ${time}`,
      sleepTimerStopsAtEnd: 'Se detiene al terminar este capítulo',
      sleepTimerOptions: {
        off: 'Apagado',
        fifteen_minutes: '15 min',
        thirty_minutes: '30 min',
        end_of_chapter: 'Fin del Capítulo',
      },
      speed: 'Velocidad',
      speedOption: (speed) => `${speed}×`,
      wordHighlight: 'Resaltar la Palabra Leída',
      wordHighlightOn: 'Sigue el texto mientras escuchas',
      wordHighlightOff: 'Solo se marca el versículo que se lee',
    },
    profile: {
      title: 'Perfil',
      preferences: 'Preferencias',
      themeOption: 'Tema',
      appLanguageOption: 'Idioma',
      bibleVersionOption: 'Versión de la Biblia',
      startDate: 'Fecha de inicio del plan',
      connectWatchOption: 'Conectar reloj',
      studySuggestionOption: 'Sugerencia de estudio',
      studySuggestion: { dialog: 'Activada · aviso destacado', banner: 'Activada · banner discreto', disabled: 'Desactivada' },
      supportSection: 'Soporte y comentarios',
      connectionOption: 'Conexión',
      contactSupportOption: 'Contactar soporte',
      rateAppOption: 'Valorar la app',
      rateStore: {
        message: '¿En qué tienda quieres valorar la app?',
        playStore: 'Google Play',
        appStore: 'App Store',
        cancel: 'Cancelar',
      },
      appSection: 'App',
      checkForUpdatesOption: 'Buscar actualizaciones',
      checkForUpdatesChecking: 'Buscando…',
      releaseNotesOption: 'Notas de la Versión',
      releaseNotesSubtitle: 'Mira qué cambió',
      getMobileAppOption: 'Descargar la app en el teléfono',
      getMobileAppSubtitle: 'Android y iPhone',
      socialSection: 'Social',
      instagram: 'Instagram',
      accountDataSection: 'Cuenta y datos',
      deleteProgressOption: 'Eliminar todo el progreso',
      deleteProgressSubtitle: 'Tu cuenta y suscripción se mantienen',
      deleteAccountOption: 'Eliminar cuenta',
      deleteAccountSubtitle: 'Elimina permanentemente tu cuenta y todos los datos',
      logout: 'Cerrar sesión',
      privacyPolicy: 'Política de Privacidad',
      termsOfService: 'Términos de Servicio',
      privacyOptions: 'Opciones de privacidad',
      appVersion: (version) => `Versión ${version}`,
      proAndSupport: 'Pro y Soporte',
      proSection: 'Pro',
      becomePro: 'Hazte Pro',
      becomeProSubtitle: 'Desbloquea funciones exclusivas y apoya nuestra misión.',
      youArePro: 'Eres Pro',
      proDescription: '¡Gracias por tu apoyo!',
      proEnded: 'Tu Pro terminó',
      paymentFailedKeepPro: 'El pago falló. Actualízalo para seguir siendo Pro.',
      paymentFailedGetProBack: 'El pago falló. Actualízalo para recuperar Pro.',
      donateOption: 'Donar',
      donateSubtitle: 'Apoya nuestro trabajo y ayúdanos a mantener el desarrollo.',
      themes: { light: 'Claro', dark: 'Oscuro', system: 'Predeterminado del sistema' },
      colorSchemes: {
        dynamic_colors: 'Colores dinámicos',
        standard_contrast: 'Contraste estándar',
        medium_contrast: 'Contraste medio',
        high_contrast: 'Contraste alto',
      },
      todayDate: (date) => `Hoy, ${date}`,
      loggedOutTitle: 'No has iniciado sesión',
      loggedOutSubtitle: 'Inicia sesión para disfrutar de una mejor experiencia.',
      noName: 'Usuario',
      editProfile: 'Editar perfil',
      photo: 'Foto de perfil',
      accountErrorTitle: 'Error',
      accountErrorSubtitle: 'Se produjo un error al iniciar sesión.',
      signIn: 'Iniciar sesión',
      annotationsOption: 'Anotaciones',
      annotationsSummaryEmpty: 'Destacados, versículos guardados y notas',
      highlightCount: plural(
        'es',
        (count) => `${String(count)} destacado`,
        (count) => `${String(count)} destacados`,
      ),
      savedCount: plural(
        'es',
        (count) => `${String(count)} guardado`,
        (count) => `${String(count)} guardados`,
      ),
      noteCount: plural(
        'es',
        (count) => `${String(count)} nota`,
        (count) => `${String(count)} notas`,
      ),
      otherVersionCount: (count, version) =>
        new Intl.PluralRules('es').select(count) === 'one'
          ? `${String(count)} marca en ${version}`
          : `${String(count)} marcas en ${version}`,
      messages: {
        no_progress_to_delete: 'No hay progreso para eliminar',
        login_requires_internet: 'Necesitas conexión a internet para iniciar sesión',
        logout_requires_internet: 'Necesitas conexión a internet para cerrar sesión de forma segura',
        delete_account_requires_internet: 'Conéctate a internet para eliminar tu cuenta',
        up_to_date: 'Ya tienes la versión más reciente',
        update_check_failed: 'No se pudo buscar actualizaciones. Revisa tu conexión e inténtalo de nuevo.',
      },
      ok: 'OK',
    },
    preferences: {
      themeTitle: 'Tema',
      appearance: 'Apariencia',
      themes: { light: 'Claro', dark: 'Oscuro', system: 'Sistema' },
      dynamicColors: 'Colores dinámicos',
      dynamicColorsInfo: 'Información',
      contrast: 'Contraste',
      contrasts: { standard: 'Estándar', medium: 'Medio', high: 'Alto' },
      coverAnimations: 'Animaciones de las portadas',
      coverAnimationsDescription: 'Desactívalas para dejar quietas las portadas',
      themeSyncDescription: 'Guarda tu tema en tu cuenta y lo aplica en todos tus dispositivos',
      languageTitle: 'Idioma de la Aplicación',
      languageSyncDescription: 'Mantén tu idioma igual en todos tus dispositivos',
      syncTitle: 'Sincronizar entre dispositivos',
    },
    contactSupport: {
      title: 'Contactar soporte',
      description: 'Abriremos tu app de correo con un mensaje listo. Solo describe el problema y envíalo — la atención es 100% humana, realizada por personas reales.',
      emailTo: 'Para',
      diagnosticsHeader: 'Se incluirá en el correo',
      appVersionLabel: 'Versión de la app',
      platformLabel: 'Plataforma',
      languageLabel: 'Idioma',
      accountLabel: 'Cuenta',
      subscriptionLabel: 'Suscripción',
      accountNotConnected: 'No conectada',
      subscriptions: { free: 'Gratuita', pro: 'Pro' },
      platforms: { android: 'Android', ios: 'iOS', desktop: 'Escritorio', web: 'Web' },
      openEmail: 'Abrir correo',
      copyEmail: 'Copiar dirección de correo',
      emailCopied: 'Correo copiado al portapapeles',
      channelsDescription: 'Escribe por WhatsApp o correo. El mensaje ya va listo, solo describe el problema. Te responde una persona real.',
      addressLabel: 'Correo de soporte',
      messageDiagnosticsHeader: 'Se incluirá en el mensaje',
      emailOnlyAccountLabel: 'Cuenta (solo en el correo)',
      whatsApp: 'WhatsApp',
      email: 'Correo',
    },
    languageNames: { en: 'Inglés', 'pt-BR': 'Portugués (Brasil)', es: 'Español' },
    releaseNotes: {
      title: 'Notas de la Versión',
      openOnGithub: 'Abrir en GitHub',
      tabs: { latest: 'Última Actualización', upcoming: 'Próximas Versiones', past_versions: 'Versiones Anteriores' },
      tagLatest: 'RECIENTE',
      tagUpcoming: 'AÚN NO DISPONIBLE',
      errorLoading: 'Error al cargar las notas de la versión. Por favor, inténtelo de nuevo más tarde.',
      relativeDate: {
        today: 'Hoy',
        yesterday: 'Ayer',
        tomorrow: 'Mañana',
        daysAgo: plural(
          'es',
          (count) => `Hace ${String(count)} día`,
          (count) => `Hace ${String(count)} días`,
        ),
        lastWeek: 'Semana pasada',
        weeksAgo: plural(
          'es',
          (count) => `Hace ${String(count)} semana`,
          (count) => `Hace ${String(count)} semanas`,
        ),
        lastMonth: 'Mes pasado',
        monthsAgo: plural(
          'es',
          (count) => `Hace ${String(count)} mes`,
          (count) => `Hace ${String(count)} meses`,
        ),
      },
    },
    bibleVersion: {
      title: 'Versión de la Biblia',
      description: 'Descarga para leer sin conexión y elige tu versión predeterminada.',
      syncDescription:
        'Si está activo, la versión que eliges se usa en todos tus dispositivos. Si no, cada uno conserva la suya.',
      download: 'Descargar',
      pause: 'Pausar',
      resume: 'Reanudar',
      delete: 'Eliminar',
      update: 'Actualizar',
      downloaded: 'Descargado',
      downloadingProgress: (percent) => `Descargando ${percent}%`,
      pausedProgress: (percent) => `Pausado ${percent}%`,
      tapToDownload: 'Toca para descargar',
      waitingForDownload: 'Elegida en otro dispositivo. Se usará aquí cuando se descargue.',
      updateAvailable: 'Actualización disponible',
      statusWithSize: (status, size) => `${status} · ${size}`,
      sizeProgress: (done, total) => `${done} de ${total}`,
      megabytes: (whole, tenth) => `${String(whole)},${String(tenth)} MB`,
      loadError: 'No se pudieron cargar las versiones de la Biblia. Inténtalo de nuevo.',
      tryAgain: 'Intentar Nuevamente',
      back: 'Volver',
      close: 'Cerrar',
      search: 'Buscar versiones',
      clearSearch: 'Borrar búsqueda',
      filterDownloaded: 'Descargadas',
      filterLanguage: 'Idioma',
      noResultsTitle: 'No se encontraron versiones',
      noResultsQuery: (query) => `Nada coincide con “${query}”.`,
      noResultsFilters: 'Ninguna versión coincide con los filtros elegidos.',
      clearFilters: 'Borrar filtros',
    },
    editPlanStartDate: { title: 'Fecha de inicio del plan', ok: 'Aceptar', cancel: 'Cancelar' },
    studySuggestion: {
      title: 'Sugerencia de estudio',
      scopeNote: 'Vale solo para la pantalla de lectura del capítulo.',
      description:
        'Al marcar el último capítulo programado para el día, la app ofrece el estudio de ese día. Es un análisis que reúne todos los pasajes leídos, diferente del estudio de cada capítulo.',
      toggleTitle: 'Mostrar la sugerencia',
      toggleSubtitleOn: 'Al concluir el último capítulo del día',
      toggleSubtitleOff: 'No verás la sugerencia',
      howItAppears: 'CÓMO APARECE',
      modes: {
        dialog: {
          title: 'Aviso destacado',
          description: 'Una ventana cubre la pantalla con el resumen del día y el botón para generar el estudio.',
        },
        banner: {
          title: 'Banner discreto',
          description: 'Una franja en la parte inferior que no interrumpe la lectura y desaparece al descartarla.',
        },
      },
      messages: {
        enabled: 'Sugerencia de estudio activada',
        disabled: 'Ya no verás la sugerencia al concluir el día',
        mode_blocked: 'Activa la sugerencia para elegir cómo aparece',
      },
      syncDescription: 'Guarda tu sugerencia de estudio en tu cuenta y la aplica en todos tus dispositivos',
      ok: 'Aceptar',
    },
    readerAppearance: {
      title: 'Apariencia de la lectura',
      textSize: 'Tamaño del texto',
      textSizeSample: 'A',
      font: 'Fuente',
      fontPreview: 'Aa',
      fonts: {
        LORA: 'Lora',
        LITERATA: 'Literata',
        GARAMOND: 'Garamond',
        CRIMSON: 'Crimson',
        BITTER: 'Bitter',
        SYSTEM: 'Sistema',
        NUNITO: 'Nunito',
        ATKINSON: 'Atkinson',
        DYSLEXIC: 'Dislexia',
      },
      noteIcon: 'Icono de notas',
      noteIconDescription: 'Marca los versículos con notas; tócalo para abrir la nota',
      verticalReading: 'Lectura vertical',
      verticalReadingDescription: 'Sigue en el capítulo siguiente o en el anterior sin salir de la pantalla',
      ruler: 'Regla de lectura',
      rulerDescription: 'Empieza en el título del capítulo; arrastra el asa para moverla',
      rulerDescriptionWide: 'La línea bajo el cursor queda en foco',
    },
    login: {
      title: 'Iniciar sesión',
      continueWith: { google: 'Continuar con Google', apple: 'Continuar con Apple' },
      testAccount: { free: 'Cuenta de prueba: Free', pro: 'Cuenta de prueba: Pro' },
      notNow: 'Ahora no',
      errors: {
        connection: 'No tienes internet. Conéctate e inténtalo de nuevo.',
        server: 'Nuestro servidor tiene un problema. No es tu internet. Inténtalo de nuevo en unos minutos.',
        unconfirmed: 'No pudimos comunicarnos con el servidor. Puede ser tu conexión o un problema nuestro.',
        slow_network: 'Tu internet está lento. Si puedes, usa otra red e inténtalo de nuevo.',
        email_required:
          'Necesitas compartir tu correo electrónico para iniciar sesión. Inténtalo de nuevo y elige compartirlo.',
        generic: 'Algo salió mal. Por favor, inténtalo de nuevo más tarde.',
      },
      termsBefore: 'Al continuar, aceptas nuestros ',
      termsOfService: 'Términos de Servicio',
      termsBetween: ' y ',
      privacyPolicy: 'Política de Privacidad',
      termsAfter: '.',
    },
    loginWarning: {
      title: 'Inicio de sesión requerido',
      messages: {
        purchase:
          'Inicia sesión primero para que tu suscripción Pro quede vinculada a tu cuenta en todos tus dispositivos.',
        day_study:
          'Inicia sesión primero para que tus análisis gratis de IA queden vinculados a tu cuenta en todos tus dispositivos.',
        chapter_study:
          'Inicia sesión primero para que tus análisis gratis de IA queden vinculados a tu cuenta en todos tus dispositivos.',
        ai_chat:
          'Inicia sesión primero para que tus conversaciones con la IA queden guardadas en tu cuenta en todos tus dispositivos.',
        chapter_listening: 'Inicia sesión para escuchar los capítulos narrados con voces naturales.',
        preferences_theme: 'Inicia sesión primero para mantener tu tema sincronizado en todos tus dispositivos.',
        preferences_language: 'Inicia sesión primero para mantener tu idioma sincronizado en todos tus dispositivos.',
        preferences_study_suggestion:
          'Inicia sesión primero para mantener tu sugerencia de estudio sincronizada en todos tus dispositivos.',
        preferences_bible_version: 'Inicia sesión primero para mantener tu versión de la Biblia sincronizada en todos tus dispositivos.',
      },
      login: 'Iniciar sesión',
      dismiss: 'Ahora no',
    },
    connection: {
      causes: {
        server: {
          title: 'Nuestro servidor tiene un problema',
          message: 'No es tu internet. Inténtalo de nuevo en unos minutos. Puedes seguir leyendo.',
        },
        offline: {
          title: 'No tienes internet',
          message: 'Conéctate para continuar.',
        },
        unconfirmed: {
          title: 'No pudimos comunicarnos con el servidor',
          message: 'Puede ser tu conexión o un problema nuestro.',
        },
        slow_network: {
          title: 'Tu internet está lento',
          message: 'Acércate al Wi-Fi o usa otra red e inténtalo de nuevo.',
        },
      },
      retry: 'Intentar de nuevo',
      retrying: 'Intentando…',
      autoRetry: 'La app lo intenta de nuevo cuando vuelva el internet.',
      autoRetryAlone: 'La app lo intenta de nuevo por sí sola.',
      understand: 'Qué está pasando',
      worksTitle: 'Sigue funcionando',
      works: 'Leer las versiones descargadas, marcar lecturas y escribir notas.',
      savedTitle: 'Guardado en este navegador',
      saved: 'Lo que marcas y escribes irá a tu cuenta cuando vuelva la conexión.',
      savedSignedOut: 'Lo que marcas y escribes se queda aquí. Cuando inicies sesión, irá a tu cuenta.',
      waitsTitle: 'Necesita la conexión',
      waits: 'Iniciar sesión, descargar versiones, estudios, chat y audio.',
      tipsTitle: 'Puedes probar',
      tips: 'Cambiar entre Wi-Fi y datos móviles, pausar la VPN o el bloqueador de anuncios y recargar la página.',
      resolvedTitle: 'La conexión volvió a funcionar',
      close: 'Cerrar',
      noticeUnderstand: 'Saber más',
      lastAttempt: (time) => `Último intento: ${time}`,
      noticeSaved: 'Lo que marcaste está guardado en este navegador.',
      noticeSlow: 'Algunas pantallas pueden tardar.',
      serverChapterMessage: 'No es tu internet. Cuando el servidor vuelva, podrás descargarlo y leerlo.',
      readDownloaded: 'Leer en una versión descargada',
      storageTitle: 'Falta espacio en este navegador',
      storageMessage: 'Este capítulo no cupo. Libera espacio e inténtalo de nuevo.',
      manageVersions: 'Administrar versiones descargadas',
      sessionLost: 'Tu sesión terminó. Lo que marcaste está guardado en este navegador.',
      sessionLostLogin: 'Iniciar sesión',
      subjects: {
        chapter: 'Este capítulo aún no se ha descargado.',
        study: 'El estudio no se cargó.',
        episodes: 'Los episodios no se cargaron.',
        versions: 'Las versiones de la Biblia no se cargaron.',
      },
    },
    loginSyncNudge: {
      title: 'Guarda tu progreso',
      message:
        'No has iniciado sesión, así que este cambio solo se guarda en este dispositivo. Inicia sesión para respaldarlo y mantenerlo sincronizado en todos tus dispositivos.',
      login: 'Iniciar sesión',
      notNow: 'Ahora no',
      dontShowAgain: 'No volver a mostrar',
    },
    paymentFailed: {
      title: 'Tu pago no se procesó',
      until: (a: string) => `No se pudo cobrar la renovación de tu suscripción Pro. Actualiza el pago hasta el ${a} para seguir siendo Pro.`,
      keep: 'No se pudo cobrar la renovación de tu suscripción Pro. Actualiza el pago para seguir siendo Pro.',
      ended: 'Pro terminó porque no se pudo cobrar la renovación. Actualiza el pago para recuperarlo.',
      updatePayment: 'Actualizar pago',
      seeSubscription: 'Ver suscripción',
      notNow: 'Ahora no',
    },
    paywall: {
      titleBecome: 'Hazte',
      titlePro: 'Pro',
      subtitle: 'Profundiza tu estudio sin límites.',
      choosePlan: 'Elige tu plan',
      whatYouUnlock: 'LO QUE DESBLOQUEAS',
      features: {
        ai_day_study: {
          title: 'Estudio del día ilimitado',
          description: 'Visión general, contexto histórico y preguntas guiadas para cada lectura.',
        },
        ai_chapter_study: {
          title: 'Estudio de capítulo ilimitado',
          description: 'Estudia cualquier capítulo de la Biblia, cuantas veces quieras.',
        },
        ai_chat: {
          title: 'Chat con IA ilimitado',
          description: 'Pregunta lo que quieras sobre la Biblia y sigue la conversación.',
        },
        chapter_listening: {
          title: 'Escucha ilimitada de capítulos',
          description: 'Escucha los capítulos narrados con voces naturales, sin límite diario.',
        },
        episodes: { title: 'Todos los episodios', description: 'Escucha la serie completa de cada libro de la Biblia.' },
        ad_free: { title: 'Sin anuncios', description: 'Lee y estudia sin interrupciones.' },
        highlight_colors: {
          title: 'Paleta de resaltados completa',
          description: 'Desbloquea todos los colores y crea los tuyos.',
        },
        share_image_style: {
          title: 'Tarjetas de versículo a tu manera',
          description: 'Elige cualquier color, usa tus propias fotos y comparte sin la marca de Bible Planner.',
        },
      },
      unlimitedNotes: {
        title: 'Crear Notas Ilimitadas',
        description: (maxFreeNotes) => `Plan gratuito limitado a ${String(maxFreeNotes)} notas.`,
      },
      plans: {
        monthly: { title: 'Mensual', description: 'Flexible, cancela cuando quieras', perPeriod: 'por mes', unit: 'mes' },
        annual: { title: 'Anual', description: 'Cobrado anualmente', perPeriod: 'por año', unit: 'año' },
      },
      savePercent: (percent) => `AHORRA ${String(percent)}%`,
      subscribe: 'Suscribirse',
      alreadySubscribed: '¿Ya estás suscrito?',
      restorePurchase: 'Restaura tu compra.',
      autoRenewal: (price, perPeriod) => `Se renueva automáticamente por ${price} ${perPeriod} hasta que canceles.`,
      paymentInfo: (storeName) => `Pago seguro a través de ${storeName}. Cancela en cualquier momento.`,
      termsOfService: 'Términos de Servicio',
      privacyPolicy: 'Política de Privacidad',
      finishInBrowser: 'Completa el pago en la pestaña que se abrió en el navegador. Pro se activa aquí automáticamente.',
      openAgain: 'Abrir de nuevo',
      loadError: 'No se pudieron cargar las opciones de suscripción.',
      errors: {
        purchase_cancelled: () => 'La compra fue cancelada.',
        network: () => 'Error de red. Por favor, inténtalo de nuevo.',
        payment_pending: () => 'El pago está pendiente de aprobación.',
        restore_purchase_failed: (storeName) => `No se encontró ninguna suscripción en la ${storeName}.`,
        browser_checkout_not_confirmed: () =>
          'La compra aún no fue confirmada. Termina el pago en tu navegador — el Pro se activa automáticamente.',
        unknown: () => 'Algo salió mal. Por favor, inténtalo de nuevo.',
      },
      ok: 'Aceptar',
    },
    paywallTeaser: {
      subscribe: 'Suscribirse a Pro',
      reasons: {
        highlight_custom_color: {
          title: 'Más colores con Pro',
          body: 'Los primeros colores siguen siendo gratis. Con Pro puedes usar toda la paleta y crear tus propios colores para diferenciar temas, promesas y oraciones.',
          dismiss: 'Usar los colores gratis',
        },
        chapter_study_limit: {
          title: 'Tus estudios gratis se acabaron',
          body: 'Ya usaste tus estudios de capítulo gratis. Con Pro puedes estudiar cualquier capítulo, cuantas veces quieras — además del estudio del día y el chat sin límites.',
          dismiss: 'Ahora no',
        },
        chapter_listening_limit: {
          title: 'Ya usaste la escucha gratis de hoy',
          body: 'Cada día puedes desbloquear capítulos para escuchar con un video corto. Con Pro escuchas cualquier capítulo, todos los que quieras — y sigue al siguiente solo.',
          dismiss: 'Ahora no',
        },
        chapter_listening_free_limit: {
          title: 'Ya usaste la escucha gratis de hoy',
          body: 'La escucha gratis vuelve mañana. Con Pro escuchas cualquier capítulo, todos los que quieras — y sigue al siguiente solo.',
          dismiss: 'Ahora no',
        },
        chapter_listening_pro_only: {
          title: 'Escucha con Pro',
          body: 'Con Pro puedes escuchar cualquier capítulo narrado por voces naturales, todos los que quieras, y seguir con el siguiente solo.',
          dismiss: 'Ahora no',
        },
        share_image_style: {
          title: 'Haz la tarjeta a tu manera con Pro',
          body: 'Las fuentes y los fondos predefinidos siguen gratis. Con Pro eliges cualquier color, usas tus propias fotos y compartes sin la marca de Bible Planner.',
          dismiss: 'Usar los estilos gratis',
        },
      },
    },
    congrats: {
      title: 'Pro Desbloqueado',
      message: 'Disfruta de acceso total a todas las funciones y contenido exclusivo. ¡Gracias por actualizar!',
      button: 'Empezar a Explorar',
    },
    subscriptionDetails: {
      paymentFailed: 'Pago rechazado',
      active: 'Activo',
      plans: { monthly: 'Pro / Plan Mensual', annual: 'Pro / Plan Anual', unknown: 'Plan Pro' },
      purchaseDate: 'Fecha de Compra',
      renews: 'Renueva el',
      origin: 'Origen',
      stores: { play_store: 'Google Play', app_store: 'App Store', web: 'Sitio web' },
      title: 'Suscripción',
      canceled: 'Cancelada',
      pricePerMonth: (a: string) => `${a} al mes`,
      pricePerYear: (a: string) => `${a} al año`,
      proUntil: 'Pro hasta',
      pendingRowLabel: (a: string) => `Desde el ${a}`,
      pendingBannerAnnual: (a: string) => `Cambio programado: el ${a} pasas al plan anual. Hasta entonces, nada cambia.`,
      pendingBannerMonthly: (a: string) => `Cambio programado: el ${a} pasas al plan mensual. Hasta entonces, nada cambia.`,
      undoChange: 'Deshacer cambio',
      canceledBanner: (a: string) => `Tu suscripción no se renovará. Sigues siendo Pro hasta el ${a}.`,
      reactivate: 'Reactivar suscripción',
      grantedTitle: 'Pro · Acceso concedido',
      grantedPrice: 'Sin cargo',
      grantedBanner: 'El equipo de Bible Planner te dio este acceso Pro. Como no hay cargo, no hay plan que cambiar ni suscripción que cancelar.',
      since: 'Desde',
      validUntil: 'Válido hasta',
      validity: 'Vigencia',
      noEndDate: 'Sin fecha de finalización',
      websiteBanner: 'Te suscribiste en el sitio web. Cambiar de plan y cancelar se hacen en el portal del suscriptor.',
      manageOnWebsite: 'Gestionar en el sitio web',
      googlePlayBanner: 'Te suscribiste en Google Play. Para cambiar de plan o cancelar, usa Google Play, que también se abre en la web.',
      openGooglePlay: 'Abrir Google Play',
      appStoreOtherAppBanner: 'Te suscribiste en la App Store desde la otra app de Bible Planner. Aparece en tus suscripciones de Apple.',
      appStoreElsewhereBanner: 'Te suscribiste en la App Store. Para cambiar de plan o cancelar, usa un dispositivo Apple con la misma cuenta.',
      appleSubscriptions: 'Abrir suscripciones de Apple',
      offlineBanner: 'Sin conexión. Cambiar de plan y cancelar necesitan internet.',
      changePlan: 'Cambiar de plan',
      annualPlan: 'Plan anual',
      monthlyPlan: 'Plan mensual',
      savePercent: (a: number) => `AHORRA ${String(a)}%`,
      switchToAnnual: 'Cambiar al anual',
      switchToMonthly: 'Cambiar al mensual',
      noteChargedTodayDaysAdded: 'Se aplica al instante. Google Play cobra el plan anual hoy y suma a tu año los días que le quedan al plan mensual.',
      noteChargedTodayRestRefunded: 'Se aplica al instante. La App Store cobra el plan anual hoy y te devuelve la parte del mes que no usaste.',
      noteAtNextRenewal: (a: string) => `Empieza en tu próxima renovación, el ${a}. Hoy no se cobra nada.`,
      noteSwitchedNowBilledAtRenewal: (a: string) => `Se aplica al instante. Hoy no se cobra nada: el precio mensual se cobra desde tu próxima renovación, el ${a}.`,
      notePortal: 'Abre el portal del suscriptor, donde se hace el cambio.',
      manageSection: 'Gestionar',
      cancelSubscription: 'Cancelar suscripción',
      billedByGooglePlay: 'Cobrado por Google Play.',
      billedByAppStore: 'Cobrado por la App Store.',
      billedByWebsite: 'Cobrado por el sitio web.',
      freeKicker: 'PLAN GRATUITO',
      freeTitle: 'Hazte Pro',
      freeSubtitle: 'Profundiza tu estudio sin límites.',
      perkDayStudy: 'Estudio del día ilimitado',
      perkChat: 'Chat con IA ilimitado',
      perkListening: 'Escuchar capítulos sin límite',
      perkAdFree: 'Sin anuncios',
      seePro: 'Conocer Pro',
      confirmSwitchAnnualTitle: '¿Cambiar al plan anual?',
      confirmSwitchMonthlyTitle: '¿Cambiar al plan mensual?',
      now: 'Ahora',
      newPlan: 'Plan nuevo',
      confirmBodyChargedTodayDaysAdded: 'El plan anual empieza ahora. Google Play cobra su precio completo hoy, y los días que le quedan al plan mensual se suman a tu año, para que no los pagues dos veces.',
      confirmBodyChargedTodayRestRefunded: 'El plan anual empieza ahora. La App Store cobra su precio hoy y te devuelve la parte de este mes que no usaste.',
      confirmBodyAtNextRenewal: (a: string) => `El plan mensual empieza en tu próxima renovación, el ${a}. Hoy no se cobra nada y mantienes todo hasta entonces.`,
      confirmBodySwitchedNowBilledAtRenewal: (a: string) => `Pasas al plan mensual ahora y sigues siendo Pro sin interrupción. Hoy no se cobra nada: Google Play cobra el precio mensual desde tu próxima renovación, el ${a}.`,
      confirmBodyPortal: 'El cambio se hace en el portal del suscriptor, en una pestaña nueva.',
      confirmChange: 'Confirmar cambio',
      openPortal: 'Abrir portal',
      notNow: 'Ahora no',
      cancelTitle: '¿Cancelar la suscripción?',
      cancelBody: (a: string) => `Sigues siendo Pro hasta el ${a}. Después, pierdes:`,
      cancelKept: 'Tus notas, destacados y progreso siguen guardados.',
      keepPro: 'Mantener Pro',
      cancelOnGooglePlay: 'Cancelar en Google Play',
      cancelOnAppStore: 'Cancelar en la App Store',
      cancelInPortal: 'Cancelar en el portal',
      cancelNoteGooglePlay: 'Google Play abre la página de tu suscripción para que termines.',
      cancelNoteAppStore: 'La App Store se abre aquí mismo para que termines.',
      cancelNotePortal: 'El portal del suscriptor se abre en una pestaña nueva.',
      messageChargedToday: '¡Listo! Ahora estás en el plan anual. El cobro se hizo hoy.',
      messageBilledFromRenewal: (a: string) => `¡Listo! Ahora estás en el plan mensual, con el primer cobro el ${a}.`,
      messageStartsAtRenewal: (a: string) => `¡Listo! El plan mensual empieza en tu próxima renovación, el ${a}.`,
      messageSwitchedMonthly: '¡Listo! Ahora estás en el plan mensual.',
      messageUndoneAnnual: 'Cambio deshecho. Sigues en el plan anual.',
      messageUndoneMonthly: 'Cambio deshecho. Sigues en el plan mensual.',
      messageFailed: 'No se pudo cambiar el plan. Inténtalo de nuevo.',
    },
    annotations: {
      title: 'Anotaciones',
      search: 'Buscar',
      searchPlaceholder: 'Buscar versículo, libro o nota',
      clearSearch: 'Borrar búsqueda',
      itemCount: plural('es', (n) => `${String(n)} elemento`, (n) => `${String(n)} elementos`),
      types: { all: 'Todos', highlights: 'Destacados', saved: 'Guardados', notes: 'Notas' },
      filterBook: 'Libro',
      allBooks: 'Todos los libros',
      filterDate: 'Fecha',
      periods: {
        any: 'Cualquier fecha',
        today: 'Hoy',
        last_7_days: 'Últimos 7 días',
        last_30_days: 'Últimos 30 días',
        custom: 'Personalizado',
      },
      highlightColorSection: 'Color del destacado',
      colorFilter: (color) => `Filtrar por ${color}`,
      colors: {
        teal: 'turquesa',
        green: 'verde',
        yellow: 'amarillo',
        pink: 'rosa',
        orange: 'naranja',
        purple: 'morado',
        custom: 'color personalizado',
      },
      clearFilters: 'Borrar',
      rangeStart: 'Fecha de inicio',
      rangeEnd: 'Fecha de finalización',
      apply: 'Aplicar',
      cancel: 'Cancelar',
      today: 'Hoy',
      yesterday: 'Ayer',
      openInChapter: 'Abrir en el capítulo',
      addNote: 'Añadir nota',
      editNote: 'Editar nota',
      share: 'Compartir',
      remove: 'Quitar',
      moreOptions: 'Más opciones',
      emptyTitle: 'Nada marcado todavía',
      emptyBody: 'Mientras lees, toca un versículo para destacarlo, guardarlo o anotarlo. Todo aparece aquí.',
      noResultsTitle: 'Ningún elemento coincide con estos filtros',
      noResultsQuery: (query) => `Sin resultados para “${query}”`,
      noResultsQueryHint: 'Buscamos en la referencia, el texto del versículo y las notas.',
      noResultsFiltersHint: 'Prueba a ampliar el período o cambiar el tipo.',
      noResultsClear: 'Borrar filtros',
      removeTitle: (passage) => `¿Quitar ${passage}?`,
      removeBody: 'Todo lo que marcaste en este pasaje se quitará. El texto sigue disponible en la lectura.',
      removed: 'Quitado de tus anotaciones',
      ok: 'OK',
      otherVersionsEmptyTitle: 'Nada marcado en esta versión',
      otherVersionsEmptyBody: 'Tus marcas quedan en la versión de la Biblia en la que las hiciste.',
      useVersion: (version) => `Usar ${version}`,
      otherVersionCount: (count, version) =>
        plural('es', (n) => `${String(n)} marca en ${version}`, (n) => `${String(n)} marcas en ${version}`)(count),
    },
    verseSelection: {
      reference: (book, chapter, verses) => `${book} ${String(chapter)}:${verses}`,
      close: 'Cerrar',
      phraseSelected: 'Fragmento seleccionado',
      wholeVerse: 'Versículo completo',
      palette: 'Color del destacado',
      saveVerses: 'Guardar',
      savedVerses: 'Guardado',
      addNote: 'Nota',
      viewNote: 'Ver nota',
      share: 'Compartir',
      copy: 'Copiar',
      copied: 'Copiado al portapapeles',
      proOnly: 'Solo en Pro',
      colors: {
        teal: 'Turquesa',
        green: 'Verde',
        yellow: 'Amarillo',
        pink: 'Rosa',
        orange: 'Naranja',
        purple: 'Morado',
      },
      customColorNumber: (number) => `Color personalizado ${String(number)}`,
      addCustomColor: 'Añadir color personalizado',
      customColorHint: 'Haz clic derecho o mantén pulsado un color personalizado para quitarlo de la paleta',
      removeCustomColor: 'Quitar de la paleta',
      hue: 'Tono',
      saturationBrightness: 'Saturación y brillo',
      saturation: 'Saturación',
      brightness: 'Brillo',
      colorCode: 'Código del color (hex o RGB)',
      colorCodeErrors: { not_a_code: 'Escribe un código como #3A7BD5', rgb_out_of_range: 'Cada valor va de 0 a 255' },
      cancel: 'Cancelar',
      applyColor: 'Aplicar color',
    },
    deleteHighlightColor: {
      title: '¿Eliminar este color?',
      message: 'Puedes quitar el color de la paleta y mantener los resaltados ya hechos con él, o eliminarlo todo.',
      keepHighlights: 'Eliminar color y mantener resaltados',
      deleteAll: 'Eliminar color y resaltados',
      cancel: 'Cancelar',
      removedKept: 'Color quitado de la paleta. Resaltados mantenidos',
      removed: 'Color personalizado eliminado',
    },
    verseNote: {
      title: 'Nota',
      editTitle: 'Editar nota',
      phraseReference: (passage) => `${passage} · fragmento`,
      delete: 'Eliminar nota',
      deleteTitle: (passage) => `¿Eliminar la nota de ${passage}?`,
      deleteBody: 'El texto de esta nota se eliminará. Los versículos siguen disponibles en la lectura.',
      deleteBodyWithHandwriting:
        'El texto y lo escrito a mano en esta nota se eliminarán. Los versículos siguen disponibles en la lectura.',
      deleteConfirm: 'Eliminar',
      cancel: 'Cancelar',
      save: 'Guardar',
      placeholder: 'Escribe tu reflexión, oración u observación sobre este pasaje…',
      text: 'Texto',
    },
    noteDrawing: {
      handwritten: 'Escrito a mano',
      readOnlyHint:
        'Escrito a mano en otro dispositivo. En este navegador puedes verlo y borrarlo; para escribir, usa el teclado.',
      notDownloaded:
        'Escrito a mano en otro dispositivo, pero aún no llegó a este navegador. Aparecerá aquí cuando haya internet y tu cuenta esté conectada.',
      unsupported: 'Escrito a mano en una versión más nueva de Bible Planner. Recarga la página para verlo.',
      clear: 'Borrar lo escrito',
      clearTitle: '¿Borrar lo que se escribió?',
      clearBody: 'Los trazos de esta nota se borran. El texto escrito con el teclado se conserva.',
      clearConfirm: 'Borrar',
      cancel: 'Cancelar',
      margin: 'Margen · solo lectura',
      marginVerses: (verses) => `v. ${verses}`,
    },
    addNotesFreeWarning: {
      title: 'Actualizar a Pro',
      dayMessage: (limit) =>
        `Los usuarios gratuitos pueden agregar notas hasta ${String(limit)} días. Suscríbete a Pro para agregar notas ilimitadas.`,
      verseMessage: (limit) =>
        `Los usuarios gratuitos pueden agregar hasta ${String(limit)} notas en versículos. Suscríbete a Pro para agregar notas ilimitadas.`,
      seePlans: 'Ver Planes',
      cancel: 'Cancelar',
    },
    listOptions: {
      sort: 'Ordenar',
      sortBy: 'Ordenar por',
      sortOptions: {
        alphabetical_ascending: 'Alfabética (A-Z)',
        alphabetical_descending: 'Alfabética (Z-A)',
      },
      filter: 'Filtrar',
      searchShowingBefore: 'Mostrando ',
      searchShowingAfter: (typed) => ` · escribiste “${typed}”`,
      searchDidYouMean: 'Quizás quisiste decir:',
    },
    episodes: {
      filterOptions: {
        old_testament: 'Antiguo Testamento',
        new_testament: 'Nuevo Testamento',
        not_started: 'Sin empezar',
        in_progress: 'En curso',
        completed: 'Completadas',
        downloaded: 'Descargadas',
      },
      filterTestament: 'Testamento',
      filterProgress: 'Progreso',
      filterDownloads: 'Descargas',
      search: 'Buscar serie…',
      clearSearch: 'Borrar búsqueda',
      continueListening: 'Sigue escuchando',
      startHere: 'Empieza por aquí',
      forYourReading: (book) => `Para tu lectura de ${book}`,
      upNext: 'A continuación',
      listenAgainTitle: 'Vuelve a escuchar',
      about: 'Cada libro de la Biblia en una serie de episodios, con su historia y su contexto.',
      aboutFree: 'Las introducciones son gratis.',
      startFree: (minutes) => `Empezar · Gratis · ${String(minutes)} min`,
      continueBook: (book) => `Continúa ${book}`,
      freeIntroduction: 'Introducción gratis',
      pro: 'Pro',
      partIntroduction: 'Introducción',
      partRange: (first, last) => `Episodios ${String(first)}–${String(last)}`,
      durationMinutes: (minutes) => `${String(minutes)} min`,
      chaptersRange: (first, last) => `Capítulos ${String(first)}–${String(last)}`,
      chapter: (chapter) => `Capítulo ${String(chapter)}`,
      episodeNumber: introducedBy('Introducción', (episode) => `Ep. ${String(episode)}`),
      statePro: 'Episodio Pro',
      stateListened: 'Completado',
      statePlaying: 'Reproduciendo',
      statePaused: 'En pausa',
      emptySearch: 'No se encontró ninguna serie',
      searchEpisodes: 'Episodios',
      voiceHint: 'Di un libro o un capítulo, como “Génesis 3”.',
      failed: 'No se pudieron cargar los episodios. Inténtalo de nuevo.',
      appCheckFailed:
        'No se pudo verificar esta copia de la app, así que los episodios no pueden cargarse. Actualiza la app e inténtalo de nuevo.',
      partialFailed: 'Algunas series no se pudieron cargar.',
      retry: 'Reintentar',
      back: 'Volver',
      close: 'Cerrar',
      notPublished: 'Esta serie aún no está disponible.',
      episodesCount: plural(
        'es',
        (n) => `${String(n)} episodio`,
        (n) => `${String(n)} episodios`,
      ),
      continueEpisode: introducedBy('Continuar · Introducción', (episode) => `Continuar · Ep. ${String(episode)}`),
      startEpisode: introducedBy('Empezar · Introducción', (episode) => `Empezar · Ep. ${String(episode)}`),
      listenAgain: 'Escuchar de nuevo',
      progress: (listened, total, percent) =>
        `${String(listened)} / ${String(total)} completados · ${String(percent)}%`,
      playbackFailed: 'No se pudo reproducir este episodio.',
      moreOptions: 'Más opciones',
      markListened: 'Marcar como completado',
      markNotListened: 'Marcar como no completado',
      comingSoon: 'Próximamente',
      comingSoonBody: 'Los episodios de este libro están en camino.',
      seriesCompleted: 'Serie completada',
      seriesCompletedTitle: (book) => `¡Terminaste ${book}!`,
      seriesCompletedMessage: plural(
        'es',
        () => 'Escuchaste el episodio de la serie hasta el final.',
        (n) => `Escuchaste los ${String(n)} episodios de la serie hasta el final.`,
      ),
      seriesCompletedOk: 'Amén',
    },
    episodeLink: {
      continueInApp: 'Continúa en la app',
      open: 'Abrir',
      proEpisode: (episode) => `Episodio ${String(episode)} · Pro`,
      learnPro: 'Conocer Pro',
      listenIntro: 'Escuchar la introducción',
      unavailableTitle: 'Este episodio no está disponible',
      unavailableMessage: 'Puede que el enlace esté incompleto o que el episodio aún no se haya publicado.',
      seeEpisodes: 'Ver episodios',
    },
    episodeMiniPlayer: {
      nowPlaying: 'Episodio en reproducción',
      position: 'Posición',
      openPlayer: 'Abrir el reproductor del episodio',
      play: 'Reproducir',
      pause: 'Pausar',
      retry: 'Intentar de nuevo',
      listenAgain: 'Escuchar de nuevo',
      stop: 'Detener episodio',
      show: 'Mostrar el minirreproductor',
    },
    episodePlayer: {
      title: introducedInBookBy('Introducción', (episode) => `Episodio ${String(episode)}`),
      episode: introducedBy('Introducción', (episode) => `Episodio ${String(episode)}`),
      episodeOf: (episode, count) =>
        introducedBy('Introducción', (number) => `Episodio ${String(number)} de ${String(count)}`)(episode),
      chapter: (book, chapter) => `${book} ${String(chapter)}`,
      chapters: (book, first, last) => `${book} ${String(first)}–${String(last)}`,
      position: 'Posición',
      positionValue: (elapsed, remaining) => `${elapsed}, quedan ${remaining}`,
      play: 'Reproducir',
      pause: 'Pausar',
      skipBackward: 'Retroceder 10 segundos',
      skipForward: 'Avanzar 10 segundos',
      speed: 'Velocidad',
      speedValue: (speed) => `${speed}×`,
      speedSlower: 'Más lento',
      speedFaster: 'Más rápido',
      speedNormal: 'Normal',
      speedNormalValue: (speed) => `${speed}×, normal`,
      subtitles: 'Subtítulos',
      showSubtitles: 'Mostrar subtítulos',
      showSpeaker: 'Mostrar quién habla',
      showSpeakerDescription: 'Pone el nombre de quien habla antes de cada subtítulo.',
      audioLanguage: 'Idioma del audio',
      audioLanguageDescription: 'Al cambiar, el episodio sigue en la misma frase.',
      sleepTimer: 'Temporizador',
      sleepTimerOptions: {
        off: 'Desactivado',
        fifteen_minutes: '15 minutos',
        thirty_minutes: '30 minutos',
        end_of_chapter: 'Fin del episodio',
      },
      sleepTimerRemaining: (time) => `Quedan ${time}`,
      speaking: (name) => `${name} habla`,
      subtitleSpeaker: (name) => `${name}:`,
      quote: (text) => `“${text}”`,
      openReference: (reference) => `Abrir ${reference} en el lector`,
      loading: 'Cargando episodio…',
      offlineTitle: 'Sin conexión',
      offlineBody: 'Conéctate a internet para escuchar este episodio.',
      failedTitle: 'No se pudo cargar el episodio',
      failedBody: 'Inténtalo de nuevo en un momento.',
      stopped: 'Este episodio no se está reproduciendo ahora.',
      retry: 'Intentar de nuevo',
      finished: 'Episodio terminado',
      nextCountdown: (episode, seconds) => `Episodio ${String(episode)} · empieza en ${String(seconds)} s`,
      nextPro: (episode) => `Episodio ${String(episode)} · Pro`,
      nextTitle: (title) => `Siguiente: ${title}`,
      listenNow: 'Escuchar ahora',
      listenAgain: 'Escuchar de nuevo',
      cancel: 'Cancelar',
      seePro: 'Conocer Pro',
      transcript: 'Transcripción',
      like: 'Me gusta',
      dislike: 'No me gusta',
      transcriptHint: 'Selecciona una frase para ir a ella',
      fullScreen: 'Pantalla completa',
      exitFullScreen: 'Salir de pantalla completa',
      theaterMode: 'Modo cine',
      exitTheaterMode: 'Vista predeterminada',
      mute: 'Silenciar',
      unmute: 'Activar sonido',
      volume: 'Volumen',
      backToSettings: 'Volver a los ajustes',
      minimize: 'Minimizar reproductor',
      settings: 'Ajustes del reproductor',
      subtitlesOn: 'Subtítulos: activados',
      subtitlesOff: 'Subtítulos: desactivados',
      hideSubtitles: 'Ocultar subtítulos',
      audioOnly: 'Solo audio',
      autoplay: 'Reproducción automática',
      autoplayOn: 'Reproducción automática activada',
      autoplayOff: 'Reproducción automática desactivada',
      previousEpisode: 'Episodio anterior',
      nextEpisode: 'Episodio siguiente',
      episodes: 'Episodios',
      episodesOf: (book) => `Episodios de ${book}`,
      finishedCount: (finished, total) => `${String(finished)} / ${String(total)} completados`,
      openTranscript: 'Abrir transcripción',
      closeTranscript: 'Cerrar transcripción',
      parts: 'En este episodio',
      partCurrent: 'Reproduciendo ahora',
      shortcuts: 'Atajos de teclado',
      shortcutsHint: 'Elige una tecla para cambiarla.',
      shortcutEdit: {
        change: (shortcut, key) => `Cambiar ${shortcut}: ${key}`,
        pressKey: 'Presiona una tecla',
        noKey: 'Sin tecla',
        unsupported: 'Usa una sola tecla, sola o con Shift.',
        reserved: (key) => `La tecla ${key} no se puede usar para otra acción.`,
        conflict: (key, shortcut) => `La tecla ${key} ya se usa en “${shortcut}”.`,
        replace: 'Reemplazar',
        restore: 'Restaurar teclas predeterminadas',
      },
      shortcutsVolumeNote: '↑ y ↓ cambian el volumen después de un clic en el video. Fuera de él, desplazan la página.',
      shortcutGroups: {
        playback: 'Reproducción',
        picture_and_sound: 'Imagen y sonido',
      },
      shortcutNames: {
        play_pause: 'Reproducir o pausar',
        skip_backward_short: 'Retroceder 5 segundos',
        skip_forward_short: 'Avanzar 5 segundos',
        skip_backward: 'Retroceder 10 segundos',
        skip_forward: 'Avanzar 10 segundos',
        seek_to_start: 'Ir al inicio',
        seek_to_end: 'Ir al final',
        seek_to_percent: 'Ir a un punto del episodio (0–90%)',
        slower: 'Más lento',
        faster: 'Más rápido',
        previous_episode: 'Episodio anterior',
        next_episode: 'Episodio siguiente',
        full_screen: 'Pantalla completa',
        theater_mode: 'Modo cine',
        minimize: 'Minimizar reproductor',
        subtitles: 'Subtítulos',
        transcript: 'Transcripción',
        mute: 'Silenciar',
        volume_up: 'Subir el volumen',
        volume_down: 'Bajar el volumen',
        shortcuts_list: 'Atajos de teclado',
      },
      keyOr: 'o',
      keyNames: {
        space: 'Espacio',
        left: 'Flecha izquierda',
        right: 'Flecha derecha',
        up: 'Flecha arriba',
        down: 'Flecha abajo',
        digits: '0 a 9',
      },
      controlsShortcuts: 'Reproductor',
      episodeActions: 'Episodio',
      linkActions: 'Enlace',
      share: 'Compartir',
      shareEpisode: 'Compartir episodio',
      episodeLink: 'Enlace del episodio',
      copy: 'Copiar',
      copied: 'Copiado',
      shareVia: 'Compartir por…',
      startAt: (time) => `Empezar en ${time}`,
      copyLink: 'Copiar enlace del episodio',
      copyLinkAt: (time) => `Copiar enlace en este momento (${time})`,
      linkCopied: 'Enlace copiado',
      linkCopyFailed: 'No se pudo copiar el enlace',
    },
    bookDetails: {
      back: 'Volver',
      close: 'Cerrar',
      favorite: 'Favorito',
      readingProgress: 'Progreso de Lectura',
      readCount: (read, total) => `${String(read)} / ${String(total)} leídos`,
      coverReadCount: (read, total) =>
        plural(
          'es',
          (n) => `${String(n)} de ${String(total)} leído`,
          (n) => `${String(n)} de ${String(total)} leídos`,
        )(read),
      synopsis: 'Sinopsis',
      showMore: 'Ver Más',
      showLess: 'Ver Menos',
      chapters: 'Capítulos',
      markAllAsRead: 'Marcar Todos como Leídos',
      markAllAsUnread: 'Marcar Todos como No Leídos',
      unmarkAllTitle: '¿Marcar todos como no leídos?',
      unmarkAllMessage: (chapters, book) =>
        plural(
          'es',
          () => `El capítulo de ${book} vuelve a quedar como no leído.`,
          (n) => `Los ${String(n)} capítulos de ${book} vuelven a quedar como no leídos.`,
        )(chapters),
      unmarkAllCancel: 'Cancelar',
      unmarkAllConfirm: 'Desmarcar',
      chapterRead: 'Leído',
      chapterUnread: 'No leído',
      episodesSeries: plural(
        'es',
        (n) => `Serie · ${String(n)} episodio`,
        (n) => `Serie · ${String(n)} episodios`,
      ),
    },
    cover: {
      passages: (first, second, third) => {
        if (second === undefined) return `Inspirada en ${first}`
        if (third === undefined) return `Inspirada en ${first} y ${second}`
        return `Inspirada en ${first}, ${second} y ${third}`
      },
      replayFinale: 'Ver otra vez el final de la portada',
    },
    bookFinale: {
      title: (book) => `Terminaste ${book}`,
      continue: 'Continuar',
    },
    dayReadingComplete: {
      ok: 'OK',
      kickerToday: 'LECTURA DE HOY COMPLETADA',
      kickerOtherDay: (day) => `LECTURA DE ${day} COMPLETADA`,
      titleOnTime: (reading) => `Terminaste ${reading}`,
      titleOverdue: (day) => `Pusiste al día el ${day}`,
      titleEarly: (day) => `Te adelantaste hasta el ${day}`,
      bodyOnTime: plural(
        'es',
        () =>
          'Este era el último capítulo programado para hoy. El estudio del día reúne el pasaje en un solo lugar — es diferente del estudio de este capítulo.',
        (n) =>
          `Este era el último capítulo programado para hoy. El estudio del día reúne los ${String(n)} pasajes en un solo lugar — es diferente del estudio de este capítulo.`,
      ),
      bodyOverdue: (count, day) =>
        plural(
          'es',
          () =>
            `Este era el último capítulo programado para el ${day}, una lectura atrasada. El estudio de ese día reúne el pasaje en un solo lugar — es diferente del estudio de este capítulo.`,
          (n) =>
            `Este era el último capítulo programado para el ${day}, una lectura atrasada. El estudio de ese día reúne los ${String(n)} pasajes en un solo lugar — es diferente del estudio de este capítulo.`,
        )(count),
      bodyEarly: (count, day) =>
        plural(
          'es',
          () =>
            `Este era el último capítulo programado para el ${day}, una lectura adelantada. El estudio de ese día reúne el pasaje en un solo lugar — es diferente del estudio de este capítulo.`,
          (n) =>
            `Este era el último capítulo programado para el ${day}, una lectura adelantada. El estudio de ese día reúne los ${String(n)} pasajes en un solo lugar — es diferente del estudio de este capítulo.`,
        )(count),
      cardTitleToday: 'Estudio del día',
      cardTitleOtherDay: (day) => `Estudio del ${day}`,
      cardSubtitle: (reading, count) =>
        plural(
          'es',
          () => `${reading} · resumen, contexto y reflexión del capítulo`,
          (n) => `${reading} · resumen, contexto y reflexiones de los ${String(n)} capítulos`,
        )(count),
      ctaGenerateToday: 'Generar Estudio del Día',
      ctaGenerateOtherDay: 'Generar Estudio de Ese Día',
      ctaViewToday: 'Ver Estudio del Día',
      ctaViewOtherDay: 'Ver Estudio de Ese Día',
      ctaSubscribe: 'Suscribirse a Pro',
      ctaUnlock: 'Desbloquear',
      quotaHint: (remaining, limit) =>
        plural(
          'es',
          (n) => `${String(n)} de ${String(limit)} análisis gratis restante · generar usa 1`,
          (n) => `${String(n)} de ${String(limit)} análisis gratis restantes · generar usa 1`,
        )(remaining),
      quotaExhausted: plural(
        'es',
        (n) => `Ya usaste tu ${String(n)} análisis gratis`,
        (n) => `Ya usaste tus ${String(n)} análisis gratis`,
      ),
      neverShow: 'No Mostrar de Nuevo',
      messages: {
        offline: 'Ahora mismo no tienes conexión, así que no es posible generar el estudio.',
        never_show_confirmation: 'Ya no verás esta sugerencia. Puedes reactivarla en Perfil › Preferencias.',
      },
    },
    pendingBibleUpdates: {
      updateAvailable: 'Actualización disponible',
      updatesAvailable: 'Actualizaciones disponibles',
      description: 'Nuevas revisiones para versiones que descargaste. Elige cuáles actualizar.',
      update: 'Actualizar',
      updateCount: (count) => `Actualizar (${String(count)})`,
      cancel: 'Cancelar',
    },
    deleteVersion: {
      title: 'Eliminar Versión de la Biblia',
      message: '¿Estás seguro de que deseas eliminar esta versión descargada?',
      confirm: 'Eliminar',
      cancel: 'Cancelar',
    },
    connectWatch: {
      title: 'Conectar reloj',
      description: 'Escribe el código que aparece en el reloj.',
      codeLabel: 'Código del reloj',
      connect: 'Conectar',
      connecting: 'Conectando',
      connected: (deviceName) => `${deviceName} conectado a tu cuenta`,
      problems: {
        invalid_code: 'Código incorrecto o vencido. Revisa el código en el reloj.',
        too_many_attempts: 'Demasiados intentos. Espera unos minutos e inténtalo de nuevo.',
        account_without_email: 'Tu cuenta no tiene correo, así que no se puede conectar a un reloj.',
        failed: 'No se pudo conectar el reloj. Inténtalo de nuevo.',
        offline: 'Sin internet. Conéctate para continuar.',
      },
    },
    mobileApp: {
      calloutTitle: 'Llévalo en tu teléfono',
      calloutSubtitle: 'Android y iPhone',
      calloutDismiss: 'Descartar',
      title: 'Descarga la app en tu teléfono',
      description: 'Tu plan, tus notas y tus resaltados te acompañan al iniciar sesión.',
      qrDescription: 'Código QR para descargar Planner Bíblico',
      qrInstruction: 'Apunta la cámara de tu teléfono al código para abrir la tienda.',
      appStore: 'App Store',
      playStore: 'Google Play',
    },
    donation: {
      title: 'Apoya este proyecto',
      description:
        'Tu apoyo ayuda a mantener los servidores funcionando y a difundir la palabra. Toda contribución ayuda.',
      sections: {
        bitcoin: { title: 'Bitcoin', description: 'On-chain y Lightning' },
        usdt: { title: 'USDT', description: 'ERC20 / TRC20' },
        pix: { title: 'Pix brasileño', description: 'Clave Aleatoria y Código QR' },
        github: { title: 'GitHub Sponsors', description: 'Mensual o pago único' },
      },
      types: {
        btc_onchain: 'On-chain',
        btc_lightning: 'Lightning Network',
        usdt_erc20: 'ERC20',
        usdt_trc20: 'TRC20',
        pix: 'Clave Aleatoria',
      },
      addressCopied: 'Dirección copiada',
      copyHint: 'Copia la dirección',
      pixQrCode: 'Código QR',
      pixQrTitle: 'Código QR PIX',
      pixQrDescription: 'Código QR PIX',
      pixQrInstruction: 'Escanea este código QR con tu aplicación bancaria',
      share: 'Compartir',
    },
    study: {
      chapterTitle: 'Estudio con IA',
      chapterHeroTitle: 'Estudio del capítulo',
      chapterHints: {
        generate: 'Generar usa 1 análisis gratis',
        generate_pro: 'Genera una visión general de este capítulo',
        view: 'Genera una visión general de este capítulo',
      },
      dayTitle: 'Estudio del día',
      dayHints: {
        generate: 'Generar usa 1 análisis gratis',
        generate_pro: 'Genera una visión general de los pasajes de este día',
        view: 'Resumen de los pasajes de este día',
      },
      buttons: { generate: 'Generar', view: 'Ver', unlock: 'Desbloquear', subscribe: 'Suscribirse' },
      quotaFree: (count) => `${String(count)} gratis`,
      proBadge: 'PRO',
      generated: 'Generado',
      exhaustedSubtitle: (count) => `Has usado tus ${String(count)} análisis gratis`,
      generatingTitle: 'Preparando tu estudio',
      chapterGeneratingSubtitle: (chapter) =>
        `La IA está leyendo ${chapter}. Esto puede tardar hasta 1 minuto — puedes cerrar y volver cuando quieras.`,
      chapterPhases: {
        reading: (chapter) => `Leyendo ${chapter}`,
        summary: 'Resumiendo el capítulo',
        context: 'Reuniendo contexto y personajes',
        questions: 'Preparando preguntas de reflexión',
      },
      dayGeneratingSubtitle:
        'La IA está leyendo los pasajes de hoy. Esto puede tardar hasta 1 minuto — puedes cerrar y volver cuando quieras.',
      dayPhases: [
        'Leyendo los pasajes de hoy',
        'Resumiendo cada capítulo',
        'Reuniendo el contexto histórico',
        'Planteando preguntas comunes',
      ],
      errorTitle: 'La generación falló',
      errorGeneric: 'No se pudo cargar el estudio. Inténtalo de nuevo.',
      retry: 'Intentar de nuevo',
      sections: {
        summary: 'RESUMEN',
        context: 'CONTEXTO',
        outline: 'ESTRUCTURA',
        peopleAndPlaces: 'PERSONAJES Y LUGARES',
        keyVerse: (reference) => `VERSÍCULO CLAVE · ${reference}`,
        crossReferences: 'REFERENCIAS CRUZADAS',
        reflection: 'PARA REFLEXIONAR',
      },
      keyVerseCaption: (reference, note) => `${reference} · ${note}`,
      share: 'Compartir',
      chat: 'Conversar',
      disclaimer: 'Contenido generado por IA para apoyar la comprensión. No sustituye la lectura del texto completo.',
      showMore: 'Ver más',
      showLess: 'Ver menos',
      tabs: { summary: 'Resumen', context: 'Contexto', questions: 'Preguntas' },
      byChapter: 'POR CAPÍTULO',
      takeaways: 'En resumen',
      contextTitle: 'Contexto histórico',
      questionsTitle: 'Preguntas comunes',
      chatEntryTitle: 'Pregunta sobre esta lectura',
      chatEntryPlaceholder: (passage) => `Pregunta cualquier cosa sobre ${passage}…`,
      chatEntryHint: 'El chat ya conoce el contexto de hoy',
      limitReached: 'Ya usaste todos tus análisis gratis.',
      offline: 'No tienes conexión a internet en este momento, por eso no es posible generar el estudio.',
      waitForGenerations: plural(
        'es',
        () => 'Espera a que termine el análisis en curso antes de generar uno nuevo.',
        (n) => `Espera a que terminen los ${String(n)} análisis en curso antes de generar uno nuevo.`,
      ),
      ok: 'Aceptar',
    },
    chat: {
      title: 'Asistente',
      newShort: 'Nueva',
      newConversation: 'Nueva conversación',
      conversations: 'Conversaciones',
      conversationOptions: 'Opciones de la conversación',
      contextLoaded: (label) => `Conversación con el contexto de ${label} cargado`,
      contextEmpty: 'Pregunta sobre cualquier lectura de tu plan o sobre la Biblia',
      contextChip: (label) => `Contexto de ${label}`,
      welcomeWithContext: (label) =>
        `¡Hola! Puedo ayudarte a entender la lectura de hoy (${label}). Pregunta lo que quieras o toca una sugerencia.`,
      welcomeGeneric:
        '¡Hola! Soy tu asistente de estudios. Puedo ayudarte con lo que ya leíste en tu plan o con cualquier otra duda sobre la Biblia. ¿De qué quieres conversar?',
      thinking: 'Pensando…',
      suggestionsLabel: 'SUGERENCIAS',
      suggestionBar: (count) => (count === 1 ? 'Sugerencia' : `Sugerencias (${String(count)})`),
      collapse: 'Colapsar',
      expand: 'Expandir',
      inputPlaceholderWithContext: (label) => `Pregunta sobre ${label}…`,
      inputPlaceholderGeneric: 'Pregunta sobre tus lecturas…',
      send: 'Enviar',
      failedTitle: 'La respuesta no llegó',
      failedMessage: 'Algo salió mal. Inténtalo de nuevo.',
      retry: 'Intentar de nuevo',
      rateLimitTitle: 'Espera un momento',
      rateLimitMessage:
        'Enviaste muchas preguntas seguidas. Esto ayuda a mantener el servicio estable — en instantes podrás continuar.',
      rateLimitCountdown: (seconds) => `Disponible en ${String(seconds)}s`,
      cooldownInput: (seconds) => `Espera ${String(seconds)}s para enviar de nuevo`,
      lockedInput: 'Suscríbete para seguir preguntando',
      freeQuestionsLeft: plural(
        'es',
        (n) => `${String(n)} pregunta gratis restante`,
        (n) => `${String(n)} preguntas gratis restantes`,
      ),
      searchConversations: 'Buscar conversaciones',
      clearSearch: 'Borrar búsqueda',
      close: 'Cerrar',
      noConversationsFound: 'No se encontraron conversaciones',
      noConversationsTitle: 'Aún no hay conversaciones',
      noConversationsBody: 'Tus conversaciones con el asistente aparecen aquí. Empieza preguntando sobre la lectura de hoy.',
      rename: 'Renombrar',
      confirmRename: 'Confirmar',
      delete: 'Eliminar',
      deleteConfirmation: '¿Eliminar esta conversación?',
      cancel: 'Cancelar',
      today: 'Hoy',
      yesterday: 'Ayer',
      lastSevenDays: 'Últimos 7 días',
      monthYear: (month, year) => `${month} de ${String(year)}`,
      activeNow: 'Activo ahora',
      minutesAgo: plural(
        'es',
        (n) => `Hace ${String(n)} min`,
        (n) => `Hace ${String(n)} min`,
      ),
      hoursAgo: plural(
        'es',
        (n) => `Hace ${String(n)} hora`,
        (n) => `Hace ${String(n)} horas`,
      ),
    },
    account: {
      ok: 'Aceptar',
      done: 'Listo',
      details: {
        title: 'Detalles de la cuenta',
        loginMethod: 'Método de inicio de sesión',
        loginMethods: { google: 'Google', apple: 'Apple', other: 'Correo' },
        lastLogin: 'Último inicio de sesión',
        createdAt: 'Cuenta creada el',
        unknown: '—',
        connectedDevices: 'Dispositivos conectados',
        devicesActive: plural('es', (n) => `${String(n)} activo`, (n) => `${String(n)} activos`),
        thisDevice: 'ESTE DISPOSITIVO',
        deviceOptions: 'Opciones del dispositivo',
        rename: 'Renombrar',
        signOut: 'Cerrar sesión',
        logout: 'Cerrar sesión de la cuenta',
        messages: {
          device_signed_out: 'Sesión cerrada en ese dispositivo',
          action_error: 'Algo salió mal. Inténtalo de nuevo.',
        },
      },
      relativeTime: {
        justNow: 'Activo ahora',
        minutesAgo: plural('es', (n) => `Hace ${String(n)} min`, (n) => `Hace ${String(n)} min`),
        hoursAgo: plural('es', (n) => `Hace ${String(n)} hora`, (n) => `Hace ${String(n)} horas`),
      },
      renameDevice: {
        title: 'Renombrar dispositivo',
        label: 'Nombre del dispositivo',
        save: 'Guardar',
        cancel: 'Cancelar',
        error: 'Algo salió mal. Inténtalo de nuevo.',
      },
      editProfile: { title: 'Editar perfil', changeName: 'Cambiar nombre', changeImage: 'Cambiar imagen' },
      editName: {
        title: 'Tu nombre',
        subtitle: 'Cómo quieres que te llamemos en la app.',
        placeholder: 'Escribe tu nombre',
        cancel: 'Cancelar',
        save: 'Guardar',
        updated: 'Nombre actualizado',
      },
      photo: {
        title: 'Foto de perfil',
        useProvider: 'Usar foto de tu cuenta de Google',
        remove: 'Quitar foto actual',
        shortProvider: 'Google',
        shortRemove: 'Quitar',
        close: 'Cerrar',
        gallery: 'Elegir de la galería',
        shortGallery: 'Galería',
        messages: {
          photo_synced: 'Foto sincronizada de tu cuenta de Google',
          photo_removed: 'Foto quitada',
          photo_updated: 'Foto de perfil actualizada',
          photo_unreadable: 'No se pudo leer ese archivo como imagen.',
          photo_too_large: 'Esa imagen es demasiado grande. Elige una de menos de 15 MB.',
        },
      },
      crop: {
        title: 'Ajustar foto',
        hint: 'Arrastra y usa el zoom para encuadrar',
        cancel: 'Cancelar',
        flipHorizontal: 'Horizontal',
        flipVertical: 'Vertical',
        rotate: 'Girar',
        close: 'Cerrar',
        zoom: 'Zoom',
      },
      logout: {
        title: 'Cerrar sesión',
        message: '¿Estás seguro de que deseas cerrar sesión?',
        confirm: 'Cerrar sesión',
        cancel: 'Cancelar',
        error: 'No se pudo cerrar sesión. Inténtalo de nuevo.',
        signOutAnyway: 'Cerrar sesión de todos modos',
        pendingChangesTitle: 'No se pudo cerrar sesión',
        pendingChangesMessage:
          'No pudimos sincronizar tus últimos cambios antes de cerrar sesión. Inténtalo de nuevo o mantén la sesión iniciada.',
        syncing: 'Sincronizando tu progreso…',
        endingSession: 'Cerrando sesión…',
        success: 'Cerraste sesión de forma segura',
      },
      deleteAccount: {
        title: '¿Eliminar tu cuenta?',
        message: 'Esta acción es permanente y no se puede deshacer. Se eliminarán:',
        removesProgress: 'Progreso, racha y planes de lectura',
        removesNotes: 'Destacados, notas y conversaciones con la IA',
        removesPreferences: 'Preferencias y datos sincronizados',
        subscriptionWarning: (store) =>
          `Tu suscripción Pro no se cancela automáticamente. Cancélala ${store} antes de eliminar la cuenta.`,
        stores: { play_store: 'en Google Play', app_store: 'en la App Store', web: 'en el sitio donde te suscribiste' },
        serversNote: 'Tus datos se eliminan permanentemente de nuestros servidores en el momento de la eliminación.',
        confirmationLabel: (keyword) => `Escribe ${keyword} para confirmar`,
        deletingData: 'Eliminando tus datos…',
        closing: 'Cerrando tu cuenta…',
        deleted: 'Cuenta eliminada',
        confirm: 'Eliminar cuenta',
        cancel: 'Cancelar',
        success: 'Cuenta eliminada. Te vamos a extrañar.',
        error: 'No pudimos eliminar tu cuenta. Inténtalo de nuevo.',
      },
      deleteProgress: {
        title: '¿Eliminar todo el progreso?',
        message: 'Se elimina de todos tus dispositivos y de la nube:',
        messageSignedOut: 'Se elimina de este dispositivo:',
        removesChapters: 'Capítulos leídos y racha de lectura',
        removesPlans: 'Planes en curso y completados',
        keepsAccount: 'Tu cuenta, suscripción y preferencias se mantienen',
        keepsPreferences: 'Tu suscripción y preferencias se mantienen',
        deleting: 'Eliminando tu progreso…',
        deleted: 'Progreso eliminado',
        cancel: 'Cancelar',
        confirm: 'Eliminar',
        error: 'Algo salió mal. Inténtalo de nuevo.',
      },
    },
    shareVerse: {
      title: 'Compartir',
      asText: 'Como texto',
      asTextDescription: 'Enviar el pasaje por el menú de compartir del sistema',
      asImage: 'Como imagen',
      asImageDescription: 'Tarjeta para Stories y estados de WhatsApp',
      imageTitle: 'Compartir como imagen',
      typography: 'Tipografía',
      background: 'Fondo',
      share: 'Compartir',
      appName: 'Bible Planner',
      addStreak: 'Añadir racha',
      removeStreak: 'Quitar racha',
      removeWatermark: 'Quitar marca',
      showWatermark: 'Mostrar marca',
      customColor: 'Color personalizado',
      backgrounds: {
        VIOLET: 'Violeta',
        MIDNIGHT: 'Medianoche',
        PARCHMENT: 'Pergamino',
        FOREST: 'Bosque',
        WINE: 'Vino',
        SUNSET: 'Atardecer',
        SKY: 'Cielo',
        GRAPHITE: 'Grafito',
      },
      hue: 'Tono',
      lightness: 'Luminosidad',
      download: 'Guardar imagen',
      imageSaved: 'Imagen guardada',
      imageSaveFailed: 'No se pudo guardar la imagen',
      textShareFailed: 'No se pudo compartir el texto',
      imageRenderFailed: 'No se pudo crear la imagen',
      photoLoadFailed: 'No se pudo abrir esta foto',
      proOnly: 'Solo en Pro',
      copied: 'Copiado al portapapeles',
      streakDays: plural(
        'es',
        (count) => `${String(count)} día seguido`,
        (count) => `${String(count)} días seguidos`,
      ),
      fonts: {
        LORA: 'Lora',
        PLAYFAIR: 'Playfair Display',
        DM_SERIF: 'DM Serif Display',
        GARAMOND: 'EB Garamond',
        CAVEAT: 'Caveat',
        MONTSERRAT: 'Montserrat',
      },
    },
  },
}

/**
 * Picks the first of the browser's languages the app has, matching on the language alone (pt-PT gets pt-BR, es-MX
 * gets es), and English otherwise.
 */
export function resolveLocale(languages: readonly string[]): Locale {
  for (const language of languages) {
    const base = language.toLowerCase().split('-')[0]
    const match = locales.find((locale) => locale.toLowerCase().split('-')[0] === base)
    if (match) return match
  }
  return 'en'
}

/** Whether a tag a presenter gives ("pt-BR") is one of the app's locales. */
export function isLocale(tag: string | null | undefined): tag is Locale {
  return tag != null && (locales as readonly string[]).includes(tag)
}

/** The release notes, from android/feature/release_notes' strings.xml, with android/designsystem's relative dates. */
export interface ReleaseNotesMessages {
  title: string
  openOnGithub: string
  /** By the ReleaseNotesTab key ReleaseNotesPresenter gives. */
  tabs: Record<ReleaseNotesTabKey, string>
  tagLatest: string
  tagUpcoming: string
  errorLoading: string
  relativeDate: {
    today: string
    yesterday: string
    tomorrow: string
    daysAgo: Plural
    lastWeek: string
    weeksAgo: Plural
    lastMonth: string
    monthsAgo: Plural
  }
}

export type ReleaseNotesTabKey = 'latest' | 'upcoming' | 'past_versions'

/** The Bible version sheet, from android/feature/bible_version's strings.xml; its language titles are languageNames. */
export interface BibleVersionMessages {
  title: string
  description: string
  /** Under the "Sync across devices" switch. */
  syncDescription: string
  download: string
  pause: string
  resume: string
  delete: string
  update: string
  downloaded: string
  downloadingProgress: (percent: string) => string
  pausedProgress: (percent: string) => string
  tapToDownload: string
  /** The row of the version picked on another device, which this one selects once it is downloaded. */
  waitingForDownload: string
  updateAvailable: string
  statusWithSize: (status: string, size: string) => string
  sizeProgress: (done: string, total: string) => string
  /** A size in megabytes with one decimal place, as the apps write it. */
  megabytes: (whole: number, tenth: number) => string
  loadError: string
  tryAgain: string
  back: string
  close: string
  search: string
  clearSearch: string
  filterDownloaded: string
  filterLanguage: string
  noResultsTitle: string
  noResultsQuery: (query: string) => string
  noResultsFilters: string
  clearFilters: string
}

/** The plan start date editor: its title is the Profile row's (profile_start_date), the buttons its strings.xml's. */
export interface EditPlanStartDateMessages {
  title: string
  ok: string
  cancel: string
}

/** The study suggestion sheet, from android/feature/study_suggestion's strings.xml; its sync row's title is preferences'. */
export interface StudySuggestionMessages {
  title: string
  scopeNote: string
  description: string
  toggleTitle: string
  toggleSubtitleOn: string
  toggleSubtitleOff: string
  howItAppears: string
  /** By the StudySuggestionMode key StudySuggestionPresenter gives. */
  modes: Record<'dialog' | 'banner', { title: string; description: string }>
  /** By the message key StudySuggestionPresenter gives. */
  messages: Record<'enabled' | 'disabled' | 'mode_blocked', string>
  syncDescription: string
  ok: string
}

/** The reader's appearance sheet, from android/feature/reader_appearance's strings.xml. */
export interface ReaderAppearanceMessages {
  title: string
  textSize: string
  textSizeSample: string
  font: string
  fontPreview: string
  /** By the ReaderFont name ReaderAppearancePresenter gives. */
  fonts: Record<
    'LORA' | 'LITERATA' | 'GARAMOND' | 'CRIMSON' | 'BITTER' | 'SYSTEM' | 'NUNITO' | 'ATKINSON' | 'DYSLEXIC',
    string
  >
  noteIcon: string
  noteIconDescription: string
  verticalReading: string
  verticalReadingDescription: string
  ruler: string
  /** Under the switch on a phone, where the band has a handle. */
  rulerDescription: string
  /** Under the switch on a wider screen. */
  rulerDescriptionWide: string
}

/** What goes with a book's cover, on its page and in the sheet of its finale. */
export interface CoverMessages {
  /** The line under the cover, with the passages that inspired it: one to three, the first with the book's name. */
  passages: (first: string, second?: string, third?: string) => string
  /** The cover as a button, for a screen reader, once its finale was seen. */
  replayFinale: string
}

/** The sheet of a book just finished. */
export interface BookFinaleMessages {
  title: (book: string) => string
  continue: string
}

/** The book details screen, from the SwiftUI screen's BookDetails.strings. */
export interface BookDetailsMessages {
  back: string
  close: string
  favorite: string
  readingProgress: string
  readCount: (read: number, total: number) => string
  /** The chapters read under the book's cover: "2 of 4 read". */
  coverReadCount: (read: number, total: number) => string
  synopsis: string
  showMore: string
  showLess: string
  chapters: string
  markAllAsRead: string
  markAllAsUnread: string
  unmarkAllTitle: string
  unmarkAllMessage: (chapters: number, book: string) => string
  unmarkAllCancel: string
  unmarkAllConfirm: string
  chapterRead: string
  chapterUnread: string
  /** The book's series card: "Series · 12 episodes". */
  episodesSeries: Plural
}

/**
 * The Episodes tab, a book's series and the series card of a book's page, from android/feature/episodes' strings.xml,
 * with the continue button, the progress and the playback failure from android/designsystem's. progress is "3 / 12
 * completed · 25%".
 */
/** The Episodes tab's filters, by the keys EpisodesPresenter gives. */
export type EpisodeFilterKey =
  | 'old_testament'
  | 'new_testament'
  | 'not_started'
  | 'in_progress'
  | 'completed'
  | 'downloaded'

export interface EpisodesMessages {
  /** The filter menu's options, and the titles of its testament, progress and downloads groups. */
  filterOptions: Record<EpisodeFilterKey, string>
  filterTestament: string
  filterProgress: string
  filterDownloads: string
  search: string
  clearSearch: string
  continueListening: string
  startHere: string
  forYourReading: (book: string) => string
  upNext: string
  listenAgainTitle: string
  about: string
  aboutFree: string
  startFree: (minutes: number) => string
  continueBook: (book: string) => string
  freeIntroduction: string
  pro: string
  partIntroduction: string
  partRange: (first: number, last: number) => string
  durationMinutes: (minutes: number) => string
  chaptersRange: (first: number, last: number) => string
  chapter: (chapter: number) => string
  episodeNumber: (episode: number) => string
  statePro: string
  stateListened: string
  statePlaying: string
  statePaused: string
  emptySearch: string
  /** The title of the episodes a reference in the search points at. */
  searchEpisodes: string
  /** What to say to search by voice: a book, or a chapter whose episodes play. */
  voiceHint: string
  failed: string
  appCheckFailed: string
  partialFailed: string
  retry: string
  back: string
  close: string
  notPublished: string
  episodesCount: Plural
  continueEpisode: (episode: number) => string
  startEpisode: (episode: number) => string
  listenAgain: string
  progress: (listened: number, total: number, percent: number) => string
  playbackFailed: string
  moreOptions: string
  markListened: string
  markNotListened: string
  comingSoon: string
  comingSoonBody: string
  seriesCompleted: string
  seriesCompletedTitle: (book: string) => string
  seriesCompletedMessage: Plural
  seriesCompletedOk: string
}

/*
 * An episode's share link opened on the web: the board F9WebShare's banner and its locked and unavailable states, the
 * web's own words (the other UIs open the link in their player).
 */
export interface EpisodeLinkMessages {
  continueInApp: string
  open: string
  proEpisode: (episode: number) => string
  learnPro: string
  listenIntro: string
  unavailableTitle: string
  unavailableMessage: string
  seeEpisodes: string
}

/* The episode's mini player over every screen, from the SwiftUI EpisodePlayer.strings' mini_* keys. */
export interface EpisodeMiniPlayerMessages {
  nowPlaying: string
  position: string
  openPlayer: string
  play: string
  pause: string
  retry: string
  listenAgain: string
  stop: string
  /** The docked video's tab, which brings it back. */
  show: string
}

/*
 * The episode player: its stage, controls, transcript and settings sheets, from the SwiftUI player's
 * EpisodePlayer.strings. The full screen labels and the position's spoken value are the web's. chapters names the
 * book's chapters an episode covers ("Genesis 1–2"), clock texts come as "12:05".
 */
export interface EpisodePlayerMessages {
  title: (book: string, episode: number) => string
  episode: (episode: number) => string
  episodeOf: (episode: number, count: number) => string
  chapter: (book: string, chapter: number) => string
  chapters: (book: string, first: number, last: number) => string
  position: string
  positionValue: (elapsed: string, remaining: string) => string
  play: string
  pause: string
  skipBackward: string
  skipForward: string
  speed: string
  speedValue: (speed: string) => string
  speedSlower: string
  speedFaster: string
  speedNormal: string
  /** The speed and the word for 1× read together by a screen reader: "1×, normal". */
  speedNormalValue: (speed: string) => string
  subtitles: string
  showSubtitles: string
  showSpeaker: string
  showSpeakerDescription: string
  audioLanguage: string
  audioLanguageDescription: string
  sleepTimer: string
  /** end_of_chapter stops at the end of the episode here. */
  sleepTimerOptions: Record<SleepTimerOptionKey, string>
  sleepTimerRemaining: (time: string) => string
  speaking: (name: string) => string
  subtitleSpeaker: (name: string) => string
  quote: (text: string) => string
  openReference: (reference: string) => string
  loading: string
  offlineTitle: string
  offlineBody: string
  failedTitle: string
  failedBody: string
  stopped: string
  retry: string
  finished: string
  nextCountdown: (episode: number, seconds: number) => string
  nextPro: (episode: number) => string
  nextTitle: (title: string) => string
  listenNow: string
  listenAgain: string
  cancel: string
  seePro: string
  transcript: string
  like: string
  dislike: string
  transcriptHint: string
  fullScreen: string
  exitFullScreen: string
  /** The video over the page's full width, and the two columns it goes back to. */
  theaterMode: string
  exitTheaterMode: string
  mute: string
  unmute: string
  volume: string
  backToSettings: string
  minimize: string
  settings: string
  /** The stage's subtitles button, saying whether they show. */
  subtitlesOn: string
  subtitlesOff: string
  hideSubtitles: string
  audioOnly: string
  autoplay: string
  autoplayOn: string
  autoplayOff: string
  previousEpisode: string
  nextEpisode: string
  episodes: string
  episodesOf: (book: string) => string
  finishedCount: (finished: number, total: number) => string
  openTranscript: string
  closeTranscript: string
  /** The heading of the episode's named parts under its actions. */
  parts: string
  /** Read out on the part playing. */
  partCurrent: string
  /** The list of the player's keys and the menu's item that opens it. */
  shortcuts: string
  /** Under the list's title: its keys are buttons. */
  shortcutsHint: string
  /** Changing a key of the list: its button's name, what it says while it waits, and why a key wasn't taken. */
  shortcutEdit: {
    change: (shortcut: string, key: string) => string
    pressKey: string
    /** In the place of a key another shortcut took. */
    noKey: string
    unsupported: string
    reserved: (key: string) => string
    conflict: (key: string, shortcut: string) => string
    replace: string
    restore: string
  }
  /** Under the list, where the keys of the volume need the video focused. */
  shortcutsVolumeNote: string
  shortcutGroups: Record<'playback' | 'picture_and_sound', string>
  shortcutNames: Record<EpisodePlayerShortcutKey, string>
  /** Between two keys that do the same: "Space or K". */
  keyOr: string
  /** What Space's cap says, and what a screen reader says for the arrows and for "0–9". */
  keyNames: Record<'space' | 'left' | 'right' | 'up' | 'down' | 'digits', string>
  /** The stage's right-click menu's groups. */
  controlsShortcuts: string
  episodeActions: string
  linkActions: string
  /** Sharing the episode's link: the button, its popover and the right-click menu's items. time is "8:12". */
  share: string
  shareEpisode: string
  episodeLink: string
  copy: string
  copied: string
  shareVia: string
  startAt: (time: string) => string
  copyLink: string
  copyLinkAt: (time: string) => string
  linkCopied: string
  linkCopyFailed: string
}

/*
 * The sheet shown when a plan day's reading is complete, from the SwiftUI sheet's DayReadingComplete.strings and
 * .stringsdict. day is the planned day ("March 3"), reading the day's passages ("Genesis 1-3, Mark 1").
 */
export interface DayReadingCompleteMessages {
  ok: string
  kickerToday: string
  kickerOtherDay: (day: string) => string
  titleOnTime: (reading: string) => string
  titleOverdue: (day: string) => string
  titleEarly: (day: string) => string
  bodyOnTime: Plural
  bodyOverdue: (count: number, day: string) => string
  bodyEarly: (count: number, day: string) => string
  cardTitleToday: string
  cardTitleOtherDay: (day: string) => string
  cardSubtitle: (reading: string, count: number) => string
  ctaGenerateToday: string
  ctaGenerateOtherDay: string
  ctaViewToday: string
  ctaViewOtherDay: string
  ctaSubscribe: string
  ctaUnlock: string
  quotaHint: (remaining: number, limit: number) => string
  quotaExhausted: Plural
  neverShow: string
  /** By the message key DayReadingCompletePresenter gives. */
  messages: Record<'offline' | 'never_show_confirmation', string>
}

/** The pending Bible updates prompt, from the SwiftUI sheet's BibleVersion.strings; sizes are bibleVersion's. */
export interface PendingBibleUpdatesMessages {
  updateAvailable: string
  updatesAvailable: string
  description: string
  update: string
  updateCount: (count: number) => string
  cancel: string
}

/** The delete Bible version confirmation, from feature/delete_version's strings.xml. */
export interface DeleteVersionMessages {
  title: string
  message: string
  confirm: string
  cancel: string
}

export type DonationSectionKey = 'bitcoin' | 'usdt' | 'pix' | 'github'
export type DonationTypeKey = 'btc_onchain' | 'btc_lightning' | 'usdt_erc20' | 'usdt_trc20' | 'pix'

/** The donation sheet and its PIX QR code, from the SwiftUI sheets' Donation.strings. */
export interface DonationMessages {
  title: string
  description: string
  /** By the DonationSection key DonationPresenter gives. */
  sections: Record<DonationSectionKey, { title: string; description: string }>
  /** By the DonationType key DonationPresenter gives. */
  types: Record<DonationTypeKey, string>
  addressCopied: string
  copyHint: string
  pixQrCode: string
  pixQrTitle: string
  pixQrDescription: string
  pixQrInstruction: string
  share: string
}

/** The callout in the sidebar and the dialog it opens, which invite a computer's user to get the phone app. */
export interface MobileAppMessages {
  calloutTitle: string
  calloutSubtitle: string
  calloutDismiss: string
  title: string
  description: string
  /** The accessible name of the QR code's image. */
  qrDescription: string
  qrInstruction: string
  appStore: string
  playStore: string
}

/** The hero subtitles of one study screen, by the subtitle key the presenters give (the locked one is shared). */
export type StudyHints = Record<'generate' | 'generate_pro' | 'view', string>

/**
 * The chapter and day studies, from feature/chapter_study's and feature/day_study's strings.xml, with the shared study
 * components' strings (ui/component) and the other screens' back and OK.
 */
export interface StudyMessages {
  chapterTitle: string
  chapterHeroTitle: string
  chapterHints: StudyHints
  dayTitle: string
  dayHints: StudyHints
  /** By the button key the presenters give. */
  buttons: Record<'generate' | 'view' | 'unlock' | 'subscribe', string>
  quotaFree: (count: number) => string
  proBadge: string
  generated: string
  exhaustedSubtitle: (count: number) => string
  generatingTitle: string
  chapterGeneratingSubtitle: (chapter: string) => string
  chapterPhases: { reading: (chapter: string) => string; summary: string; context: string; questions: string }
  dayGeneratingSubtitle: string
  /** The day study's generation phases, in order. */
  dayPhases: readonly string[]
  errorTitle: string
  errorGeneric: string
  retry: string
  sections: {
    summary: string
    context: string
    outline: string
    peopleAndPlaces: string
    keyVerse: (reference: string) => string
    crossReferences: string
    reflection: string
  }
  keyVerseCaption: (reference: string, note: string) => string
  share: string
  chat: string
  disclaimer: string
  showMore: string
  showLess: string
  tabs: { summary: string; context: string; questions: string }
  byChapter: string
  takeaways: string
  contextTitle: string
  questionsTitle: string
  chatEntryTitle: string
  chatEntryPlaceholder: (passage: string) => string
  chatEntryHint: string
  limitReached: string
  /** The day's study card, when a generation can't start offline. */
  offline: string
  waitForGenerations: Plural
  ok: string
}

/*
 * The AI study chat, from feature/chat's strings.xml (collapse, expand, close and the month with its year are the web's
 * own, since feature/chat has none; clearSearch is annotations'), and the relative times of ui/utils' strings.xml.
 * Older conversations are dated with the release notes' relative dates.
 */
export interface ChatMessages {
  title: string
  /** The chat heading's new conversation button. */
  newShort: string
  newConversation: string
  conversations: string
  conversationOptions: string
  contextLoaded: (label: string) => string
  contextEmpty: string
  contextChip: (label: string) => string
  welcomeWithContext: (label: string) => string
  welcomeGeneric: string
  thinking: string
  suggestionsLabel: string
  suggestionBar: (count: number) => string
  collapse: string
  expand: string
  inputPlaceholderWithContext: (label: string) => string
  inputPlaceholderGeneric: string
  send: string
  failedTitle: string
  failedMessage: string
  retry: string
  rateLimitTitle: string
  rateLimitMessage: string
  rateLimitCountdown: (seconds: number) => string
  cooldownInput: (seconds: number) => string
  lockedInput: string
  freeQuestionsLeft: Plural
  searchConversations: string
  clearSearch: string
  close: string
  noConversationsFound: string
  noConversationsTitle: string
  noConversationsBody: string
  rename: string
  confirmRename: string
  delete: string
  deleteConfirmation: string
  cancel: string
  today: string
  yesterday: string
  lastSevenDays: string
  /** A month of another year ("September 2025"). */
  monthYear: (month: string, year: number) => string
  activeNow: string
  minutesAgo: Plural
  hoursAgo: Plural
}

/** A LoginProvider key, as LoginPresenter gives it. */
export type LoginProviderKey = 'google' | 'apple'

/** A TestAccount key, as LoginPresenter gives it. */
export type TestAccountKey = 'free' | 'pro'

/** A LoginError key, as LoginPresenter gives it. */
/** The connection's problems a browser can tell, as the shared library names them. */
export type ConnectionCauseKey = 'server' | 'offline' | 'unconfirmed' | 'slow_network'

/** What the connection kept from loading. */
export type ConnectionSubjectKey = 'study' | 'episodes' | 'versions' | 'chapter'

export interface ConnectionCauseText {
  title: string
  message: string
}

export interface ConnectionMessages {
  causes: Record<ConnectionCauseKey, ConnectionCauseText>
  retry: string
  retrying: string
  autoRetry: string
  autoRetryAlone: string
  understand: string
  worksTitle: string
  works: string
  savedTitle: string
  saved: string
  savedSignedOut: string
  waitsTitle: string
  waits: string
  tipsTitle: string
  tips: string
  resolvedTitle: string
  close: string
  noticeUnderstand: string
  lastAttempt: (time: string) => string
  /** After the cause's title, in the notice of an outage. */
  noticeSaved: string
  noticeSlow: string
  serverChapterMessage: string
  readDownloaded: string
  storageTitle: string
  storageMessage: string
  manageVersions: string
  sessionLost: string
  sessionLostLogin: string
  subjects: Record<ConnectionSubjectKey, string>
}

export type LoginErrorKey = 'connection' | 'email_required' | 'generic' | 'server' | 'unconfirmed' | 'slow_network'

/**
 * The login sheet, from android/feature/login's strings.xml; its title is login_warning's login button, and the terms
 * line (one sentence around its two links) joins its parts with a space instead of the apps' line break.
 */
export interface LoginMessages {
  title: string
  continueWith: Record<LoginProviderKey, string>
  testAccount: Record<TestAccountKey, string>
  notNow: string
  errors: Record<LoginErrorKey, string>
  termsBefore: string
  termsOfService: string
  termsBetween: string
  privacyPolicy: string
  termsAfter: string
}

/** A LoginWarningReason key, as LoginWarningPresenter gives it. */
export type LoginWarningReasonKey =
  | 'purchase'
  | 'day_study'
  | 'chapter_study'
  | 'ai_chat'
  | 'chapter_listening'
  | 'preferences_theme'
  | 'preferences_language'
  | 'preferences_study_suggestion'
  | 'preferences_bible_version'

/** The login warning, from android/feature/login_warning's strings.xml (the chapter study shares the day's message). */
export interface LoginWarningMessages {
  title: string
  messages: Record<LoginWarningReasonKey, string>
  login: string
  dismiss: string
}

/** The login sync nudge, from android/feature/login_sync_nudge's strings.xml. */
/** A renewal that couldn't be charged: the alert told once about it, whose texts the subscription's page says too. */
export interface PaymentFailedMessages {
  title: string
  /** Takes the last day of Pro. */
  until: (a: string) => string
  keep: string
  ended: string
  updatePayment: string
  seeSubscription: string
  notNow: string
}

export interface LoginSyncNudgeMessages {
  title: string
  message: string
  login: string
  notNow: string
  dontShowAgain: string
}

/** A FixedPremiumFeature key, as PaywallPresenter gives it; "unlimited_notes" has its own strings. */
export type PaywallFeatureKey =
  | 'ai_day_study'
  | 'ai_chapter_study'
  | 'ai_chat'
  | 'chapter_listening'
  | 'episodes'
  | 'ad_free'
  | 'highlight_colors'
  | 'share_image_style'

/** A SubscriptionPlanType key, as PaywallPresenter gives it. */
export type PaywallPlanKey = 'monthly' | 'annual'

/** A PaywallError key, as PaywallPresenter gives it. */
export type PaywallErrorKey =
  | 'purchase_cancelled'
  | 'network'
  | 'payment_pending'
  | 'restore_purchase_failed'
  | 'browser_checkout_not_confirmed'
  | 'unknown'

/** The paywall, from android/feature/paywall's strings.xml; its snackbar's OK is the study suggestion's. */
export interface PaywallMessages {
  titleBecome: string
  titlePro: string
  subtitle: string
  choosePlan: string
  whatYouUnlock: string
  features: Record<PaywallFeatureKey, { title: string; description: string }>
  unlimitedNotes: { title: string; description: (maxFreeNotes: number) => string }
  plans: Record<PaywallPlanKey, { title: string; description: string; perPeriod: string; unit: string }>
  savePercent: (percent: number) => string
  subscribe: string
  alreadySubscribed: string
  restorePurchase: string
  /** That the plan renews at its price each period ("R$ 49,90", "per year") until it is cancelled. */
  autoRenewal: (price: string, perPeriod: string) => string
  paymentInfo: (storeName: string) => string
  termsOfService: string
  privacyPolicy: string
  /** Shown while the browser's checkout is awaited. */
  finishInBrowser: string
  openAgain: string
  /** Why the plans didn't load, over the retry. */
  loadError: string
  /** Each takes the store's name, which only the restore message names. */
  errors: Record<PaywallErrorKey, (storeName: string) => string>
  ok: string
}

/** A PaywallTeaserReason key, as PaywallTeaserPresenter gives it. */
export type PaywallTeaserReasonKey =
  | 'highlight_custom_color'
  | 'chapter_study_limit'
  | 'chapter_listening_limit'
  | 'chapter_listening_free_limit'
  | 'chapter_listening_pro_only'
  | 'share_image_style'

/** The paywall teaser, from android/feature/paywall_teaser's strings.xml. */
export interface PaywallTeaserMessages {
  subscribe: string
  reasons: Record<PaywallTeaserReasonKey, { title: string; body: string; dismiss: string }>
}

/** The purchase's congratulations, from android/feature/congrats' strings.xml. */
export interface CongratsMessages {
  title: string
  message: string
  button: string
}

/** The subscription details, from android/feature/subscription_details' strings.xml. */
export interface SubscriptionDetailsMessages {
  paymentFailed: string
  active: string
  /** By the ProPlanType key SubscriptionDetailsPresenter gives. */
  plans: Record<'monthly' | 'annual' | 'unknown', string>
  purchaseDate: string
  renews: string
  origin: string
  /** By the PurchaseStore key SubscriptionDetailsPresenter gives. */
  stores: Record<'play_store' | 'app_store' | 'web', string>
  title: string
  canceled: string
  pricePerMonth: (a: string) => string
  pricePerYear: (a: string) => string
  proUntil: string
  pendingRowLabel: (a: string) => string
  pendingBannerAnnual: (a: string) => string
  pendingBannerMonthly: (a: string) => string
  undoChange: string
  canceledBanner: (a: string) => string
  reactivate: string
  grantedTitle: string
  grantedPrice: string
  grantedBanner: string
  since: string
  validUntil: string
  validity: string
  noEndDate: string
  websiteBanner: string
  manageOnWebsite: string
  googlePlayBanner: string
  openGooglePlay: string
  appStoreOtherAppBanner: string
  appStoreElsewhereBanner: string
  appleSubscriptions: string
  offlineBanner: string
  changePlan: string
  annualPlan: string
  monthlyPlan: string
  savePercent: (a: number) => string
  switchToAnnual: string
  switchToMonthly: string
  noteChargedTodayDaysAdded: string
  noteChargedTodayRestRefunded: string
  noteAtNextRenewal: (a: string) => string
  noteSwitchedNowBilledAtRenewal: (a: string) => string
  notePortal: string
  manageSection: string
  cancelSubscription: string
  billedByGooglePlay: string
  billedByAppStore: string
  billedByWebsite: string
  freeKicker: string
  freeTitle: string
  freeSubtitle: string
  perkDayStudy: string
  perkChat: string
  perkListening: string
  perkAdFree: string
  seePro: string
  confirmSwitchAnnualTitle: string
  confirmSwitchMonthlyTitle: string
  now: string
  newPlan: string
  confirmBodyChargedTodayDaysAdded: string
  confirmBodyChargedTodayRestRefunded: string
  confirmBodyAtNextRenewal: (a: string) => string
  confirmBodySwitchedNowBilledAtRenewal: (a: string) => string
  confirmBodyPortal: string
  confirmChange: string
  openPortal: string
  notNow: string
  cancelTitle: string
  cancelBody: (a: string) => string
  cancelKept: string
  keepPro: string
  cancelOnGooglePlay: string
  cancelOnAppStore: string
  cancelInPortal: string
  cancelNoteGooglePlay: string
  cancelNoteAppStore: string
  cancelNotePortal: string
  messageChargedToday: string
  messageBilledFromRenewal: (a: string) => string
  messageStartsAtRenewal: (a: string) => string
  messageSwitchedMonthly: string
  messageUndoneAnnual: string
  messageUndoneMonthly: string
  messageFailed: string
}

export type AccountMessageKey = 'device_signed_out' | 'action_error'
export type PhotoMessageKey = 'photo_synced' | 'photo_removed' | 'photo_updated' | 'photo_unreadable' | 'photo_too_large'

/*
 * The account routes, from android/feature's account_details, rename_device, edit_profile, logout, delete_account and
 * delete_progress strings.xml, with android/designsystem's relative times. done is edit_profile_crop_confirm.
 */
export interface AccountMessages {
  ok: string
  done: string
  details: {
    title: string
    loginMethod: string
    /** By the LoginMethod key AccountDetailsPresenter gives. */
    loginMethods: Record<'google' | 'apple' | 'other', string>
    lastLogin: string
    createdAt: string
    unknown: string
    connectedDevices: string
    devicesActive: Plural
    thisDevice: string
    deviceOptions: string
    rename: string
    signOut: string
    logout: string
    messages: Record<AccountMessageKey, string>
  }
  relativeTime: {
    justNow: string
    minutesAgo: Plural
    hoursAgo: Plural
  }
  renameDevice: {
    title: string
    label: string
    save: string
    cancel: string
    error: string
  }
  editProfile: {
    title: string
    changeName: string
    changeImage: string
  }
  editName: {
    title: string
    subtitle: string
    placeholder: string
    cancel: string
    save: string
    updated: string
  }
  photo: {
    title: string
    useProvider: string
    remove: string
    shortProvider: string
    shortRemove: string
    close: string
    gallery: string
    shortGallery: string
    messages: Record<PhotoMessageKey, string>
  }
  /** The crop screen a picked photo opens. */
  crop: {
    title: string
    hint: string
    cancel: string
    flipHorizontal: string
    flipVertical: string
    rotate: string
    close: string
    /** The zoom slider's label, the web's own: the Compose slider has none. */
    zoom: string
  }
  logout: {
    title: string
    message: string
    confirm: string
    cancel: string
    error: string
    signOutAnyway: string
    pendingChangesTitle: string
    pendingChangesMessage: string
    syncing: string
    endingSession: string
    success: string
  }
  deleteAccount: {
    title: string
    message: string
    removesProgress: string
    removesNotes: string
    removesPreferences: string
    subscriptionWarning: (store: string) => string
    /** By the PurchaseStore key DeleteAccountPresenter gives. */
    stores: Record<'play_store' | 'app_store' | 'web', string>
    serversNote: string
    confirmationLabel: (keyword: string) => string
    deletingData: string
    closing: string
    deleted: string
    confirm: string
    cancel: string
    success: string
    error: string
  }
  deleteProgress: {
    title: string
    message: string
    messageSignedOut: string
    removesChapters: string
    removesPlans: string
    keepsAccount: string
    keepsPreferences: string
    deleting: string
    deleted: string
    cancel: string
    confirm: string
    error: string
  }
}
