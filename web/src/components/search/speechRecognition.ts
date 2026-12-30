/*
 * Why: TypeScript's DOM library types the Web Speech API's events but not the recognizer itself, which Chrome and
 * Safari still ship as webkitSpeechRecognition; this is the part of it the Books and Episodes searches use.
 */
export interface BrowserSpeechRecognition {
  lang: string
  interimResults: boolean
  continuous: boolean
  maxAlternatives: number
  onresult: ((event: SpeechRecognitionEvent) => void) | null
  onerror: ((event: SpeechRecognitionErrorEvent) => void) | null
  onend: (() => void) | null
  onaudiostart: (() => void) | null
  /** Recent Chrome listens on the given track instead of the default microphone; others ignore it. */
  start(audioTrack?: MediaStreamTrack): void
  abort(): void
}

type SpeechRecognitionConstructor = new () => BrowserSpeechRecognition

function speechRecognitionConstructor(): SpeechRecognitionConstructor | undefined {
  const scope = globalThis as unknown as {
    SpeechRecognition?: SpeechRecognitionConstructor
    webkitSpeechRecognition?: SpeechRecognitionConstructor
  }
  return scope.SpeechRecognition ?? scope.webkitSpeechRecognition
}

/** Whether this browser can recognize speech: the microphone button only shows where it can. */
export function isSpeechRecognitionSupported(): boolean {
  return speechRecognitionConstructor() !== undefined
}

export function createSpeechRecognition(): BrowserSpeechRecognition | null {
  const Recognition = speechRecognitionConstructor()
  return Recognition ? new Recognition() : null
}
