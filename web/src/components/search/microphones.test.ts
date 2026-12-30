import { afterEach, describe, expect, it, vi } from 'vitest'

import { acceptsAudioTrack, canPickMicrophone, listMicrophones } from './microphones'

function aDevice(deviceId: string, label: string, groupId = deviceId, kind: MediaDeviceKind = 'audioinput') {
  return { deviceId, label, groupId, kind } as MediaDeviceInfo
}

describe('listMicrophones', () => {
  it('takes the default entry as a mark on one of the real inputs, not as another input', () => {
    const listed = listMicrophones([
      aDevice('default', 'Default - USB Microphone', 'usb'),
      aDevice('built-in', 'MacBook Microphone'),
      aDevice('usb-1', 'USB Microphone', 'usb'),
      aDevice('speaker', 'Speakers', 'built-in', 'audiooutput'),
    ])

    expect(listed).toEqual({
      microphones: [
        { id: 'built-in', name: 'MacBook Microphone' },
        { id: 'usb-1', name: 'USB Microphone' },
      ],
      defaultId: 'usb-1',
    })
  })

  it('takes the first input as the default when the browser marks none', () => {
    expect(listMicrophones([aDevice('a', 'First'), aDevice('b', 'Second')]).defaultId).toBe('a')
  })

  it('lists nothing while the page may not name the inputs', () => {
    expect(listMicrophones([aDevice('', ''), aDevice('b', '')])).toEqual({ microphones: [], defaultId: null })
  })
})

describe('acceptsAudioTrack', () => {
  it('is true where start refuses what is not a track', () => {
    const recognition = {
      start() {
        throw new TypeError('parameter 1 is not of type MediaStreamTrack')
      },
    }

    expect(acceptsAudioTrack(recognition)).toBe(true)
  })

  it('is false where start ignores the argument and only says it already started', () => {
    const recognition = {
      start() {
        throw new DOMException('recognition has already started', 'InvalidStateError')
      },
    }

    expect(acceptsAudioTrack(recognition)).toBe(false)
  })
})

describe('canPickMicrophone', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it.each([
    ['a Mac', 'Mozilla/5.0 (Macintosh; Intel Mac OS X) Chrome', false, true],
    ['a Linux touch laptop', 'Mozilla/5.0 (X11; Linux x86_64) Chrome', false, true],
    ['a Windows tablet', 'Mozilla/5.0 (Windows NT 10.0) Chrome', true, true],
    ['an iPad asking for the desktop site', 'Mozilla/5.0 (Macintosh; Intel Mac OS X) Safari', true, false],
    ['an Android tablet asking for the desktop site', 'Mozilla/5.0 (X11; Linux x86_64) Chrome', true, false],
    ['an Android phone', 'Mozilla/5.0 (Linux; Android 10; K) Chrome', true, false],
  ])('on %s', (_, userAgent, isTouchOnly, expected) => {
    vi.stubGlobal('navigator', { userAgent, mediaDevices: {} })
    vi.stubGlobal('matchMedia', () => ({ matches: isTouchOnly }))

    expect(canPickMicrophone()).toBe(expected)
  })
})
