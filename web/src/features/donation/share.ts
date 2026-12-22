import { canWebShare, webShare } from '@/lib/webShare'

/** The image of the PIX QR code, as a file the Web Share API can hand to another app. */
function qrCodeFile(image: Uint8Array): File {
  // Why: a copy, backed by a plain ArrayBuffer as a File part must be.
  return new File([new Uint8Array(image)], 'pix-qr-code.png', { type: 'image/png' })
}

/** Whether the browser can open its share sheet at all; without it the dialog offers no share button. */
export function canShare(): boolean {
  return canWebShare()
}

/*
 * Why: the other UIs share the QR code's image with the message through the system share sheet; the web does the same
 * through the Web Share API, with the image where the browser takes files and the message alone otherwise.
 */
export async function shareQrCode(message: string, image: Uint8Array | null): Promise<void> {
  const files = image ? [qrCodeFile(image)] : []
  const canShareFiles = files.length > 0 && typeof navigator.canShare === 'function' && navigator.canShare({ files })
  const data: ShareData = canShareFiles ? { text: message, files } : { text: message }
  await webShare(data, 'the PIX QR code')
}
