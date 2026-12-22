package com.quare.bibleplanner.core.legal.di

import com.quare.bibleplanner.core.legal.data.model.LegalTextDirectory
import com.quare.bibleplanner.core.utils.createDirectoryExcludedFromBackup
import kotlinx.io.files.Path

internal fun createLegalTextDirectory(parent: String): LegalTextDirectory {
    val path = Path(parent, LEGAL_TEXTS_DIRECTORY)
    createDirectoryExcludedFromBackup(path.toString())
    return LegalTextDirectory(path)
}
