package com.quare.bibleplanner.core.episodes.data.datasource

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeStorageException
import com.quare.bibleplanner.core.episodes.data.exception.storeEpisodeFile
import com.quare.bibleplanner.core.episodes.data.model.EpisodeDownloadDirectory
import io.ktor.http.decodeURLPart
import io.ktor.http.encodeURLPath
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.Sink
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemPathSeparator
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlin.random.Random

internal class EpisodeDownloadFileStoreImpl(
    private val directory: EpisodeDownloadDirectory,
    private val dispatcher: CoroutineDispatcher,
) : EpisodeDownloadFileStore {
    override val isSupported: Boolean = directory.path != null

    // Why: a folder's name may hold spaces (macOS's "Application Support"), which a file URL must encode.
    private val rootUrl: String by lazy { FILE_SCHEME + requireRoot().toUrlPath().encodeURLPath() + "/" }

    override fun toFileUrl(relativePath: String): String = rootUrl + relativePath.encodeURLPath()

    override fun toFilePath(relativePath: String): String = toPath(relativePath).toString()

    override fun toRelativePathOrNull(fileUrl: String): String? =
        fileUrl.takeIf { url -> url.startsWith(rootUrl) }?.removePrefix(rootUrl)?.decodeURLPart()

    override suspend fun hasFile(relativePath: String): Boolean = onDisk {
        SystemFileSystem.exists(toPath(relativePath))
    }

    override suspend fun readTextOrNull(relativePath: String): String? = onDisk {
        val path = toPath(relativePath)
        if (SystemFileSystem.exists(path)) SystemFileSystem.source(path).buffered().use { it.readString() } else null
    }

    override suspend fun writeText(
        relativePath: String,
        text: String,
    ) {
        writeFile(relativePath) { sink -> storeEpisodeFile { sink.writeString(text) } }
    }

    // Why: a file is written beside its place and moved there whole, so a download cut short never looks complete.
    override suspend fun writeFile(
        relativePath: String,
        write: suspend (Sink) -> Unit,
    ) {
        withContext(dispatcher) {
            val path = toPath(relativePath)
            // Why: two languages of an episode may write the same shared picture at once, each to its own .part.
            val partialPath =
                Path("$path.${Random.nextLong().toULong().toString(PARTIAL_NAME_RADIX)}$PARTIAL_EXTENSION")
            storeEpisodeFile { path.parent?.let(SystemFileSystem::createDirectories) }
            val sink = storeEpisodeFile { SystemFileSystem.sink(partialPath).buffered() }
            try {
                write(sink)
                // Why: the last buffered bytes are flushed on close, so a full disk can surface only there.
                storeEpisodeFile { sink.close() }
                storeEpisodeFile {
                    SystemFileSystem.atomicMove(
                        source = partialPath,
                        destination = path,
                    )
                }
            } catch (throwable: Throwable) {
                runCatching { sink.close() }
                deleteQuietly(partialPath)
                throw throwable
            }
        }
    }

    override suspend fun writeResumableFile(
        relativePath: String,
        write: suspend (Long, (Boolean) -> Sink) -> Unit,
    ) {
        withContext(dispatcher) {
            val path = toPath(relativePath)
            val partialPath = Path("$path$RESUMABLE_EXTENSION")
            storeEpisodeFile { path.parent?.let(SystemFileSystem::createDirectories) }
            val keptBytes = storeEpisodeFile { SystemFileSystem.metadataOrNull(partialPath)?.size ?: 0L }
            var sink: Sink? = null
            try {
                write(keptBytes) { isAppended ->
                    sink?.let(::closeQuietly)
                    storeEpisodeFile { SystemFileSystem.sink(partialPath, isAppended).buffered() }
                        .also { opened -> sink = opened }
                }
                val written = checkNotNull(sink) { "The episode file $relativePath was never written" }
                storeEpisodeFile { written.close() }
                storeEpisodeFile {
                    SystemFileSystem.atomicMove(
                        source = partialPath,
                        destination = path,
                    )
                }
            } catch (exception: EpisodeStorageException) {
                // Why: bytes the disk failed to take can't be trusted to resume from.
                sink?.let(::closeQuietly)
                deleteQuietly(partialPath)
                throw exception
            } catch (throwable: Throwable) {
                // Why: closing writes out the bytes already received; the caller removes them if it gives up.
                sink?.let(::closeQuietly)
                throw throwable
            }
        }
    }

    override suspend fun sizeOf(relativePath: String): Long = onDisk { calculateSize(toPath(relativePath)) }

    override suspend fun fetchChildren(relativePath: String): List<String> = onDisk {
        val path = toPath(relativePath)
        if (SystemFileSystem.metadataOrNull(path)?.isDirectory == true) {
            SystemFileSystem.list(path).map(Path::name)
        } else {
            emptyList()
        }
    }

    // Why: a download cut short by the app being killed leaves its .part file, which no cleanup would reach.
    override suspend fun deletePartialFiles(keptFolders: Set<String>) {
        onDisk {
            deletePartialFilesIn(
                path = requireRoot(),
                keptFolders = keptFolders.map(::toPath).toSet(),
                isKept = false,
            )
        }
    }

    override suspend fun delete(relativePath: String) {
        onDisk { deleteRecursively(toPath(relativePath)) }
    }

    // Why: the folder itself stays, with the flags the platform set on it (kept out of backups on Apple).
    override suspend fun deleteAll() {
        onDisk {
            val root = requireRoot()
            if (SystemFileSystem.exists(root)) SystemFileSystem.list(root).forEach(::deleteRecursively)
        }
    }

    private suspend fun <T> onDisk(block: () -> T): T = withContext(dispatcher) { storeEpisodeFile(block) }

    private fun calculateSize(path: Path): Long {
        val metadata = SystemFileSystem.metadataOrNull(path) ?: return 0L
        if (!metadata.isDirectory) return metadata.size
        return SystemFileSystem.list(path).sumOf(::calculateSize)
    }

    private fun deletePartialFilesIn(
        path: Path,
        keptFolders: Set<Path>,
        isKept: Boolean,
    ) {
        val metadata = SystemFileSystem.metadataOrNull(path) ?: return
        val isResumable = path.name.endsWith(RESUMABLE_EXTENSION)
        if (metadata.isDirectory) {
            SystemFileSystem.list(path).forEach { child ->
                deletePartialFilesIn(
                    path = child,
                    keptFolders = keptFolders,
                    isKept = isKept || path in keptFolders,
                )
            }
        } else if (path.name.endsWith(PARTIAL_EXTENSION) || (isResumable && !isKept)) {
            SystemFileSystem.delete(
                path = path,
                mustExist = false,
            )
        }
    }

    private fun deleteRecursively(path: Path) {
        val metadata = SystemFileSystem.metadataOrNull(path) ?: return
        if (metadata.isDirectory) SystemFileSystem.list(path).forEach(::deleteRecursively)
        SystemFileSystem.delete(
            path = path,
            mustExist = false,
        )
    }

    // Why: a cleanup failure must not hide the download error or the cancellation it cleans up after.
    private fun deleteQuietly(path: Path) {
        try {
            SystemFileSystem.delete(
                path = path,
                mustExist = false,
            )
        } catch (exception: IOException) {
            Logger.w(exception) { "Could not delete the partial episode file $path" }
        }
    }

    private fun closeQuietly(sink: Sink) {
        try {
            sink.close()
        } catch (exception: IOException) {
            Logger.w(exception) { "Could not close the partial episode file" }
        }
    }

    // Why: a relative path from a timeline must never climb out of the downloads folder, even through a \ on Windows.
    private fun toPath(relativePath: String): Path {
        val segments = relativePath
            .split(URL_SEPARATOR, SystemPathSeparator)
            .filter { segment -> segment.isNotEmpty() && segment != CURRENT_DIRECTORY }
        require(PARENT_DIRECTORY !in segments) { "The episode path $relativePath leaves its folder" }
        return Path(requireRoot(), *segments.toTypedArray())
    }

    // Why: a Windows path (C:\Users\...) has backslashes and no leading slash, so its drive would be read as the host.
    private fun Path.toUrlPath(): String {
        val path = toString().replace(SystemPathSeparator, URL_SEPARATOR)
        return if (path.startsWith(URL_SEPARATOR)) path else URL_SEPARATOR + path
    }

    private fun requireRoot(): Path = checkNotNull(directory.path) { "Episode downloads aren't supported here" }

    private companion object {
        const val FILE_SCHEME = "file://"
        const val URL_SEPARATOR = '/'
        const val PARTIAL_EXTENSION = ".part"
        const val RESUMABLE_EXTENSION = ".resume"
        const val PARTIAL_NAME_RADIX = 36
        const val CURRENT_DIRECTORY = "."
        const val PARENT_DIRECTORY = ".."
    }
}
