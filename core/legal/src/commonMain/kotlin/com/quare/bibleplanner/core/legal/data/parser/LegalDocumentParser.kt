package com.quare.bibleplanner.core.legal.data.parser

import com.quare.bibleplanner.core.legal.domain.model.LegalDocument

/*
 * Why: the site's Markdown (www.bibleplanner.app/legal/<page>.<language>.md) into the blocks the UIs draw. Null
 * for what isn't a legal text at all (no front matter: a page of the site, an error); anything inside one that this
 * version doesn't know reads as plain text, so a text the site writes later still shows in an app already installed.
 */
internal fun interface LegalDocumentParser {
    fun parse(markdown: String): LegalDocument?
}
