package com.quare.bibleplanner.core.devsignin.data.datasource

import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInRequestDto
import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInResponseDto
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.functions.Functions
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json

internal class DevSignInRemoteDataSourceImpl(
    private val functions: Functions,
    private val auth: Auth,
    private val json: Json,
) : DevSignInRemoteDataSource {
    override suspend fun fetchSignIn(request: DevSignInRequestDto): DevSignInResponseDto {
        val response = functions.invoke(FUNCTION_NAME) {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(DevSignInRequestDto.serializer(), request))
        }
        return json.decodeFromString(DevSignInResponseDto.serializer(), response.bodyAsText())
    }

    // Why: verifying the token starts a real session and reports it as a sign-in, as a login does.
    override suspend fun signIn(tokenHash: String) {
        auth.verifyEmailOtp(
            type = OtpType.Email.EMAIL,
            tokenHash = tokenHash,
        )
    }

    private companion object {
        const val FUNCTION_NAME = "dev-sign-in"
    }
}
