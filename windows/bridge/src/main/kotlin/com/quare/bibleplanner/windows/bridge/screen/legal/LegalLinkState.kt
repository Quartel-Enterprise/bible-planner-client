package com.quare.bibleplanner.windows.bridge.screen.legal

import com.quare.bibleplanner.core.model.legal.LegalPage
import kotlinx.serialization.Serializable

/*
 * Why: the app sends it back as it came. url is set for what opens outside of the app, page for the other legal text,
 * and anchor alone for a section of the one being read.
 */
@Serializable
internal data class LegalLinkState(
    val url: String?,
    val page: LegalPage?,
    val anchor: String?,
)
