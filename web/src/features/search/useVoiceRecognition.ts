import { useEffect, useRef } from 'react'

import { acceptsAudioTrack, canPickMicrophone, listMicrophones } from './microphones'
import { createSpeechRecognition, type BrowserSpeechRecognition } from './speechRecognition'

/** The events the browser's recognizer reports to the tab's ViewModel (the Books or the Episodes one). */
export interface VoiceRecognitionEvents {
  handleVoiceSearchTranscript(transcript: string): void
  handleVoiceSearchResult(transcript: string): void
  handleVoiceSearchFailure(failure: string): void
  handleMicrophonesAvailable(ids: string[], names: string[], defaultId: string | null): void
  handlePickedMicrophoneUnavailable(): void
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

/** The chosen input's track, or null when that input is gone, so the browser listens on the default one. */
async function openMicrophone(microphoneId: string): Promise<MediaStreamTrack | null> {
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: { deviceId: { exact: microphoneId } } })
    return stream.getAudioTracks()[0] ?? null
  } catch (error) {
    if (error instanceof DOMException && error.name === 'NotAllowedError') throw error
    return null
  }
}

async function reportMicrophones(events: VoiceRecognitionEvents, isCurrent: () => boolean) {
  let devices: MediaDeviceInfo[]
  try {
    devices = await navigator.mediaDevices.enumerateDevices()
  } catch {
    // Why: without the list there is no picker, and voice search listens all the same.
    return
  }
  // Why: leaving the tab meanwhile disposes the presenter the events go to.
  if (!isCurrent()) return
  const { microphones, defaultId } = listMicrophones(devices)
  events.handleMicrophonesAvailable(
    microphones.map((microphone) => microphone.id),
    microphones.map((microphone) => microphone.name),
    defaultId,
  )
}

/*
 * Why: the ViewModel decides when to listen (a tap on the microphone, or Try again) and when to stop (Cancel); this
 * runs the browser's recognizer in between and reports what it heard. A session that ends without a final result
 * reports an empty one, which the ViewModel shows as "didn't catch that".
 */
export function useVoiceRecognition(events: VoiceRecognitionEvents | null) {
  const recognitionRef = useRef<BrowserSpeechRecognition | null>(null)
  /** The chosen microphone's track: it keeps the input on until it is stopped. */
  const trackRef = useRef<MediaStreamTrack | null>(null)

  /** Lets go of the current session and its microphone, without stopping a recognizer that ends by itself. */
  const release = () => {
    recognitionRef.current = null
    trackRef.current?.stop()
    trackRef.current = null
  }

  const stop = () => {
    const recognition = recognitionRef.current
    release()
    recognition?.abort()
  }

  // Why: leaving the tab mid-session turns the microphone off.
  const stopRef = useRef(stop)
  useEffect(() => {
    stopRef.current = stop
  })
  useEffect(
    () => () => {
      stopRef.current()
    },
    [],
  )

  /**
   * languageTag is the app language the ViewModel sends ("en", "pt-BR", "es"), the one the book names use, and
   * microphoneId the input picked before on this browser, if any.
   */
  const start = (languageTag: string, microphoneId: string | null) => {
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
    // Why: only a browser that can listen on a chosen input offers the choice.
    let canListenOnTrack = false
    recognition.onaudiostart = () => {
      // Why: the inputs are only named once the microphone is allowed, which this event confirms.
      if (isCurrent() && canListenOnTrack) void reportMicrophones(events, isCurrent)
    }
    recognition.onresult = (event) => {
      if (!isCurrent()) return
      // Why: a browser may split a name like "Song of Songs" into several results of one utterance.
      const transcript = Array.from(event.results, (result) => result[0]?.transcript ?? '').join('')
      if (event.results[event.results.length - 1]?.isFinal) {
        hasReported = true
        release()
        events.handleVoiceSearchResult(transcript)
      } else {
        lastTranscript = transcript
        events.handleVoiceSearchTranscript(transcript)
      }
    }
    recognition.onerror = (event) => {
      // Why: aborted is the recognizer being stopped on purpose, after Cancel or a new start.
      if (!isCurrent() || event.error === 'aborted') return
      // Why: a chosen microphone that can't be captured falls back to the default one instead of closing the sheet.
      if (event.error === 'audio-capture' && trackRef.current) {
        events.handlePickedMicrophoneUnavailable()
        start(languageTag, null)
        return
      }
      hasReported = true
      release()
      const failure = failureOf(event.error)
      if (lastTranscript && failure === 'not_understood') events.handleVoiceSearchResult(lastTranscript)
      else events.handleVoiceSearchFailure(failure)
    }
    recognition.onend = () => {
      if (!isCurrent()) return
      release()
      if (!hasReported) events.handleVoiceSearchResult(lastTranscript)
    }
    // Why: a start the browser refuses fires no error event, which would leave "Listening…" open.
    const fail = (error: unknown) => {
      release()
      const isDenied = error instanceof DOMException && error.name === 'NotAllowedError'
      events.handleVoiceSearchFailure(isDenied ? 'microphone_denied' : 'not_understood')
    }
    // Why: this session goes on with the default microphone, and the sheet says so.
    const letGoOfPickedMicrophone = () => {
      trackRef.current?.stop()
      trackRef.current = null
      events.handlePickedMicrophoneUnavailable()
    }
    const listen = (track: MediaStreamTrack | null) => {
      try {
        if (track) recognition.start(track)
        else recognition.start()
      } catch (error) {
        // Why: a track that ended (unplugged just now) is refused, which the default microphone isn't.
        if (track && !(error instanceof DOMException && error.name === 'NotAllowedError')) {
          letGoOfPickedMicrophone()
          start(languageTag, null)
        } else fail(error)
        return
      }
      canListenOnTrack = canPickMicrophone() && acceptsAudioTrack(recognition)
      // Why: a browser that ignored the track listens on the default input, so the picked one need not stay on.
      if (track && !canListenOnTrack) letGoOfPickedMicrophone()
    }
    recognitionRef.current = recognition
    if (!microphoneId || !canPickMicrophone()) {
      listen(null)
      return
    }
    openMicrophone(microphoneId).then(
      (track) => {
        // Why: cancelled, or started again, while the microphone was opening.
        if (!isCurrent()) {
          track?.stop()
          return
        }
        if (!track) events.handlePickedMicrophoneUnavailable()
        trackRef.current = track
        listen(track)
      },
      (error: unknown) => {
        if (isCurrent()) fail(error)
      },
    )
  }

  return { start, stop }
}
