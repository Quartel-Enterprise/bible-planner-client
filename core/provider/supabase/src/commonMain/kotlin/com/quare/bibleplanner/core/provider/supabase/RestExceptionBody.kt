package com.quare.bibleplanner.core.provider.supabase

import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.exceptions.RestException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val UNAUTHORIZED_STATUS = 401

// Why: an edge function says why it refused in a field of its JSON body; a body that isn't JSON names nothing.
fun RestException.readBodyField(field: String): String? = suspendRunCatching {
    Json
        .parseToJsonElement(error)
        .jsonObject[field]
        ?.jsonPrimitive
        ?.contentOrNull
}.getOrNull()

val RestException.isUnauthorized: Boolean get() = statusCode == UNAUTHORIZED_STATUS
