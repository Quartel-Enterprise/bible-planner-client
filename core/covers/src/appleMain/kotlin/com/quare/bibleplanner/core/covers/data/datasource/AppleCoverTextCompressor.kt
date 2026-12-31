package com.quare.bibleplanner.core.covers.data.datasource

import com.quare.bibleplanner.core.utils.toByteArray
import com.quare.bibleplanner.core.utils.toNSData
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDataCompressionAlgorithmZlib
import platform.Foundation.compressedDataUsingAlgorithm
import platform.Foundation.decompressedDataUsingAlgorithm

@OptIn(ExperimentalForeignApi::class)
internal class AppleCoverTextCompressor : CoverTextCompressor {
    override fun toCompressedBytes(text: String): ByteArray = checkNotNull(
        text.encodeToByteArray().toNSData().compressedDataUsingAlgorithm(
            algorithm = NSDataCompressionAlgorithmZlib,
            error = null,
        ),
    ) { "The cover can't be compressed" }.toByteArray()

    override fun toText(bytes: ByteArray): String = checkNotNull(
        bytes.toNSData().decompressedDataUsingAlgorithm(
            algorithm = NSDataCompressionAlgorithmZlib,
            error = null,
        ),
    ) { "The cover can't be decompressed" }.toByteArray().decodeToString()
}
