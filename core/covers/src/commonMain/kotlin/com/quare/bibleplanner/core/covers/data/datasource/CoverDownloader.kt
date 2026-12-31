package com.quare.bibleplanner.core.covers.data.datasource

import com.quare.bibleplanner.core.covers.data.dto.SavedCoversDto
import com.quare.bibleplanner.core.covers.data.mapper.BOOK_COVERS_PACK_PATH
import com.quare.bibleplanner.core.covers.data.mapper.COVERS_INDEX_PATH
import com.quare.bibleplanner.core.covers.data.mapper.CoverGreyMaker
import com.quare.bibleplanner.core.covers.data.mapper.SERIES_COVERS_PACK_PATH
import com.quare.bibleplanner.core.covers.data.mapper.decodeCoversIndex
import com.quare.bibleplanner.core.covers.data.mapper.hasGreyCopy
import com.quare.bibleplanner.core.covers.data.mapper.toPath
import com.quare.bibleplanner.core.covers.data.model.CoverKey
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

// Why: writes the files of a version beside the current one. What it returns is what the device then has of it.
internal class CoverDownloader(
    private val remote: CoversRemoteDataSource,
    private val locator: CoverFilesLocator,
    private val library: CoverLibrary,
    private val greyMaker: CoverGreyMaker,
    private val json: Json,
) {
    // Why: a new version comes with everything the device had of the one before, or a cover would go back to an icon.
    suspend fun downloadVersion(
        version: String,
        previous: SavedCoversDto?,
        checkedAt: Long,
    ): SavedCoversDto {
        val indexJson = remote.fetchText(
            location = locator.getLocation(version),
            path = COVERS_INDEX_PATH,
        )
        val books = json.decodeCoversIndex(indexJson).keys.toList()
        library.saveIndex(
            version = version,
            indexJson = indexJson,
        )
        downloadPack(
            version = version,
            kind = CoverKind.BOOK,
            books = books,
        )
        val hasSeriesCovers = previous?.hasSeriesCovers == true
        if (hasSeriesCovers) {
            downloadPack(
                version = version,
                kind = CoverKind.SERIES,
                books = books,
            )
        }
        val headerBooks = previous?.headerBooks.orEmpty().filter(books::contains)
        headerBooks.forEach { book ->
            downloadHeader(
                version = version,
                book = book,
            )
        }
        return SavedCoversDto(
            version = version,
            checkedAt = checkedAt,
            hasBookCovers = true,
            hasSeriesCovers = hasSeriesCovers,
            headerBooks = headerBooks,
        )
    }

    suspend fun downloadMissing(
        version: String,
        key: CoverKey,
    ) {
        when (key.kind) {
            CoverKind.BOOK, CoverKind.SERIES -> {
                val index = checkNotNull(library.readIndexOrNull(version)) { "The covers' index is gone" }
                downloadPack(
                    version = version,
                    kind = key.kind,
                    books = index.keys.toList(),
                )
            }

            CoverKind.BOOK_HEADER -> downloadHeader(
                version = version,
                book = key.book,
            )
        }
    }

    private suspend fun downloadPack(
        version: String,
        kind: CoverKind,
        books: List<String>,
    ) {
        var lineCount = 0
        remote.fetchLines(
            location = locator.getLocation(version),
            path = if (kind == CoverKind.SERIES) SERIES_COVERS_PACK_PATH else BOOK_COVERS_PACK_PATH,
            onLine = { line ->
                val book = checkNotNull(books.getOrNull(lineCount)) { "A pack has more covers than the index" }
                lineCount += 1
                saveCover(
                    version = version,
                    key = CoverKey(
                        kind = kind,
                        book = book,
                    ),
                    lottieJson = line,
                )
            },
        )
        // Why: a stream cut between two lines ends like a whole one.
        check(lineCount == books.size) { "The pack ended after $lineCount of ${books.size} covers" }
    }

    private suspend fun downloadHeader(
        version: String,
        book: String,
    ) {
        val key = CoverKey(
            kind = CoverKind.BOOK_HEADER,
            book = book,
        )
        saveCover(
            version = version,
            key = key,
            lottieJson = remote.fetchText(
                location = locator.getLocation(version),
                path = key.toPath(),
            ),
        )
    }

    // Why: parsed for every kind, so a file that arrived cut, or an error page, fails here and never reaches a player.
    private suspend fun saveCover(
        version: String,
        key: CoverKey,
        lottieJson: String,
    ) {
        val lottie = json.parseToJsonElement(lottieJson)
        check(lottie is JsonObject) { "The cover of ${key.book} isn't a Lottie file" }
        library.saveCover(
            version = version,
            key = key,
            cover = CoverAnimation(
                coloredJson = lottieJson,
                greyJson = if (key.kind.hasGreyCopy) greyMaker.createGrey(lottie) else null,
            ),
        )
    }
}
