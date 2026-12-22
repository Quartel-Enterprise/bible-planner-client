package com.quare.bibleplanner.core.model.route

import com.quare.bibleplanner.core.model.legal.LegalPage
import kotlinx.serialization.Serializable

@Serializable
data class LegalDocumentNavRoute(
    val page: LegalPage,
    // Why: the section a link asked for (/privacy#keep), null for the top of the text.
    val anchor: String?,
) : NavRoute
