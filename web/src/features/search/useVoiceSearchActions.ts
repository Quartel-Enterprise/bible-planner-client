import { useAction, type Watch } from '@/bridge/usePresenter'
import { useVoiceRecognition, type VoiceRecognitionEvents } from './useVoiceRecognition'

/** A presenter whose ViewModel asks the browser to listen and to stop: BooksPresenter or EpisodesPresenter. */
export interface VoiceRecognitionPresenter extends VoiceRecognitionEvents {
  observeVoiceRecognition(
    onStart: (languageTag: string, microphoneId: string | null | undefined) => void,
    onStop: () => void,
  ): Watch
}

/** Runs the browser's recognizer when the tab's ViewModel asks, and reports to it what it heard. */
export function useVoiceSearchActions(presenter: VoiceRecognitionPresenter | null) {
  const voiceRecognition = useVoiceRecognition(presenter)
  useAction(
    presenter,
    // Why: a request asks to listen, in its language and on its microphone; null asks to stop.
    (p, onAction: (request: { languageTag: string; microphoneId: string | null } | null) => void) =>
      p.observeVoiceRecognition(
        (languageTag, microphoneId) => {
          onAction({ languageTag, microphoneId: microphoneId ?? null })
        },
        () => {
          onAction(null)
        },
      ),
    (request) => {
      if (request === null) voiceRecognition.stop()
      else voiceRecognition.start(request.languageTag, request.microphoneId)
    },
  )
}
