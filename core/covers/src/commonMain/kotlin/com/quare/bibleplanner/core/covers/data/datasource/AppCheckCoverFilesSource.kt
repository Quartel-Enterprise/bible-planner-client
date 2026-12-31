package com.quare.bibleplanner.core.covers.data.datasource

import com.quare.bibleplanner.core.covers.data.dto.CoversAccessRequestDto
import com.quare.bibleplanner.core.covers.data.dto.CoversAccessResponseDto
import com.quare.bibleplanner.core.covers.data.model.CoverFilesLocation
import com.quare.bibleplanner.core.provider.appcheck.APP_CHECK_HEADER
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import io.github.jan.supabase.functions.Functions
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

// Why: the files are the drawings themselves, so the function gives a grant only to the genuine app, signed in or not.
internal class AppCheckCoverFilesSource(
    private val functions: Functions,
    private val appCheckTokenProvider: AppCheckTokenProvider,
    private val applicationScope: ApplicationScope,
    private val json: Json,
) : CoverFilesSource {
    private val appCheckTimeout: Duration = 10.seconds
    private val versionPattern = Regex("v[0-9]+")

    override suspend fun fetchLatest(): CoverFilesLocation {
        val token = checkNotNull(getAppCheckTokenOrNull()) { "No App Check token to ask for the covers with" }
        val body = functions
            .invoke(FUNCTION_NAME) {
                contentType(ContentType.Application.Json)
                header(APP_CHECK_HEADER, token)
                setBody(
                    json.encodeToString(
                        CoversAccessRequestDto.serializer(),
                        CoversAccessRequestDto(action = COVERS_ACTION),
                    ),
                )
            }.bodyAsText()
        val response = json.decodeFromString(CoversAccessResponseDto.serializer(), body)
        return CoverFilesLocation(
            version = response.baseUrl.toVersion(),
            baseUrl = response.baseUrl,
            grant = response.grant,
            expiresAtEpochMillis = response.expiresAt?.let { Instant.parse(it).toEpochMilliseconds() },
        )
    }

    // Why: fetched outside the call, so the wait ends on time even where the provider can't be canceled (Apple's).
    private suspend fun getAppCheckTokenOrNull(): String? {
        val fetch = applicationScope.async { appCheckTokenProvider.getToken() }
        return withTimeoutOrNull(appCheckTimeout) { fetch.await() }
    }

    // Why: the answer names the version only in its address, ".../art/v3/". It names a folder on the device too.
    private fun String.toVersion(): String {
        val version = trimEnd('/').substringAfterLast('/')
        check(versionPattern.matches(version)) { "The covers' address names no version" }
        return version
    }

    private companion object {
        const val FUNCTION_NAME = "get-episode-access"
        const val COVERS_ACTION = "covers"
    }
}
