package com.quare.bibleplanner.core.covers.data.datasource

import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

internal class GzipCoverTextCompressor : CoverTextCompressor {
    override fun toCompressedBytes(text: String): ByteArray = ByteArrayOutputStream()
        .also { output -> GZIPOutputStream(output).bufferedWriter().use { it.write(text) } }
        .toByteArray()

    override fun toText(bytes: ByteArray): String =
        GZIPInputStream(bytes.inputStream()).bufferedReader().use { it.readText() }
}
