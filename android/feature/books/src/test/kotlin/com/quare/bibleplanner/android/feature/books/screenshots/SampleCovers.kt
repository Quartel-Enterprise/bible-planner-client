package com.quare.bibleplanner.android.feature.books.screenshots

import com.quare.bibleplanner.android.designsystem.cover.CoverCompositionStore
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import java.io.File

/*
 * Why: the covers scripts/store-screenshots/prepare-pictures.mjs brings from a private repository. A checkout without them,
 * CI's, draws the books with their icons.
 */
internal class SampleCovers(
    slugs: Map<BookId, String>,
) {
    private val directory = File(
        checkNotNull(System.getProperty(PICTURES_DIRECTORY_PROPERTY)) {
            "$PICTURES_DIRECTORY_PROPERTY is not set: configurePlayStoreScreenshots sets it"
        },
        COVERS_DIRECTORY,
    )
    val isPrepared: Boolean = directory.isDirectory

    // Why: read and parsed where it is asked for, since the capture doesn't wait for another thread.
    val store = CoverCompositionStore(
        observeCover = { bookId, _ -> flowOf(readCover(slugs.getValue(bookId))) },
        dispatcher = Dispatchers.Unconfined,
    )

    private fun readCover(slug: String): CoverAnimation = CoverAnimation(
        coloredJson = File(directory, "$slug.json").readText(),
        greyJson = File(directory, "$slug.grey.json").readText(),
    )

    private companion object {
        const val PICTURES_DIRECTORY_PROPERTY = "playArt.episodesDir"
        const val COVERS_DIRECTORY = "book-covers"
    }
}
