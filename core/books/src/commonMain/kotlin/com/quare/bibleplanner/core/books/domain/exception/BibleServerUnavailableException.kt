package com.quare.bibleplanner.core.books.domain.exception

// Why: tells a server or a connection that is down, where every other file would fail too, from one file's own problem.
class BibleServerUnavailableException(
    cause: Throwable,
) : IllegalStateException("The server of the Bible texts can't be reached", cause)
