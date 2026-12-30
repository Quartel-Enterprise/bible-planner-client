import { Loader2 } from 'lucide-react'

import { LegalLink } from '@/components/LegalLink'
import { LoadingState } from '@/components/LoadingState'
import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { LoginMessages } from '@/i18n/messages'
import { keyedLookup } from '@/lib/keyed'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { loginErrorText, providerButtonClassName } from './format'
import { isSigningIn, type LoginEvents, type LoginLinks, type LoginState } from './model'
import { ProviderLogo } from './ProviderLogo'

/** A provider's button label; a key Kotlin adds later shows as it is. */
function providerLabel(provider: string, strings: LoginMessages): string {
  return keyedLookup(strings.continueWith, provider, provider)
}

/** A test account's button label; a key Kotlin adds later shows as it is. */
function testAccountLabel(account: string, strings: LoginMessages): string {
  return keyedLookup(strings.testAccount, account, account)
}

/*
 * Why: every sign-in button is off while one sign-in runs, since starting a provider's sends the page to its OAuth
 * page and a second start, or a test account's sign-in, would race it.
 */
function ProviderButtons({ state, events }: { state: LoginState; events: LoginEvents }) {
  const { login: strings } = useMessages()
  const { loadingProvider } = state
  return (
    <div className="flex flex-col gap-3">
      {state.providers.map((provider) => {
        const isLoading = provider === loadingProvider
        return (
          <Button
            key={provider}
            variant="outline"
            className={cn('h-10 w-full gap-2.5', providerButtonClassName(provider))}
            disabled={isSigningIn(state)}
            aria-busy={isLoading}
            onClick={() => {
              events.handleProviderClick(provider)
            }}
          >
            {isLoading ? <Loader2 aria-hidden className="size-5 animate-spin" /> : <ProviderLogo provider={provider} />}
            {providerLabel(provider, strings)}
          </Button>
        )
      })}
    </div>
  )
}

// Why: only the dev server that has the test accounts' secret lists any, so the people who use the app never see these.
function TestAccountButtons({ state, events }: { state: LoginState; events: LoginEvents }) {
  const { login: strings } = useMessages()
  if (state.testAccounts.length === 0) return null
  return (
    <div className="flex flex-col gap-3">
      {state.testAccounts.map((account) => {
        const isLoading = account === state.loadingTestAccount
        return (
          <Button
            key={account}
            variant="secondary"
            className="h-10 w-full gap-2.5"
            disabled={isSigningIn(state)}
            aria-busy={isLoading}
            onClick={() => {
              events.handleTestAccountClick(account)
            }}
          >
            {isLoading && <Loader2 aria-hidden className="size-5 animate-spin" />}
            {testAccountLabel(account, strings)}
          </Button>
        )
      })}
    </div>
  )
}

/**
 * The login sheet: a button per sign-in provider, the error of the last try, the terms it accepts and a way out. It
 * stays open until the ViewModel pops it (Not now, the X, Escape), and a sign-in leaves the page for the provider's.
 */
export function LoginContent({
  state,
  links,
  events,
}: {
  state: LoginState | null
  links: LoginLinks
  events: LoginEvents
}) {
  const { login: strings } = useMessages()
  // Why: each way out pops the back stack once it lands, so a second one would pop the screen below too.
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.title}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      {state ? <ProviderButtons state={state} events={events} /> : <LoadingState />}
      {state && <TestAccountButtons state={state} events={events} />}
      {state?.error && (
        <p role="alert" className="text-center text-sm text-destructive">
          {loginErrorText(state.error, strings)}
        </p>
      )}
      <p className="text-center text-xs text-muted-foreground">
        {strings.termsBefore}
        <LegalLink href={links.termsOfServiceUrl}>{strings.termsOfService}</LegalLink>
        {strings.termsBetween}
        <LegalLink href={links.privacyPolicyUrl}>{strings.privacyPolicy}</LegalLink>
        {strings.termsAfter}
      </p>
      <Button
        variant="ghost"
        className="self-center text-muted-foreground"
        onClick={() => {
          once(() => {
            events.handleNotNow()
          })
        }}
      >
        {strings.notNow}
      </Button>
    </SheetDialog>
  )
}
