import { Mic } from 'lucide-react'

import { useMessages } from '@/i18n/I18nProvider'
import { isSpeechRecognitionSupported } from './speechRecognition'

/** The microphone at the end of an empty search field, only in a browser that can recognize speech. */
export function VoiceSearchButton({ onClick }: { onClick: () => void }) {
  const strings = useMessages().books
  if (!isSpeechRecognitionSupported()) return null
  return (
    <button
      type="button"
      aria-label={strings.voiceSearch}
      onClick={onClick}
      className="inline-flex size-7 items-center justify-center rounded-full text-muted-foreground outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
    >
      <Mic aria-hidden className="size-4" />
    </button>
  )
}
