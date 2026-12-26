package com.quare.bibleplanner.windows.bridge.screen.profile

import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import kotlin.io.encoding.Base64

// Why: a photo picked and not uploaded yet has no address, so it crosses as its own bytes.
internal fun AvatarSource.toPhotoUrl(): String? = when (this) {
    is AvatarSource.Remote -> url
    is AvatarSource.Pending -> "data:image/jpeg;base64,${Base64.encode(bytes)}"
    AvatarSource.None -> null
}
