package com.quare.bibleplanner.feature.read.domain.usecase

// Why: only the Windows app downloads the version by itself for the first reading; the others ask for a tap.
fun interface IsFirstReadingDownloadAutomatic {
    operator fun invoke(): Boolean
}
