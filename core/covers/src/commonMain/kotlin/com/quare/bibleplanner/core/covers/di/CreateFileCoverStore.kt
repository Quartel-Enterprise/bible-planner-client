package com.quare.bibleplanner.core.covers.di

import com.quare.bibleplanner.core.covers.data.datasource.CoverStore
import com.quare.bibleplanner.core.covers.data.datasource.CoverTextCompressor
import com.quare.bibleplanner.core.covers.data.datasource.FileCoverStore
import com.quare.bibleplanner.core.covers.data.model.CoverDirectory
import com.quare.bibleplanner.core.utils.ioDispatcher
import kotlinx.io.files.Path

internal fun createFileCoverStore(
    parent: String,
    compressor: CoverTextCompressor,
): CoverStore = FileCoverStore(
    directory = CoverDirectory(Path(parent, COVERS_DIRECTORY)),
    compressor = compressor,
    dispatcher = ioDispatcher,
)
