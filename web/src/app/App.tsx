import { NavigationPresenter, type JsRoute } from 'bibleplanner-shared'
import { useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState, type ReactNode } from 'react'

import { AppFrame } from '@/app/AppFrame'
import { tabOwning } from '@/app/mainTabs'
import { AppPreferencesProvider } from '@/app/AppPreferencesProvider'
import { AppSplash } from '@/app/AppSplash'
import { MainScreen } from '@/app/MainScreen'
import { RootMiniPlayerSlot } from '@/app/RootMiniPlayerSlot'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { AccountDetailsDialog } from '@/features/account-details/AccountDetailsDialog'
import { RenameDeviceDialog } from '@/features/account-details/RenameDeviceDialog'
import { AddNotesFreeWarningDialog } from '@/features/add-notes-free-warning/AddNotesFreeWarningDialog'
import { AnnotationsScreen } from '@/features/annotations/AnnotationsScreen'
import { BibleVersionScreen } from '@/features/bible-version/BibleVersionScreen'
import { PendingBibleUpdatesDialog } from '@/features/bible-version/PendingBibleUpdatesDialog'
import { BookDetailsScreen } from '@/features/book-details/BookDetailsScreen'
import { BookFinaleDialog } from '@/features/book-finale/BookFinaleDialog'
import { ChapterStudyScreen } from '@/features/chapter-study/ChapterStudyScreen'
import { ChatScreen } from '@/features/chat/ChatScreen'
import { CongratsDialog } from '@/features/congrats/CongratsDialog'
import { CropPhotoScreen } from '@/features/crop-photo/CropPhotoScreen'
import { ConnectWatchDialog } from '@/features/connect-watch/ConnectWatchDialog'
import { ConnectionProvider } from '@/features/connection-trouble/ConnectionProvider'
import { ConnectionTroubleDialog } from '@/features/connection-trouble/ConnectionTroubleDialog'
import { ContactSupportDialog } from '@/features/contact-support/ContactSupportDialog'
import { DayReadingCompleteDialog } from '@/features/day-reading-complete/DayReadingCompleteDialog'
import { DayScreen } from '@/features/day/DayScreen'
import { DayStudyScreen } from '@/features/day-study/DayStudyScreen'
import { DeleteAccountDialog } from '@/features/delete-account/DeleteAccountDialog'
import { DeleteHighlightColorDialog } from '@/features/delete-highlight-color/DeleteHighlightColorDialog'
import { DeleteNotesDialog } from '@/features/delete-notes/DeleteNotesDialog'
import { DeleteProgressDialog } from '@/features/delete-progress/DeleteProgressDialog'
import { DeleteVersionDialog } from '@/features/delete-version/DeleteVersionDialog'
import { DonationDialog } from '@/features/donation/DonationDialog'
import { ContinueInAppBanner } from '@/features/episode-link/ContinueInAppBanner'
import { EpisodeLinkScreen } from '@/features/episode-link/EpisodeLinkScreen'
import { sessionLinkStorage, type AddressLink } from '@/features/episode-link/link'
import { useEpisodeLink } from '@/features/episode-link/useEpisodeLink'
import { BookEpisodesSection } from '@/features/episodes/BookEpisodesSection'
import { EpisodePlayerScreen } from '@/features/episodes/EpisodePlayerScreen'
import { EpisodeSeriesScreen } from '@/features/episodes/EpisodeSeriesScreen'
import { PixQrDialog } from '@/features/donation/PixQrDialog'
import { MobileAppDialog } from '@/features/mobile-app/MobileAppDialog'
import { ListeningPlayerDialog } from '@/features/listening/ListeningPlayerDialog'
import { EditPlanStartDateDialog } from '@/features/edit-plan-start-date/EditPlanStartDateDialog'
import { EditNameDialog } from '@/features/edit-profile/EditNameDialog'
import { EditProfileDialog } from '@/features/edit-profile/EditProfileDialog'
import { ExpandedPhotoDialog, PhotoSourceDialog } from '@/features/edit-profile/PhotoSourceDialog'
import { LoginDialog } from '@/features/login/LoginDialog'
import { LoginSyncNudgeDialog } from '@/features/login-sync-nudge/LoginSyncNudgeDialog'
import { LoginWarningDialog } from '@/features/login-warning/LoginWarningDialog'
import { LogoutDialog } from '@/features/logout/LogoutDialog'
import { PaywallScreen } from '@/features/paywall/PaywallScreen'
import { PaymentFailedDialog } from '@/features/payment-failed/PaymentFailedDialog'
import { PaywallTeaserDialog } from '@/features/paywall-teaser/PaywallTeaserDialog'
import { AppLanguageDialog } from '@/features/preferences/AppLanguageDialog'
import { ThemeSelectionDialog } from '@/features/preferences/ThemeSelectionDialog'
import { ReadScreen } from '@/features/read/ReadScreen'
import { ReaderAppearanceDialog } from '@/features/reader-appearance/ReaderAppearanceDialog'
import { ReleaseNotesScreen } from '@/features/release-notes/ReleaseNotesScreen'
import { ShareVerseDialog } from '@/features/share-verse/ShareVerseDialog'
import { ShareVerseImageDialog } from '@/features/share-verse/ShareVerseImageDialog'
import { useRootSyncStatus } from '@/features/sync-status/useRootSyncStatus'
import { StudySuggestionDialog } from '@/features/study-suggestion/StudySuggestionDialog'
import { SubscriptionDetailsDialog } from '@/features/subscription-details/SubscriptionDetailsDialog'
import { VerseNoteDialog } from '@/features/verse-note/VerseNoteDialog'
import { VerseSelectionPanel } from '@/features/verse-selection/VerseSelectionPanel'
import { NavigationHost, type ScreenControls } from '@/navigation/NavigationHost'
import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import {
  goBackTo,
  ScreenLabels,
  ScreenLabelsContext,
  ScreenPathContext,
  type ScreenPath,
} from '@/navigation/screenPath'
import { shownScreenIndex, WIDE_LAYOUT_QUERY } from '@/navigation/stackLayout'
import { UnsupportedRouteScreen } from '@/navigation/UnsupportedRouteScreen'
import { useHistorySync } from '@/navigation/useHistorySync'
import { useMediaQuery } from '@/lib/useMediaQuery'

function renderScreen(route: JsRoute, controls: ScreenControls<JsRoute>) {
  if (route.kind === 'main') return <MainScreen panel={controls.panel ?? null} onPanelClose={controls.onBack} />
  if (route.kind === 'day' && route.day) return <DayScreen route={route.day} isDialog={controls.isDialog ?? false} />
  if (route.kind === 'bible_version') return <BibleVersionScreen isDialog={controls.isDialog ?? false} />
  if (route.kind === 'read' && route.read) return <ReadScreen route={route.read} />
  if (route.kind === 'release_notes') return <ReleaseNotesScreen />
  if (route.kind === 'annotations') return <AnnotationsScreen />
  if (route.kind === 'book_details' && route.bookDetails) {
    return (
      <BookDetailsScreen
        route={route.bookDetails}
        isPanel={controls.isPanel ?? false}
        episodes={<BookEpisodesSection route={route.bookDetails} />}
      />
    )
  }
  if (route.kind === 'episode_series' && route.episodeSeries) {
    // Why: beside the Episodes list it is a panel of the main screen; opened from a book's page, a screen of its own.
    return <EpisodeSeriesScreen route={route.episodeSeries} isPanel={controls.isPanel ?? false} />
  }
  if (route.kind === 'episode_player' && route.episodePlayer) return <EpisodePlayerScreen route={route.episodePlayer} />
  if (route.kind === 'chapter_study' && route.chapterStudy) {
    return <ChapterStudyScreen route={route.chapterStudy} onBack={controls.onBack} />
  }
  if (route.kind === 'day_study' && route.dayStudy) return <DayStudyScreen route={route.dayStudy} onBack={controls.onBack} />
  if (route.kind === 'chat' && route.chat) return <ChatScreen route={route.chat} onBack={controls.onBack} />
  if (route.kind === 'paywall' && route.paywall) return <PaywallScreen route={route.paywall} />
  if (route.kind === 'crop_photo' && route.cropPhoto) return <CropPhotoScreen route={route.cropPhoto} />
  return <UnsupportedRouteScreen onBack={controls.onBack} />
}

function renderDialog(route: JsRoute) {
  if (route.kind === 'delete_notes' && route.deleteNotes) return <DeleteNotesDialog route={route.deleteNotes} />
  if (route.kind === 'theme') return <ThemeSelectionDialog />
  if (route.kind === 'app_language') return <AppLanguageDialog />
  if (route.kind === 'contact_support') return <ContactSupportDialog />
  if (route.kind === 'edit_plan_start_date') return <EditPlanStartDateDialog />
  if (route.kind === 'connect_watch') return <ConnectWatchDialog />
  if (route.kind === 'study_suggestion') return <StudySuggestionDialog />
  if (route.kind === 'reader_appearance') return <ReaderAppearanceDialog />
  if (route.kind === 'verse_selection') return <VerseSelectionPanel />
  if (route.kind === 'verse_note' && route.verseNote) return <VerseNoteDialog route={route.verseNote} />
  if (route.kind === 'delete_highlight_color' && route.deleteHighlightColor) {
    return <DeleteHighlightColorDialog route={route.deleteHighlightColor} />
  }
  if (route.kind === 'add_notes_free_warning' && route.addNotesFreeWarning) {
    return <AddNotesFreeWarningDialog route={route.addNotesFreeWarning} />
  }
  if (route.kind === 'day_reading_complete' && route.dayReadingComplete) {
    return <DayReadingCompleteDialog route={route.dayReadingComplete} />
  }
  if (route.kind === 'book_finale' && route.bookFinale) return <BookFinaleDialog route={route.bookFinale} />
  if (route.kind === 'pending_bible_updates') return <PendingBibleUpdatesDialog />
  if (route.kind === 'delete_version' && route.deleteVersion) return <DeleteVersionDialog route={route.deleteVersion} />
  if (route.kind === 'donation') return <DonationDialog />
  if (route.kind === 'pix_qr') return <PixQrDialog />
  if (route.kind === 'mobile_app') return <MobileAppDialog />
  if (route.kind === 'login' && route.login) return <LoginDialog route={route.login} />
  if (route.kind === 'login_warning' && route.loginWarning) return <LoginWarningDialog route={route.loginWarning} />
  if (route.kind === 'connection_trouble' && route.connectionTrouble) {
    return <ConnectionTroubleDialog route={route.connectionTrouble} />
  }
  if (route.kind === 'login_sync_nudge') return <LoginSyncNudgeDialog />
  if (route.kind === 'payment_failed' && route.paymentFailed) return <PaymentFailedDialog route={route.paymentFailed} />
  if (route.kind === 'paywall_teaser' && route.paywallTeaser) return <PaywallTeaserDialog route={route.paywallTeaser} />
  if (route.kind === 'congrats') return <CongratsDialog />
  if (route.kind === 'subscription_details') return <SubscriptionDetailsDialog />
  if (route.kind === 'account_details') return <AccountDetailsDialog />
  if (route.kind === 'rename_device' && route.renameDevice) return <RenameDeviceDialog route={route.renameDevice} />
  if (route.kind === 'edit_profile') return <EditProfileDialog />
  if (route.kind === 'edit_name') return <EditNameDialog />
  if (route.kind === 'edit_photo_source') return <PhotoSourceDialog />
  if (route.kind === 'expanded_photo') return <ExpandedPhotoDialog />
  if (route.kind === 'logout') return <LogoutDialog />
  if (route.kind === 'delete_account') return <DeleteAccountDialog />
  if (route.kind === 'delete_all_progress') return <DeleteProgressDialog />
  if (route.kind === 'share_verse' && route.shareVerse) return <ShareVerseDialog route={route.shareVerse} />
  if (route.kind === 'share_verse_image' && route.shareVerseImage) {
    return <ShareVerseImageDialog route={route.shareVerseImage} />
  }
  if (route.kind === 'listening_player') return <ListeningPlayerDialog />
  return null
}

/** How long after going back a click that goes back from the same screen is taken for the same click, repeated. */
const REPEATED_BACK_MS = 500

/** How long going further back waits for a screen's own back event to pop it before giving up. */
const PENDING_BACK_MS = 2000

/** Below the tablet layout: where the share link's "Continue in the app" banner shows. */
const PHONE_WIDTH_QUERY = '(max-width: 767px)'

/**
 * The app: the screens of the shared back stack, which the presenters' ViewModels push and pop as on the other
 * platforms, with the browser's back and forward buttons moving through them, in the stored theme and language, and
 * the snackbar a route that closes hands its message to. The frame with the main tabs stays around the screens drawn
 * inside it, which say where they are with the names of the screens under them.
 */
export function App({ addressLink = null }: { addressLink?: AddressLink }) {
  const navigation = usePresenter(() => new NavigationPresenter())
  const stack = useWatch(navigation, (p, onChange: (stack: JsRoute[]) => void) => p.observeStack(onChange))
  useHistorySync(navigation, stack?.length ?? null)
  // Why: stable, so the screens NavigationHost keeps mounted don't re-render on every change of the stack.
  const onBack = useCallback(() => {
    navigation?.navigateBack()
  }, [navigation])
  // Why: the ways back read the stack as it is when they are used, so they stay stable across its changes.
  const stackRef = useRef(stack)
  useLayoutEffect(() => {
    stackRef.current = stack
  })
  const [labels] = useState(() => new ScreenLabels())
  /*
   * Why: the new stack arrives a moment after going back, so a second click meanwhile (a double click) would read the
   * old one and go back again, past the entry that was picked. A click that asks again for what was just asked is
   * dropped for a moment; if the stack never changes (a back event that didn't pop), the next click asks again.
   */
  const lastBack = useRef<{ topId: string | undefined; at: number } | null>(null)
  /*
   * Why: a screen whose own back is sent on any leave (the paywall) is popped by its ViewModel a moment after the
   * event, so going further back waits here for that pop: the entry to reach, and the stack's size when the back was
   * sent, which the next stack must be under for the rest to go. A stack that grew or stayed (the ViewModel opened
   * something instead, or popped nothing) drops the wait, as does one that takes too long.
   */
  const pendingBack = useRef<{ id: string; size: number; at: number } | null>(null)
  const popTo = useCallback(
    (id: string) => {
      const ids = stackRef.current?.map((route) => route.id) ?? []
      const index = ids.indexOf(id)
      if (!navigation || index < 0 || index === ids.length - 1) return
      const topId = ids.at(-1)
      const last = lastBack.current
      if (last && last.topId === topId && performance.now() - last.at < REPEATED_BACK_MS) return
      lastBack.current = { topId, at: performance.now() }
      const hasMore = goBackTo(navigation, ids, index, labels)
      pendingBack.current = hasMore ? { id, size: ids.length, at: performance.now() } : null
    },
    [navigation, labels],
  )
  const onPopToMain = useCallback(() => {
    const main = stackRef.current?.filter((route) => route.kind === 'main').at(-1)
    if (main) popTo(main.id)
  }, [popTo])
  const idsKey = stack?.map((route) => route.id).join(' ') ?? ''
  const ids = useMemo(() => (idsKey === '' ? [] : idsKey.split(' ')), [idsKey])
  useEffect(() => {
    const pending = pendingBack.current
    if (!pending || !navigation) return
    pendingBack.current = null
    const index = ids.indexOf(pending.id)
    const hasLanded = ids.length < pending.size && performance.now() - pending.at < PENDING_BACK_MS
    if (!hasLanded || index < 0 || index === ids.length - 1) return
    // Why: a click meanwhile reads the stack this step leaves, so it is taken for the same click, as in popTo.
    lastBack.current = { topId: ids.at(-1), at: performance.now() }
    if (goBackTo(navigation, ids, index, labels)) {
      pendingBack.current = { id: pending.id, size: ids.length, at: performance.now() }
    }
  }, [ids, navigation, labels])
  const path = useMemo<ScreenPath>(() => ({ ids, labels, popTo }), [ids, labels, popTo])
  const isWide = useMediaQuery(WIDE_LAYOUT_QUERY)
  const shownRoute = stack?.[shownScreenIndex(stack, isWide)]
  const [linkStorage] = useState(sessionLinkStorage)
  const episodeLink = useEpisodeLink(addressLink, stack, shownRoute?.id, useMediaQuery(PHONE_WIDTH_QUERY), linkStorage)
  const { isShown: isLinkShown, onDismiss: dismissLink } = episodeLink
  // Why: a tab picked while a link shows, or over the paywall it opened, leaves the link for that tab.
  const onTabPopToMain = useCallback(() => {
    dismissLink()
    onPopToMain()
  }, [dismissLink, onPopToMain])
  // Why: the frame draws the link as a screen of its own over the main one, so every tab leaves it, Episodes included.
  const shownKind = isLinkShown ? 'episode_link' : shownRoute?.kind
  const ownerTab = useMemo(() => {
    const kinds = stack?.map((route) => route.kind) ?? []
    return tabOwning(isLinkShown ? [...kinds, 'episode_link'] : kinds)
  }, [stack, isLinkShown])
  return (
    <AppPreferencesProvider>
      <SyncStatusSnackbarProvider>
        <div className="min-h-svh bg-background text-foreground">
          {episodeLink.bannerHref !== null && <ContinueInAppBanner href={episodeLink.bannerHref} />}
          {navigation && stack ? (
            <ScreenLabelsContext value={labels}>
              <ScreenPathContext value={path}>
                <AppFrame
                  shownKind={shownKind}
                  stackSize={stack.length}
                  ownerTab={ownerTab}
                  onPopToMain={onTabPopToMain}
                >
                  {/*
                   * Why: the screens of the back stack stay mounted under a link, as every entry does, and the link
                   * stays mounted under what is pushed over it, so its ViewModel still opens the episode once the paywall
                   * it opened made the person Pro.
                   */}
                  {episodeLink.link !== null && (
                    <div hidden={!isLinkShown}>
                      <ScreenVisibilityContext value={isLinkShown}>
                        <EpisodeLinkScreen
                          link={episodeLink.link.kind === 'link' ? episodeLink.link.link : null}
                          onOpened={episodeLink.onOpened}
                          onSeeEpisodes={dismissLink}
                          onUnavailable={episodeLink.onUnavailable}
                        />
                      </ScreenVisibilityContext>
                    </div>
                  )}
                  <div hidden={isLinkShown} className="contents">
                    <NavigationHost
                      stack={stack}
                      renderScreen={renderScreen}
                      renderDialog={renderDialog}
                      onBack={onBack}
                      isWide={isWide}
                    />
                  </div>
                </AppFrame>
                <RootMiniPlayerSlot />
              </ScreenPathContext>
            </ScreenLabelsContext>
          ) : (
            <AppSplash />
          )}
        </div>
      </SyncStatusSnackbarProvider>
    </AppPreferencesProvider>
  )
}

/*
 * Why: the first sync's status is watched here rather than in App, so each of its changes re-renders the snackbar
 * only, not every screen the app keeps mounted.
 */
function SyncStatusSnackbarProvider({ children }: { children: ReactNode }) {
  const syncStatus = useRootSyncStatus()
  return <ConnectionProvider syncStatus={syncStatus}>{children}</ConnectionProvider>
}
