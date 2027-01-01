package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.core.episodes.domain.usecase.GetEpisodeBookSlug
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile

/*
 * Why: the books' covers of the captures, which the app downloads from a server only its real users reach: the files
 * scripts/store-screenshots/prepare-pictures.mjs put beside the episodes' pictures. They are still, so two runs draw the
 * same image. The series' covers need no file here: a still one is the series' picture (StoreScreenshotsEpisodes).
 */
internal fun createStoreScreenshotsCoversModule(picturesDirectory: String): Module = module {
    single<CoverRepository> {
        StoreScreenshotsCovers(
            directory = "$picturesDirectory/book-covers",
            getBookSlug = get(),
        )
    }
    factory<ObserveCoverAnimationsEnabled> { ObserveCoverAnimationsEnabled { flowOf(false) } }
}

private class StoreScreenshotsCovers(
    private val directory: String,
    private val getBookSlug: GetEpisodeBookSlug,
) : CoverRepository {
    override fun observeCover(
        bookId: BookId,
        kind: CoverKind,
    ): Flow<CoverAnimation?> = flow {
        // Why: read where the flow is collected, on the store's dispatcher, not on the thread that asks for it.
        emit(if (kind == CoverKind.BOOK) readCover(getBookSlug(bookId)) else null)
    }

    override fun observeVerses(bookId: BookId): Flow<BookCoverVerses?> = flowOf(null)

    override suspend fun refresh() {
        // Why: the files are already there.
    }

    private fun readCover(slug: String): CoverAnimation = CoverAnimation(
        coloredJson = readText("$slug.json"),
        greyJson = readText("$slug.grey.json"),
    )

    // Why: a cover that isn't there would leave its book's icon in the listing, with nothing to say so.
    @OptIn(ExperimentalForeignApi::class)
    private fun readText(name: String): String = checkNotNull(
        NSString.stringWithContentsOfFile(
            path = "$directory/$name",
            encoding = NSUTF8StringEncoding,
            error = null,
        ),
    ) { "No cover at $directory/$name: run scripts/store-screenshots/prepare-pictures.mjs" }
}
