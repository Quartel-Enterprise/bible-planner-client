import { renderHook, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { useVoiceRecognition } from './useVoiceRecognition'

/** Chrome's recognizer, with or without the start(track) overload. */
class FakeRecognition {
  static acceptsTrack = true
  static instances: FakeRecognition[] = []
  startedWith: (MediaStreamTrack | undefined)[] = []
  onresult = null
  onerror: ((event: { error: string }) => void) | null = null
  onend = null
  onaudiostart: (() => void) | null = null
  abort = vi.fn()

  constructor() {
    FakeRecognition.instances.push(this)
  }

  start(track?: unknown) {
    if (this.startedWith.length > 0) {
      if (FakeRecognition.acceptsTrack && track) throw new TypeError('not a MediaStreamTrack')
      throw new DOMException('already started', 'InvalidStateError')
    }
    this.startedWith.push(track as MediaStreamTrack | undefined)
  }
}

const stopUsbTrack = vi.fn()
const usbTrack = { stop: stopUsbTrack } as unknown as MediaStreamTrack
const getUserMedia = vi.fn()

function events() {
  return {
    handleVoiceSearchTranscript: vi.fn(),
    handleVoiceSearchResult: vi.fn(),
    handleVoiceSearchFailure: vi.fn(),
    handleMicrophonesAvailable: vi.fn(),
    handlePickedMicrophoneUnavailable: vi.fn(),
  }
}

function onlyRecognition(): FakeRecognition {
  const [recognition] = FakeRecognition.instances
  if (!recognition) throw new Error('No recognition')
  return recognition
}

beforeEach(() => {
  FakeRecognition.acceptsTrack = true
  FakeRecognition.instances = []
  stopUsbTrack.mockReset()
  getUserMedia.mockReset().mockResolvedValue({ getAudioTracks: () => [usbTrack] })
  vi.stubGlobal('SpeechRecognition', FakeRecognition)
  vi.stubGlobal('matchMedia', () => ({ matches: false }))
  vi.stubGlobal('navigator', {
    userAgent: 'Mozilla/5.0 (Macintosh) Chrome',
    mediaDevices: {
      getUserMedia,
      enumerateDevices: () =>
        Promise.resolve([
          { kind: 'audioinput', deviceId: 'built-in', groupId: 'a', label: 'MacBook Microphone' },
          { kind: 'audioinput', deviceId: 'usb', groupId: 'b', label: 'USB Microphone' },
        ]),
    },
  })
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('useVoiceRecognition', () => {
  it('listens on the default microphone and reports the inputs once it is allowed', async () => {
    const sent = events()
    const { result } = renderHook(() => useVoiceRecognition(sent))

    result.current.start('en', null)
    onlyRecognition().onaudiostart?.()

    expect(onlyRecognition().startedWith).toEqual([undefined])
    expect(getUserMedia).not.toHaveBeenCalled()
    await waitFor(() => {
      expect(sent.handleMicrophonesAvailable).toHaveBeenCalledWith(
        ['built-in', 'usb'],
        ['MacBook Microphone', 'USB Microphone'],
        'built-in',
      )
    })
  })

  it('offers no microphones where the browser cannot listen on a chosen one', async () => {
    FakeRecognition.acceptsTrack = false
    const sent = events()
    const { result } = renderHook(() => useVoiceRecognition(sent))

    result.current.start('en', null)
    onlyRecognition().onaudiostart?.()
    await Promise.resolve()

    expect(sent.handleMicrophonesAvailable).not.toHaveBeenCalled()
  })

  it('reports nothing once stopped, as the screen it would report to is gone', async () => {
    const sent = events()
    const { result } = renderHook(() => useVoiceRecognition(sent))

    result.current.start('en', null)
    onlyRecognition().onaudiostart?.()
    result.current.stop()
    await new Promise((resolve) => setTimeout(resolve))

    expect(sent.handleMicrophonesAvailable).not.toHaveBeenCalled()
  })

  it('listens on the picked microphone and lets it go on stop', async () => {
    const { result } = renderHook(() => useVoiceRecognition(events()))

    result.current.start('en', 'usb')

    await waitFor(() => {
      expect(onlyRecognition().startedWith).toEqual([usbTrack])
    })
    expect(getUserMedia).toHaveBeenCalledWith({ audio: { deviceId: { exact: 'usb' } } })
    result.current.stop()
    expect(stopUsbTrack).toHaveBeenCalled()
  })

  it('listens on the default microphone when the picked one is gone', async () => {
    getUserMedia.mockRejectedValue(new DOMException('gone', 'OverconstrainedError'))
    const sent = events()
    const { result } = renderHook(() => useVoiceRecognition(sent))

    result.current.start('en', 'unplugged')

    await waitFor(() => {
      expect(onlyRecognition().startedWith).toEqual([undefined])
    })
    expect(sent.handlePickedMicrophoneUnavailable).toHaveBeenCalled()
  })

  it('listens on the default microphone when the picked track is refused', async () => {
    const sent = events()
    const start = vi.spyOn(FakeRecognition.prototype, 'start')
    start.mockImplementationOnce(() => {
      throw new DOMException('ended', 'InvalidStateError')
    })
    const { result } = renderHook(() => useVoiceRecognition(sent))

    result.current.start('en', 'usb')

    await waitFor(() => {
      expect(FakeRecognition.instances).toHaveLength(2)
    })
    expect(FakeRecognition.instances[1]?.startedWith).toEqual([undefined])
    expect(sent.handlePickedMicrophoneUnavailable).toHaveBeenCalled()
    expect(sent.handleVoiceSearchFailure).not.toHaveBeenCalled()
    start.mockRestore()
  })

  it('lets go of the picked microphone where the browser ignores the track', async () => {
    FakeRecognition.acceptsTrack = false
    const sent = events()
    const { result } = renderHook(() => useVoiceRecognition(sent))

    result.current.start('en', 'usb')

    await waitFor(() => {
      expect(sent.handlePickedMicrophoneUnavailable).toHaveBeenCalled()
    })
    expect(stopUsbTrack).toHaveBeenCalled()
  })

  it('starts nothing when cancelled while the picked microphone opens', async () => {
    const track = { stop: vi.fn() }
    getUserMedia.mockResolvedValue({ getAudioTracks: () => [track] })
    const { result } = renderHook(() => useVoiceRecognition(events()))

    result.current.start('en', 'usb')
    result.current.stop()

    await waitFor(() => {
      expect(track.stop).toHaveBeenCalled()
    })
    expect(onlyRecognition().startedWith).toEqual([])
  })
})
