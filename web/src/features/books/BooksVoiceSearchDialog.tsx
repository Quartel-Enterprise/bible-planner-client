import { Mic } from 'lucide-react'

import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogTitle } from '@/components/ui/dialog'
import { useMessages } from '@/i18n/I18nProvider'
import type { BooksEvents, BooksState } from './model'

/*
 * Why: the voice search's sheet, drawn from the ViewModel's state: listening with what it understood so far, or
 * "didn't catch that" with a retry. A blocked microphone has no settings page the web can open, so its dialog only
 * says where to allow it.
 */
export function BooksVoiceSearchDialog({ state, events }: { state: BooksState; events: BooksEvents }) {
  const strings = useMessages().books
  if (state.voiceSearch === 'microphone_denied') {
    return (
      <AlertDialog
        open
        onOpenChange={(isOpen) => {
          if (!isOpen) events.handleMicrophoneDeniedDismiss()
        }}
      >
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>{strings.microphoneDeniedTitle}</AlertDialogTitle>
            <AlertDialogDescription>{strings.microphoneDeniedMessage}</AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            {/* Why: the action closes the dialog, which onOpenChange reports once, as Escape does. */}
            <AlertDialogAction>{strings.microphoneDeniedDismiss}</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    )
  }
  if (state.voiceSearch !== 'listening' && state.voiceSearch !== 'not_understood') return null
  const isNotUnderstood = state.voiceSearch === 'not_understood'
  return (
    <Dialog
      open
      onOpenChange={(isOpen) => {
        if (!isOpen) events.handleVoiceSearchCancel()
      }}
    >
      <DialogContent className="flex flex-col items-center gap-3 text-center">
        <span className="flex size-[72px] items-center justify-center rounded-full bg-primary text-primary-foreground">
          <Mic aria-hidden className="size-8" />
        </span>
        <DialogTitle className="text-sm font-semibold text-muted-foreground">
          {isNotUnderstood ? strings.voiceNotUnderstood : strings.voiceListening}
        </DialogTitle>
        {isNotUnderstood ? (
          <p aria-live="polite">{strings.voiceNotUnderstoodMessage}</p>
        ) : (
          state.voiceTranscript && (
            <p aria-live="polite" className="text-2xl leading-8">
              “{state.voiceTranscript}”
            </p>
          )
        )}
        <DialogDescription>{strings.voiceHint}</DialogDescription>
        <div className="flex gap-2">
          <Button
            variant="ghost"
            onClick={() => {
              events.handleVoiceSearchCancel()
            }}
          >
            {strings.voiceCancel}
          </Button>
          {isNotUnderstood && (
            <Button
              onClick={() => {
                events.handleVoiceSearchRetry()
              }}
            >
              {strings.voiceRetry}
            </Button>
          )}
        </div>
      </DialogContent>
    </Dialog>
  )
}
