package com.quare.bibleplanner.core.verseannotations.fake

import io.ktor.http.HttpStatusCode

internal data class RecordedAnswer(
    val status: HttpStatusCode,
    val body: String,
)
