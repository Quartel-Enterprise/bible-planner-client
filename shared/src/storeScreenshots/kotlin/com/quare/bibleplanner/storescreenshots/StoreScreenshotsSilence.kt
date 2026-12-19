package com.quare.bibleplanner.storescreenshots

private const val SAMPLE_RATE = 8_000
private const val AUDIO_SECONDS = 300
private const val HEADER_SIZE = 44
private const val FORMAT_SIZE = 16
private const val SILENCE: Byte = -128

// Why: a WAV of 8-bit mono samples at their middle value, the smallest file every platform's player takes.
internal fun createSilentAudio(): ByteArray {
    val sampleCount = SAMPLE_RATE * AUDIO_SECONDS
    val header = "RIFF".encodeToByteArray() + createLittleEndian(HEADER_SIZE - 8 + sampleCount) +
        "WAVEfmt ".encodeToByteArray() + createLittleEndian(FORMAT_SIZE) + byteArrayOf(1, 0, 1, 0) +
        createLittleEndian(SAMPLE_RATE) + createLittleEndian(SAMPLE_RATE) + byteArrayOf(1, 0, 8, 0) +
        "data".encodeToByteArray() + createLittleEndian(sampleCount)
    return header + ByteArray(sampleCount) { SILENCE }
}

private fun createLittleEndian(value: Int): ByteArray =
    ByteArray(Int.SIZE_BYTES) { index -> (value shr (index * Byte.SIZE_BITS)).toByte() }
