export interface Microphones {
  readonly microphones: readonly { id: string; name: string }[]
  readonly defaultId: string | null
}

/*
 * Why: on phones and tablets the system routes the microphone (headset, Bluetooth), so there is nothing to pick there.
 */
export function canPickMicrophone(): boolean {
  const { userAgent } = navigator
  if (/Android|iPhone|iPad|iPod/.test(userAgent) || !('mediaDevices' in navigator)) return false
  // Why: iPadOS, and Chrome on large Android tablets, ask for the desktop site as a Mac or a Linux computer would.
  // Why: only a screen with no mouse or trackpad, so a Linux touch laptop keeps the picker.
  return !(/Macintosh|X11; Linux/.test(userAgent) && matchMedia('(hover: none) and (pointer: coarse)').matches)
}

/*
 * Why: whether recognition.start(track) exists can't be asked. Calling start with something that isn't a track, on a
 * recognizer already started, starts nothing: a browser with that overload refuses the argument (TypeError), and one
 * without it ignores it and says it already started (InvalidStateError).
 */
export function acceptsAudioTrack(startedRecognition: { start(audioTrack?: MediaStreamTrack): void }): boolean {
  try {
    startedRecognition.start({} as MediaStreamTrack)
  } catch (error) {
    return error instanceof TypeError
  }
  return false
}

/*
 * Why: Chrome lists the system's default input a second time as "default" (and "communications" on Windows), which
 * would make one microphone look like two; "default" only says which of the real ones it is. Devices without a name are
 * those the page may not use yet.
 */
export function listMicrophones(devices: readonly MediaDeviceInfo[]): Microphones {
  const inputs = devices.filter((device) => device.kind === 'audioinput' && device.deviceId && device.label)
  const real = inputs.filter((device) => device.deviceId !== 'default' && device.deviceId !== 'communications')
  const alias = inputs.find((device) => device.deviceId === 'default')
  const aliased =
    alias &&
    (real.find((device) => device.groupId === alias.groupId && alias.label.endsWith(device.label)) ??
      real.find((device) => alias.label.endsWith(device.label)) ??
      real.find((device) => device.groupId === alias.groupId))
  return {
    microphones: real.map((device) => ({ id: device.deviceId, name: device.label })),
    // Why: without a "default" entry, the browser lists the default input first.
    defaultId: (aliased ?? real[0])?.deviceId ?? null,
  }
}
