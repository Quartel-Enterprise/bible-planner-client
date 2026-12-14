package com.quare.bibleplanner.feature.releasenotes.data.datasource

import bibleplanner.feature.release_notes.generated.files.BundledFiles
import com.quare.bibleplanner.core.utils.ioDispatcher
import com.quare.bibleplanner.core.utils.jsonreader.JsonResourceReader
import com.quare.bibleplanner.feature.releasenotes.data.mapper.PlatformReleaseNotesMapper
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import kotlinx.coroutines.withContext

/*
 * Why: the notes the build was packed with, shown while the device has no feed saved: offline on a first launch, or
 * before the site publishes one. They carry no date, which only the feed tells.
 */
internal class FileBundledReleaseNotesDataSource(
    private val jsonResourceReader: JsonResourceReader,
    private val platformReleaseNotesMapper: PlatformReleaseNotesMapper,
) : BundledReleaseNotesDataSource {
    override suspend fun readReleaseNotes(language: String): List<ReleaseNoteModel> = withContext(ioDispatcher) {
        val releaseNotes = jsonResourceReader.read<Map<String, Map<String, List<String>>>>(
            path = "release_notes/$language.json",
            readBytes = BundledFiles::readBytes,
        )
        platformReleaseNotesMapper.mapToPlatformChanges(releaseNotes).map { (version, changes) ->
            ReleaseNoteModel(
                version = version,
                changes = changes,
                dateRepresentation = null,
            )
        }
    }
}
