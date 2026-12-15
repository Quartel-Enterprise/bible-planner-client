package com.quare.bibleplanner.core.image

import java.io.ByteArrayInputStream
import javax.imageio.ImageIO

/*
 * Why: the JVM target only runs the tests and the agent CLI, so it reads the formats javax.imageio knows (PNG, JPEG,
 * not WebP) and leaves out the EXIF turn the app's own platforms apply.
 */
internal actual fun ByteArray.readUprightImageSize(): Pair<Int, Int>? = runCatching {
    ImageIO.createImageInputStream(ByteArrayInputStream(this)).use { input ->
        val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull() ?: return@use null
        try {
            reader.input = input
            (reader.getWidth(0) to reader.getHeight(0)).takeIf { (width, height) -> width > 0 && height > 0 }
        } finally {
            reader.dispose()
        }
    }
}.getOrNull()
