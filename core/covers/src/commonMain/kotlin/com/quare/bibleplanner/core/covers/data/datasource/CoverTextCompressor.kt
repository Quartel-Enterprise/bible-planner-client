package com.quare.bibleplanner.core.covers.data.datasource

internal interface CoverTextCompressor {
    fun toCompressedBytes(text: String): ByteArray

    fun toText(bytes: ByteArray): String
}
