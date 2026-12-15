package com.quare.bibleplanner.core.image

// Why: the React app reads photos with the browser's own decoder (BrowserReadEncodedImage), never through here.
internal actual fun ByteArray.readUprightImageSize(): Pair<Int, Int>? = null
