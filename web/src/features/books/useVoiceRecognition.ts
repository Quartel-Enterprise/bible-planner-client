import { useEffect, useRef } from 'react'

import { createSpeechRecognition, type BrowserSpeechRecognition } from './speechRecognition'

/** The events the browser's recognizer reports to the books' ViewModel. */
export interface VoiceRecognitionEvents {
  handleVoiceSearchTranscript(transcript: string): void
  handleVoiceSearchResult(transcript: string): void
  handleVoiceSearchFailure(failure: string): void
}

/*
 * Why: no microphone, or a language the browser can't listen in, would fail every retry the same way, so the sheet
 * closes instead of offering one.
 */
function failureOf(error: string): string {
  if (error === 'not-allowed' || error === 'service-not-allowed') return 'microphone_denied'
  if (error === 'audio-capture' || error === 'language-not-supported') return 'unavailable'
  return 'not_understood'
}

/*
 * Why: the ViewModel decides when to listen (a tap on the microphone, or Try again) and when to stop (Cancel); this
 * runs the browser's recognizer in between and reports what it heard. A session that ends without a final result
 * reports an empty one, which the ViewModel shows as "didn't catch that".
 */
export function useVoiceRecognition(events: VoiceRecognitionEvents | null) {
  const recognitionRef = useRef<BrowserSpeechRecognition | null>(null)
  // Why: leaving the Books tab mid-session turns the microphone off.
  useEffect(
    () => () => {
      recognitionRef.current?.abort()
      recognitionRef.current = null
    },
    [],
  )

  const stop = () => {
    const recognition = recognitionRef.current
    recognitionRef.current = null
    recognition?.abort()
  }

  /** languageTag is the app language the ViewModel sends ("en", "pt-BR", "es"), the one the book names use. */
  const start = (languageTag: string) => {
    stop()
    const recognition = createSpeechRecognition()
    if (!recognition || !events) {
      events?.handleVoiceSearchFailure('unavailable')
      return
    }
    let hasReported = false
    // Why: a session can end, or fail, without marking what it heard as final; what it showed is still the answer.
    let lastTranscript = ''
    recognition.lang = languageTag
    recognition.interimResults = true
    recognition.continuous = false
    recognition.maxAlternatives = 1
    // Why: a stopped session's late callbacks must not reach the one that replaced it.
    const isCurrent = () => recognitionRef.current === recognition
    recognition.onresult = (event) => {
      if (!isCurrent()) return
      // Why: a browser may split a name like "Song of Songs" into several results of one utterance.
      const transcript = Array.from(event.results, (result) => result[0]?.transcript ?? '').join('')
      if (event.results[event.results.length - 1]?.isFinal) {
        hasReported = true
        recognitionRef.current = null
        events.handleVoiceSearchResult(transcript)
      } else {
        lastTranscript = transcript
        events.handleVoiceSearchTranscript(transcript)
      }
    }
    recognition.onerror = (event) => {
      // Why: aborted is the recognizer being stopped on purpose, after Cancel or a new start.
      if (!isCurrent() || event.error === 'aborted') return
      hasReported = true
      recognitionRef.current = null
      const failure = failureOf(event.error)
      if (lastTranscript && failure === 'not_understood') events.handleVoiceSearchResult(lastTranscript)
      else events.handleVoiceSearchFailure(failure)
    }
    recognition.onend = () => {
      if (recognitionRef.current !== recognition) return
      recognitionRef.current = null
      if (!hasReported) events.handleVoiceSearchResult(lastTranscript)
    }
    recognitionRef.current = recognition
    try {
      recognition.start()
    } catch (error) {
      // Why: a start the browser refuses fires no error event, which would leave "Listening…" open.
      recognitionRef.current = null
      const isDenied = error instanceof DOMException && error.name === 'NotAllowedError'
      events.handleVoiceSearchFailure(isDenied ? 'microphone_denied' : 'not_understood')
    }
  }

  return { start, stop }
}
