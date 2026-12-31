package com.quare.bibleplanner.core.covers.di

import com.quare.bibleplanner.core.covers.data.datasource.AppleCoverTextCompressor
import com.quare.bibleplanner.core.covers.data.datasource.CoverStore
import com.quare.bibleplanner.core.utils.createDirectoryExcludedFromBackup
import kotlinx.io.files.Path

internal fun createAppleCoverStore(parent: String): CoverStore {
    createDirectoryExcludedFromBackup(Path(parent, COVERS_DIRECTORY).toString())
    return createFileCoverStore(
        parent = parent,
        compressor = AppleCoverTextCompressor(),
    )
}
