package com.quare.bibleplanner.core.legal.domain.usecase

/*
 * Why: from the launch on, and whenever the app's language changes, both legal texts are brought up to date in the
 * language they are read in, so they open offline too. A failure is left for the screen, which tries again.
 */
fun interface PrefetchLegalDocuments {
    suspend operator fun invoke()
}
