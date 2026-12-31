package com.quare.bibleplanner.core.covers.data.datasource

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.covers.data.model.CoverDirectory
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray

internal class FileCoverStore(
    private val directory: CoverDirectory,
    private val compressor: CoverTextCompressor,
    private val dispatcher: CoroutineDispatcher,
) : CoverStore {
    override suspend fun readTextOrNull(path: String): String? = suspendRunCatching {
        withContext(dispatcher) {
            toFile(path)
                .takeIf(SystemFileSystem::exists)
                ?.let { file -> SystemFileSystem.source(file).buffered().use { it.readByteArray() } }
                ?.let(compressor::toText)
        }
    }.onFailure { error -> Logger.w(error) { "The cover file $path can't be read" } }.getOrNull()

    // Why: written beside its place and moved there whole, so a write cut short never replaces a good file.
    override suspend fun writeText(
        path: String,
        text: String,
    ) {
        withContext(dispatcher) {
            val file = toFile(path)
            val partialFile = Path("$file$PARTIAL_EXTENSION")
            val bytes = compressor.toCompressedBytes(text)
            file.parent?.let(SystemFileSystem::createDirectories)
            suspendRunCatching {
                SystemFileSystem.sink(partialFile).buffered().use { it.write(bytes) }
                SystemFileSystem.atomicMove(
                    source = partialFile,
                    destination = file,
                )
            }.onFailure {
                // Why: a full storage is what most often cuts a write, and what it wrote would keep filling it.
                suspendRunCatching { deleteRecursively(partialFile) }
            }.getOrThrow()
        }
    }

    override suspend fun delete(path: String) {
        withContext(dispatcher) { deleteRecursively(toFile(path)) }
    }

    override suspend fun deleteFoldersExcept(folder: String?) {
        withContext(dispatcher) {
            SystemFileSystem
                .list(directory.path)
                .filter { it.name != folder && SystemFileSystem.metadataOrNull(it)?.isDirectory == true }
                .forEach(::deleteRecursively)
        }
    }

    private fun deleteRecursively(path: Path) {
        if (SystemFileSystem.metadataOrNull(path)?.isDirectory == true) {
            SystemFileSystem.list(path).forEach(::deleteRecursively)
        }
        SystemFileSystem.delete(
            path = path,
            mustExist = false,
        )
    }

    private fun toFile(path: String): Path = Path(directory.path, "$path$COMPRESSED_EXTENSION")

    private companion object {
        const val COMPRESSED_EXTENSION = ".z"
        const val PARTIAL_EXTENSION = ".part"
    }
}
