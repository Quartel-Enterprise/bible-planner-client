/**
 * The bytes the shared library hands over (a Kotlin ByteArray, an Int8Array) as the Uint8Array over a plain
 * ArrayBuffer a Blob takes, without copying them.
 */
export function toUint8Array(bytes: Int8Array): Uint8Array<ArrayBuffer> {
  return new Uint8Array(bytes.buffer as ArrayBuffer, bytes.byteOffset, bytes.byteLength)
}

/*
 * Why: a data URL needs no revoking, so the image survives StrictMode's second effect run, and the QR code is a few
 * kilobytes. Encoded in chunks, so no call gets more arguments than the engine takes.
 */
export function pngDataUrl(image: Uint8Array): string {
  const chunkSize = 0x8000
  let binary = ''
  for (let start = 0; start < image.length; start += chunkSize) {
    binary += String.fromCharCode(...image.subarray(start, start + chunkSize))
  }
  return `data:image/png;base64,${btoa(binary)}`
}
