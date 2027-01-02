import {
  BookOpen,
  Bookmark,
  CircleArrowDown,
  CloudOff,
  Crown,
  FileText,
  Heart,
  Languages,
  LogOut,
  Mail,
  Palette,
  Smartphone,
  Sparkles,
  ThumbsUp,
  Trash2,
  UserX,
  Watch,
} from 'lucide-react'

import { CalendarEditIcon } from '@/components/CalendarEditIcon'
import { connectionCauseText } from '@/components/connection/format'
import { InstagramIcon } from '@/components/InstagramIcon'
import { LoadingState } from '@/components/LoadingState'
import { Button } from '@/components/ui/button'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import {
  annotationsSummaryText,
  bibleVersionSubtitle,
  languageSubtitle,
  otherVersionsText,
  planStartDateSubtitle,
  studySuggestionSubtitle,
  themeSubtitle,
} from './format'
import type { ProfileEvents, ProfileItemType, ProfileState } from './model'
import { ProfileAccountCard } from './ProfileAccountCard'
import { ProfileRow, ProfileSection } from './ProfileRow'
import { RateStoreDialog } from './RateStoreDialog'

interface SectionProps {
  state: ProfileState
  events: ProfileEvents
}

function itemClick(events: ProfileEvents, type: ProfileItemType) {
  return () => {
    events.handleItemClick(type)
  }
}

/** The annotations of the selected Bible version, and what the other versions hold, in a section of its own. */
function AnnotationsSection({ state, events }: SectionProps) {
  const { profile: strings } = useMessages()
  const summary = state.annotations
  return (
    <ProfileSection>
      <ProfileRow
        icon={<Bookmark />}
        title={strings.annotationsOption}
        subtitle={summary ? annotationsSummaryText(summary, strings) : null}
        note={summary ? otherVersionsText(summary, strings) : null}
        isSubtitleLoading={!summary}
        onClick={itemClick(events, 'ANNOTATIONS')}
      />
    </ProfileSection>
  )
}

/** Pro and donating, under one header, each where the shared state offers it. */
function ProSection({ state, events }: SectionProps) {
  const { profile: strings } = useMessages()
  const subscription = state.subscription
  const showsProRow = state.isProCardVisible && subscription !== 'none'
  if (!showsProRow && !state.shouldShowDonateOption) return null
  return (
    <ProfileSection title={state.shouldShowDonateOption ? strings.proAndSupport : strings.proSection}>
      {showsProRow &&
        (subscription === 'pro' ? (
          <ProfileRow
            icon={<Crown />}
            title={strings.youArePro}
            subtitle={state.isPaymentFailed ? strings.paymentFailedKeepPro : strings.proDescription}
            isWarning={state.isPaymentFailed}
            onClick={() => {
              events.handleProCardClick()
            }}
          />
        ) : state.isPaymentFailed ? (
          <ProfileRow
            icon={<Crown />}
            title={strings.proEnded}
            subtitle={strings.paymentFailedGetProBack}
            isWarning
            onClick={() => {
              events.handleProCardClick()
            }}
          />
        ) : (
          <ProfileRow
            icon={<Crown />}
            title={strings.becomePro}
            subtitle={strings.becomeProSubtitle}
            isSubtitleLoading={subscription === 'loading'}
            onClick={itemClick(events, 'BECOME_PRO')}
          />
        ))}
      {state.shouldShowDonateOption && (
        <ProfileRow
          icon={<Heart />}
          title={strings.donateOption}
          subtitle={strings.donateSubtitle}
          onClick={itemClick(events, 'DONATE')}
        />
      )}
    </ProfileSection>
  )
}

function PreferencesSection({ state, events }: SectionProps) {
  const messages = useMessages()
  const strings = messages.profile
  const locale = useLocale()
  return (
    <ProfileSection title={strings.preferences}>
      <ProfileRow
        icon={<Palette />}
        title={strings.themeOption}
        subtitle={themeSubtitle(state, strings)}
        isSubtitleLoading={state.theme == null}
        onClick={itemClick(events, 'THEME')}
      />
      <ProfileRow
        icon={<Languages />}
        title={strings.appLanguageOption}
        subtitle={languageSubtitle(state, messages)}
        isSubtitleLoading={state.language == null}
        onClick={itemClick(events, 'APP_LANGUAGE')}
      />
      <ProfileRow
        icon={<BookOpen />}
        title={strings.bibleVersionOption}
        subtitle={bibleVersionSubtitle(state, locale)}
        isSubtitleLoading={state.isBibleVersionLoading}
        onClick={itemClick(events, 'BIBLE_VERSION')}
      />
      <ProfileRow
        icon={<CalendarEditIcon />}
        title={strings.startDate}
        subtitle={planStartDateSubtitle(state, locale, strings)}
        isSubtitleLoading={state.isPlanStartDateLoading}
        onClick={itemClick(events, 'EDIT_PLAN_START_DAY')}
      />
      {state.isConnectWatchRowVisible && (
        <ProfileRow
          icon={<Watch />}
          title={strings.connectWatchOption}
          onClick={itemClick(events, 'CONNECT_WATCH')}
        />
      )}
      <ProfileRow
        icon={<Sparkles />}
        title={strings.studySuggestionOption}
        subtitle={studySuggestionSubtitle(state, strings)}
        isSubtitleLoading={state.studySuggestion == null}
        onClick={itemClick(events, 'STUDY_SUGGESTION')}
      />
    </ProfileSection>
  )
}

function SupportAndAppSections({ state, events }: SectionProps) {
  const { profile: strings, connection } = useMessages()
  return (
    <>
      <ProfileSection title={strings.supportSection}>
        {state.connectionTrouble != null && (
          <ProfileRow
            icon={<CloudOff />}
            title={strings.connectionOption}
            subtitle={connectionCauseText(state.connectionTrouble, connection).title}
            onClick={itemClick(events, 'CONNECTION')}
          />
        )}
        <ProfileRow icon={<Mail />} title={strings.contactSupportOption} onClick={itemClick(events, 'CONTACT_SUPPORT')} />
        <ProfileRow
          icon={<ThumbsUp />}
          title={strings.rateAppOption}
          onClick={itemClick(events, 'RATE_APP')}
        />
      </ProfileSection>
      <ProfileSection title={strings.appSection}>
        {/* Why: the shared state decides whether there is a check for updates. It offers none on the web, which is
            always the latest version, so the row shows only if that ever changes. */}
        {state.isUpdateRowVisible && (
          <ProfileRow
            icon={<CircleArrowDown />}
            title={strings.checkForUpdatesOption}
            subtitle={
              state.isCheckingForUpdate ? strings.checkForUpdatesChecking : strings.appVersion(state.appVersion)
            }
            accessory={state.isCheckingForUpdate ? 'progress' : 'chevron'}
            // Why: like the Compose row, a click while it checks sends nothing, so it isn't tracked a second time.
            onClick={() => {
              if (!state.isCheckingForUpdate) events.handleItemClick('CHECK_FOR_UPDATE')
            }}
          />
        )}
        <ProfileRow
          icon={<FileText />}
          title={strings.releaseNotesOption}
          subtitle={strings.releaseNotesSubtitle}
          onClick={itemClick(events, 'RELEASE_NOTES')}
        />
        {state.isMobileAppRowVisible && (
          <ProfileRow
            icon={<Smartphone />}
            title={strings.getMobileAppOption}
            subtitle={strings.getMobileAppSubtitle}
            onClick={itemClick(events, 'GET_MOBILE_APP')}
          />
        )}
      </ProfileSection>
      {state.isInstagramLinkVisible && (
        <ProfileSection title={strings.socialSection}>
          <ProfileRow
            icon={<InstagramIcon />}
            title={strings.instagram}
            accessory="external"
            onClick={itemClick(events, 'INSTAGRAM')}
          />
        </ProfileSection>
      )}
    </>
  )
}

function AccountDataSection({ state, events }: SectionProps) {
  const { profile: strings } = useMessages()
  const isLoggedIn = state.account.status === 'logged_in'
  return (
    <>
      <ProfileSection title={strings.accountDataSection}>
        <ProfileRow
          icon={<Trash2 />}
          title={strings.deleteProgressOption}
          subtitle={strings.deleteProgressSubtitle}
          onClick={itemClick(events, 'DELETE_PROGRESS')}
        />
        {isLoggedIn && (
          <ProfileRow
            icon={<UserX />}
            title={strings.deleteAccountOption}
            subtitle={strings.deleteAccountSubtitle}
            onClick={itemClick(events, 'DELETE_ACCOUNT')}
          />
        )}
      </ProfileSection>
      {isLoggedIn && (
        <Button
          variant="outline"
          className="self-start"
          onClick={() => {
            events.handleLogoutClick()
          }}
        >
          <LogOut aria-hidden />
          {strings.logout}
        </Button>
      )}
    </>
  )
}

/** The legal links and the app version under the last section, like a site's footer. */
function LegalFooter({ state, events }: SectionProps) {
  const { profile: strings } = useMessages()
  const links: { type: ProfileItemType; label: string }[] = [
    { type: 'PRIVACY_POLICY', label: strings.privacyPolicy },
    { type: 'TERMS', label: strings.termsOfService },
  ]
  if (state.isPrivacyOptionsVisible) links.push({ type: 'PRIVACY_OPTIONS', label: strings.privacyOptions })
  return (
    <footer className="flex flex-col items-center gap-2 pb-4 text-xs text-muted-foreground">
      <ul className="flex flex-wrap justify-center gap-x-4 gap-y-1">
        {links.map((link) => (
          <li key={link.type}>
            <Button
              variant="link"
              size="sm"
              className="h-auto p-0 text-xs font-semibold text-primary"
              onClick={itemClick(events, link.type)}
            >
              {link.label}
            </Button>
          </li>
        ))}
      </ul>
      <p>{strings.appVersion(state.appVersion)}</p>
    </footer>
  )
}

/**
 * The Profile tab: the account, the annotations, Pro, the preferences, support, the app and the account's data, in two
 * columns under the account where there is room. Every row sends its event to the ViewModel, which opens the screen or
 * the link through the shared back stack.
 */
export function ProfileContent({ state, events }: { state: ProfileState | null; events: ProfileEvents }) {
  if (!state) return <LoadingState />
  return (
    // Why: the container, not the window, decides the columns, since the sidebar takes part of the window.
    <div className="@container">
      <div className="mx-auto flex max-w-2xl flex-col gap-5 @3xl:max-w-5xl">
        <ProfileAccountCard account={state.account} events={events} />
        <div className="grid grid-cols-1 items-start gap-5 @3xl:grid-cols-2">
          <div className="flex min-w-0 flex-col gap-5">
            <AnnotationsSection state={state} events={events} />
            <ProSection state={state} events={events} />
            <PreferencesSection state={state} events={events} />
          </div>
          <div className="flex min-w-0 flex-col gap-5">
            <SupportAndAppSections state={state} events={events} />
            <AccountDataSection state={state} events={events} />
          </div>
        </div>
        <LegalFooter state={state} events={events} />
      </div>
      {state.isRatingStoreChooserVisible && <RateStoreDialog events={events} />}
    </div>
  )
}
