package com.quare.bibleplanner.core.verseannotations.fake

import com.quare.bibleplanner.core.provider.room.dao.VerseNoteDao
import com.quare.bibleplanner.core.verseannotations.data.datasource.InMemoryNoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.datasource.NoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteDrawingCodec
import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteStrokeMapper
import com.quare.bibleplanner.core.verseannotations.data.mapper.SyncTimestampMapper
import com.quare.bibleplanner.core.verseannotations.data.sync.NoteDrawingRemoteStore
import com.quare.bibleplanner.core.verseannotations.data.sync.NoteDrawingSyncRequests
import com.quare.bibleplanner.core.verseannotations.data.sync.NoteDrawingTransfer
import io.github.jan.supabase.storage.storage

internal fun createNoteDrawingTransfer(
    supabase: RecordingSupabaseClient,
    verseNoteDao: VerseNoteDao = FakeVerseNoteDao(),
    fileStore: NoteDrawingFileStore = InMemoryNoteDrawingFileStore(),
    requests: NoteDrawingSyncRequests = NoteDrawingSyncRequests(),
    now: Long = 0L,
): NoteDrawingTransfer = NoteDrawingTransfer(
    verseNoteDao = verseNoteDao,
    fileStore = fileStore,
    remoteStore = createNoteDrawingRemoteStore(supabase),
    codec = NoteDrawingCodec(NoteStrokeMapper()),
    syncTimestampMapper = SyncTimestampMapper(),
    requests = requests,
    currentTimestampProvider = { now },
)

internal fun createNoteDrawingRemoteStore(supabase: RecordingSupabaseClient): NoteDrawingRemoteStore =
    NoteDrawingRemoteStore(
        bucketApi = supabase.client.storage.from("note-drawings"),
        supabaseClient = supabase.client,
    )
