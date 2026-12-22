package com.quare.bibleplanner.core.verseannotations.domain.model

enum class NoteDrawingStatus {
    NONE,

    // Why: the note has a drawing this device doesn't hold yet (offline, or still downloading).
    NOT_DOWNLOADED,

    READY,

    // Why: a newer app wrote it in a format this one can't read, so it must neither show nor be overwritten.
    UNSUPPORTED,
    ;

    // Why: drawing over one nobody has seen here would replace it.
    val isEditable: Boolean
        get() = this == NONE || this == READY
}
