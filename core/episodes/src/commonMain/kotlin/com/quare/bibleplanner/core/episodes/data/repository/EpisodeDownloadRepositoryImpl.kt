package com.quare.bibleplanner.core.episodes.data.repository

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeDownloadFileStore
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeFilesDownloader
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeOfflineSource
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodePendingDownloadStore
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeSeriesFetcher
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodesRemoteDataSource
import com.quare.bibleplanner.core.episodes.data.dto.EpisodePendingDownloadDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.dto.TimelineDto
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeStorageException
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeFailureMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeMediaBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeUrlBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.SeriesMapper
import com.quare.bibleplanner.core.episodes.data.mapper.findThumbnailUrlOrNull
import com.quare.bibleplanner.core.episodes.data.model.PODCASTS_FOLDER
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.dao.EpisodeDownloadDao
import com.quare.bibleplanner.core.provider.room.entity.EpisodeDownloadEntity
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.ktor.http.Url
import io.ktor.http.decodeURLPart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/*
 * Why: the files keep the versioned folder the server publishes them under (podcasts/<book>/<NN>/v<k>), so the
 * scene pictures every language shares are downloaded once, and a corrected episode never overwrites an older one.
 */
internal class EpisodeDownloadRepositoryImpl(
    private val dao: EpisodeDownloadDao,
    private val pendingStore: EpisodePendingDownloadStore,
    private val fileStore: EpisodeDownloadFileStore,
    private val remoteDataSource: EpisodesRemoteDataSource,
    private val filesDownloader: EpisodeFilesDownloader,
    private val seriesFetcher: EpisodeSeriesFetcher,
    private val seriesMapper: SeriesMapper,
    private val accessRequester: EpisodeAccessRequester,
    private val mediaBuilder: EpisodeMediaBuilder,
    private val urlBuilder: EpisodeUrlBuilder,
    private val bookSlugMapper: BookSlugMapper,
    private val languageMapper: EpisodeLanguageMapper,
    private val failureMapper: EpisodeFailureMapper,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val json: Json,
) : EpisodeDownloadRepository,
    EpisodeOfflineSource {
    private val logger = Logger.withTag(LOG_TAG)

    // Why: how many downloads are writing into each version folder, which a failed or deleted one must leave alone.
    private val activeBasePaths = MutableStateFlow<Map<String, Int>>(emptyMap())

    // Why: a folder is counted in use and removed under one lock, so no download writes into one being removed.
    private val folderMutex = Mutex()

    override val isSupported: Boolean get() = fileStore.isSupported

    // Why: every grant points at podcasts/<book>/<NN>/v<k>; only folders of that shape are saved or swept.
    private val basePathShape = Regex("^$PODCASTS_FOLDER/[^/]+/[^/]+/v\\d+$")

    // Why: the shared pictures count once per version folder, with whichever of its languages is left.
    override fun observeDownloadedBookIds(): Flow<Set<BookId>> = dao
        .observeAll()
        .map { rows -> rows.mapNotNull { row -> toModelOrNull(row)?.key?.bookId }.toSet() }
        .distinctUntilChanged()

    override fun observeDownloads(): Flow<List<EpisodeDownloadModel>> = dao.observeAll().map { rows ->
        val countedBasePaths = mutableSetOf<String>()
        rows.mapNotNull { row ->
            toModelOrNull(row)?.copy(
                sizeBytes = calculateSize(
                    row = row,
                    isSharedCounted = !countedBasePaths.add(row.basePath),
                ),
            )
        }
    }

    override suspend fun download(
        key: EpisodeDownloadKeyModel,
        onProgress: (Float) -> Unit,
    ): EpisodeDownloadResultModel {
        if (!isSupported) return EpisodeDownloadResultModel.Failed(EpisodeFailureModel.UNAVAILABLE)
        return suspendRunCatching {
            downloadFiles(
                key = key,
                onProgress = onProgress,
            )
        }.fold(
            onSuccess = EpisodeDownloadResultModel::Success,
            onFailure = { throwable ->
                val result = if (throwable is EpisodeStorageException) {
                    logger.w(throwable) { "No room to download the episode" }
                    EpisodeDownloadResultModel.NoStorage
                } else {
                    EpisodeDownloadResultModel.Failed(failureMapper.toFailure(throwable))
                }
                /*
                 * Why: a download that failed must not leave files no row lets the person delete, so it gives up what
                 * it kept; one that lost the connection keeps them and resumes once it's back, as a stopped one does.
                 */
                if (result != EpisodeDownloadResultModel.Failed(EpisodeFailureModel.NO_CONNECTION)) {
                    withContext(NonCancellable) { discardInterrupted(key) }
                }
                result
            },
        )
    }

    override suspend fun delete(key: EpisodeDownloadKeyModel) {
        val book = bookSlugMapper.toSlug(key.bookId)
        val language = languageMapper.toTag(key.language)
        val row = dao.find(
            book = book,
            episode = key.episode,
            language = language,
        ) ?: return
        dao.delete(
            book = book,
            episode = key.episode,
            language = language,
        )
        // Why: the row is gone, so files a disk error kept are an orphan the next launch removes, not a crash.
        suspendRunCatching {
            deleteFiles(
                basePath = row.basePath,
                languageTag = language,
                ownDownloads = 0,
            )
            if (dao.getAll().none { download -> download.book == book }) fileStore.delete(buildSeriesPath(book))
        }.onFailure { throwable -> logger.w(throwable) { "Could not remove the files of the deleted download" } }
    }

    override suspend fun fetchInterrupted(): List<EpisodeDownloadKeyModel> {
        if (!isSupported) return emptyList()
        return pendingStore.getAll().mapNotNull { row ->
            val key = toKeyOrNull(
                book = row.book,
                episode = row.episode,
                language = row.language,
            )
            val download = dao.find(
                book = row.book,
                episode = row.episode,
                language = row.language,
            )
            // Why: an unknown book or language never downloads again, and a kept one stopped right after its row.
            if (key == null || (download != null && download.basePath == row.basePath)) {
                pendingStore.delete(
                    book = row.book,
                    episode = row.episode,
                    language = row.language,
                )
                null
            } else {
                key
            }
        }
    }

    // Why: a disk that can't be read leaves nothing to resume, rather than a failure on the application's scope.
    override suspend fun isInterrupted(key: EpisodeDownloadKeyModel): Boolean = isSupported &&
        suspendRunCatching { findPending(key) != null }
            .onFailure { throwable -> logger.w(throwable) { "Could not read the stopped download" } }
            .getOrDefault(false)

    // Why: files a disk error kept are an orphan the next launch removes, not a crash.
    override suspend fun discardInterrupted(key: EpisodeDownloadKeyModel) {
        if (!isSupported) return
        suspendRunCatching {
            val pending = findPending(key) ?: return
            deletePending(key)
            val basePath = pending.basePath ?: return
            deleteUnkeptFiles(
                book = pending.book,
                episode = pending.episode,
                languageTag = pending.language,
                basePath = basePath,
                ownDownloads = 0,
            )
        }.onFailure { throwable -> logger.w(throwable) { "Could not remove the files of the stopped download" } }
    }

    override suspend fun removeOrphans() {
        if (!isSupported) return
        suspendRunCatching {
            // Why: a download the app stopped in the middle keeps its folder and bytes, since it resumes from them.
            val pendingFolders = pendingStore
                .getAll()
                .mapNotNull { row -> row.basePath?.let { basePath -> basePath to "$basePath/${row.language}" } }
            fileStore.deletePartialFiles(keptFolders = pendingFolders.map { (_, folder) -> folder }.toSet())
            // Why: a row whose book or language the app no longer knows is never listed, so nothing else removes it.
            val (rows, unknownRows) = dao.getAll().partition { row -> toModelOrNull(row) != null }
            unknownRows.forEach { row ->
                dao.delete(
                    book = row.book,
                    episode = row.episode,
                    language = row.language,
                )
            }
            val basePaths = rows.map(EpisodeDownloadEntity::basePath).toSet() +
                pendingFolders.map { (basePath, _) -> basePath }
            val languageFolders = rows.map { row -> "${row.basePath}/${row.language}" }.toSet() +
                pendingFolders.map { (_, folder) -> folder }
            findVersionFolders().forEach { versionFolder ->
                // Why: a folder not shaped as the server publishes one isn't the app's to judge, so it stays.
                if (!basePathShape.matches(versionFolder)) return@forEach
                if (versionFolder !in basePaths) {
                    fileStore.delete(versionFolder)
                } else {
                    // Why: only language folders are owned by a row; the pictures' folder is named by the timeline.
                    fileStore
                        .fetchChildren(versionFolder)
                        .filter { child -> languageMapper.fromTag(child) != null }
                        .map { child -> "$versionFolder/$child" }
                        .filter { folder -> folder !in languageFolders }
                        .forEach { folder -> fileStore.delete(folder) }
                }
            }
            val books = rows.map(EpisodeDownloadEntity::book).toSet()
            fileStore
                .fetchChildren(SERIES_DIRECTORY)
                .filter { fileName -> fileName.removeSuffix(SERIES_EXTENSION) !in books }
                .forEach { fileName -> fileStore.delete("$SERIES_DIRECTORY/$fileName") }
        }.onFailure { throwable -> logger.w(throwable) { "Could not remove the files no download owns" } }
    }

    private suspend fun findVersionFolders(): List<String> = fileStore
        .fetchChildren(PODCASTS_FOLDER)
        .map { book -> "$PODCASTS_FOLDER/$book" }
        .flatMap { book -> fileStore.fetchChildren(book).map { episode -> "$book/$episode" } }
        .flatMap { episode -> fileStore.fetchChildren(episode).map { version -> "$episode/$version" } }

    override suspend fun deleteAll() {
        dao.deleteAll()
        if (!isSupported) return
        // Why: with no row left, files a disk error kept are orphans the next launch removes, not a crash.
        suspendRunCatching { fileStore.deleteAll() }
            .onFailure { throwable -> logger.w(throwable) { "Could not remove the downloaded files" } }
    }

    override suspend fun findMediaOrNull(
        bookId: BookId,
        episode: Int,
        language: Language,
        fetchPublishedVersion: suspend () -> Int?,
    ): EpisodeMediaModel? {
        if (!isSupported) return null
        val languageTag = languageMapper.toTag(language)
        val row = dao.find(
            book = bookSlugMapper.toSlug(bookId),
            episode = episode,
            language = languageTag,
        ) ?: return null
        val publishedVersion = fetchPublishedVersion()
        if (publishedVersion != null && publishedVersion != row.version) return null
        val languageDirectory = "${row.basePath}/$languageTag/"
        val timeline = fileStore
            .readTextOrNull(languageDirectory + TIMELINE_FILE)
            ?.let(::decodeTimelineOrNull)
        val media = timeline?.let { dto ->
            mediaBuilder.build(
                dto = dto,
                languageDirectory = fileStore.toFileUrl(languageDirectory),
                // Why: a file on the device needs no grant, so it never has to be asked for again.
                expiresAtEpochMillis = Long.MAX_VALUE,
                audioFilePath = null,
                signUrl = { url -> url },
            )
        }
        val audioPath = media?.audioUrl?.let(fileStore::toRelativePathOrNull)
        if (media == null || audioPath == null || !fileStore.hasFile(audioPath)) {
            // Why: the system or the person may have removed the files; the episode then streams again.
            logger.w { "The download of $bookId $episode $languageTag lost its files" }
            delete(
                EpisodeDownloadKeyModel(
                    bookId = bookId,
                    episode = episode,
                    language = language,
                ),
            )
            return null
        }
        return media.copy(audioFilePath = fileStore.toFilePath(audioPath))
    }

    override suspend fun discardMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ) {
        delete(
            EpisodeDownloadKeyModel(
                bookId = bookId,
                episode = episode,
                language = language,
            ),
        )
    }

    override suspend fun findSeriesOrNull(bookSlug: String): SeriesDto? {
        if (!isSupported) return null
        val text = fileStore.readTextOrNull(buildSeriesPath(bookSlug)) ?: return null
        return try {
            json.decodeFromString(SeriesDto.serializer(), text)
        } catch (exception: SerializationException) {
            logger.w(exception) { "Unreadable downloaded series of $bookSlug" }
            null
        }
    }

    private suspend fun downloadFiles(
        key: EpisodeDownloadKeyModel,
        onProgress: (Float) -> Unit,
    ): EpisodeDownloadModel {
        val book = bookSlugMapper.toSlug(key.bookId)
        val languageTag = languageMapper.toTag(key.language)
        val pending = findPending(key)
        val startedAtEpochMillis = pending?.startedAtEpochMillis ?: currentTimestampProvider.getCurrentTimestamp()
        // Why: saved before anything is asked for, so a download the app is closed in resumes on the next launch.
        pendingStore.upsert(
            EpisodePendingDownloadDto(
                book = book,
                episode = key.episode,
                language = languageTag,
                basePath = pending?.basePath,
                startedAtEpochMillis = startedAtEpochMillis,
            ),
        )
        val grant = accessRequester.requestGrant(
            bookId = key.bookId,
            episode = key.episode,
            language = key.language,
        )
        val series = seriesFetcher.fetchSeries(book)
        val version = series.episodes.find { episode -> episode.number == key.episode }?.version
            ?: throw EpisodeDownloadException(NOT_FOUND_STATUS)
        val baseUrl = grant.baseUrl.trimEnd('/') + "/"
        val basePath = Url(baseUrl).encodedPath.trim('/').decodeURLPart()
        // Why: an empty folder would put the episode's files at the root, where deleting it deletes every download.
        check(basePathShape.matches(basePath)) { "The episode grant points at an unexpected folder $basePath" }
        val languageDirectory = urlBuilder.buildLanguageDirectory(
            baseUrl = baseUrl,
            languageTag = languageTag,
        )
        val timelineUrl = urlBuilder.resolve(
            directory = languageDirectory,
            relativePath = TIMELINE_FILE,
        )
        val timelineText = remoteDataSource.downloadText(
            filesDownloader.sign(
                url = timelineUrl,
                grant = grant,
            ),
        )
        val files = mediaBuilder.buildFileUrls(
            dto = json.decodeFromString(TimelineDto.serializer(), timelineText),
            languageDirectory = languageDirectory,
        )
        val pendingBasePath = pending?.basePath
        // Why: the episode was corrected since the download stopped, so the bytes kept for the older one are useless.
        if (pendingBasePath != null && pendingBasePath != basePath) {
            deleteUnkeptFiles(
                book = book,
                episode = key.episode,
                languageTag = languageTag,
                basePath = pendingBasePath,
                ownDownloads = 0,
            )
        }
        pendingStore.upsert(
            EpisodePendingDownloadDto(
                book = book,
                episode = key.episode,
                language = languageTag,
                basePath = basePath,
                startedAtEpochMillis = startedAtEpochMillis,
            ),
        )
        folderMutex.withLock {
            activeBasePaths.update { current -> current + (basePath to (current[basePath] ?: 0) + 1) }
        }
        try {
            val sizeBytes = filesDownloader.downloadAll(
                files = files,
                listedThumbnailUrl = seriesMapper
                    .toModel(
                        bookId = key.bookId,
                        dto = series,
                    ).findThumbnailUrlOrNull(
                        episode = key.episode,
                        language = key.language,
                    ),
                languageTag = languageTag,
                baseUrl = baseUrl,
                basePath = basePath,
                grant = grant,
                onProgress = onProgress,
            )
            val timelinePath = "$basePath/$languageTag/$TIMELINE_FILE"
            fileStore.writeText(
                relativePath = timelinePath,
                text = timelineText,
            )
            fileStore.writeText(
                relativePath = buildSeriesPath(book),
                text = json.encodeToString(SeriesDto.serializer(), series),
            )
            val entity = EpisodeDownloadEntity(
                book = book,
                episode = key.episode,
                language = languageTag,
                version = version,
                basePath = basePath,
                sizeBytes = sizeBytes + fileStore.sizeOf(timelinePath),
                downloadedAtEpochMillis = currentTimestampProvider.getCurrentTimestamp(),
            )
            dao.upsert(entity)
            deletePending(key)
            return EpisodeDownloadModel(
                key = key,
                version = version,
                sizeBytes = entity.sizeBytes,
                downloadedAtEpochMillis = entity.downloadedAtEpochMillis,
            )
        } finally {
            activeBasePaths.update { current ->
                val count = (current[basePath] ?: 0) - 1
                if (count > 0) current + (basePath to count) else current - basePath
            }
        }
    }

    private suspend fun deleteUnkeptFiles(
        book: String,
        episode: Int,
        languageTag: String,
        basePath: String,
        ownDownloads: Int,
    ) {
        val isKept = dao
            .find(
                book = book,
                episode = episode,
                language = languageTag,
            )?.basePath == basePath
        if (!isKept) {
            deleteFiles(
                basePath = basePath,
                languageTag = languageTag,
                ownDownloads = ownDownloads,
            )
        }
    }

    private suspend fun findPending(key: EpisodeDownloadKeyModel): EpisodePendingDownloadDto? = pendingStore.find(
        book = bookSlugMapper.toSlug(key.bookId),
        episode = key.episode,
        language = languageMapper.toTag(key.language),
    )

    private suspend fun deletePending(key: EpisodeDownloadKeyModel) {
        pendingStore.delete(
            book = bookSlugMapper.toSlug(key.bookId),
            episode = key.episode,
            language = languageMapper.toTag(key.language),
        )
    }

    /*
     * Why: the pictures are shared by every language of the episode, so they go only with its last language, and
     * never while another language of it is still downloading into the folder (ownDownloads is the caller's own).
     */
    private suspend fun deleteFiles(
        basePath: String,
        languageTag: String,
        ownDownloads: Int,
    ) {
        // Why: another language stopped in the middle resumes into this folder, pictures included; read before the lock.
        val isFolderPending = pendingStore.getAll().any { pending ->
            pending.basePath == basePath && pending.language != languageTag
        }
        folderMutex.withLock {
            val isFolderInUse = (activeBasePaths.value[basePath] ?: 0) > ownDownloads
            if (dao.countWithBasePath(basePath) == 0 && !isFolderInUse && !isFolderPending) {
                fileStore.delete(basePath)
            } else {
                fileStore.delete("$basePath/$languageTag")
            }
        }
    }

    private fun decodeTimelineOrNull(text: String): TimelineDto? = try {
        json.decodeFromString(TimelineDto.serializer(), text)
    } catch (exception: SerializationException) {
        logger.w(exception) { "Unreadable downloaded timeline" }
        null
    }

    // Why: measured on the device, so the pictures of a deleted language move to one still downloaded.
    private suspend fun calculateSize(
        row: EpisodeDownloadEntity,
        isSharedCounted: Boolean,
    ): Long {
        if (!isSupported) return row.sizeBytes
        return suspendRunCatching {
            val languageSize = fileStore.sizeOf("${row.basePath}/${row.language}")
            if (isSharedCounted) {
                languageSize
            } else {
                val languageFoldersSize = fileStore
                    .fetchChildren(row.basePath)
                    .filter { child -> languageMapper.fromTag(child) != null }
                    .sumOf { child -> fileStore.sizeOf("${row.basePath}/$child") }
                languageSize + fileStore.sizeOf(row.basePath) - languageFoldersSize
            }
        }.getOrElse { row.sizeBytes }
    }

    private fun toKeyOrNull(
        book: String,
        episode: Int,
        language: String,
    ): EpisodeDownloadKeyModel? {
        val bookId = bookSlugMapper.fromSlug(book) ?: return null
        val knownLanguage = languageMapper.fromTag(language) ?: return null
        return EpisodeDownloadKeyModel(
            bookId = bookId,
            episode = episode,
            language = knownLanguage,
        )
    }

    private fun toModelOrNull(entity: EpisodeDownloadEntity): EpisodeDownloadModel? {
        val key = toKeyOrNull(
            book = entity.book,
            episode = entity.episode,
            language = entity.language,
        ) ?: return null
        return EpisodeDownloadModel(
            key = key,
            version = entity.version,
            sizeBytes = entity.sizeBytes,
            downloadedAtEpochMillis = entity.downloadedAtEpochMillis,
        )
    }

    private fun buildSeriesPath(bookSlug: String): String = "$SERIES_DIRECTORY/$bookSlug$SERIES_EXTENSION"

    private companion object {
        const val LOG_TAG = "EpisodeDownloads"
        const val TIMELINE_FILE = "timeline.json"
        const val SERIES_DIRECTORY = "series"
        const val SERIES_EXTENSION = ".json"
        const val NOT_FOUND_STATUS = 404
    }
}
