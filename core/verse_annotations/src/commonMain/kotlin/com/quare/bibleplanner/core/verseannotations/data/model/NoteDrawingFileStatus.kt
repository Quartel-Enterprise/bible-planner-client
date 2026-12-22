package com.quare.bibleplanner.core.verseannotations.data.model

internal enum class NoteDrawingFileStatus(
    val key: String,
) {
    STORED("stored"),
    PENDING_UPLOAD("pending"),

    // Why: a cleared drawing leaves an empty file, or an offline clear would forget to remove the account's object.
    PENDING_REMOVAL("removed"),
}
