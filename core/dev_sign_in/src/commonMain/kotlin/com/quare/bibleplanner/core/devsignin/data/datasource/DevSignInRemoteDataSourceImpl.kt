package com.quare.bibleplanner.core.devsignin.data.datasource

import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInRequestDto
import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInResponseDto
import com.quare.bibleplanner.core.provider.supabase.functions.invokeJson
import com.quare.bibleplanner.core.provider.supabase.signInWithTokenHash
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.functions.Functions
import kotlinx.serialization.json.Json

internal class DevSignInRemoteDataSourceImpl(
    private val functions: Functions,
    private val auth: Auth,
    private val json: Json,
) : DevSignInRemoteDataSource {
    override suspend fun fetchSignIn(request: DevSignInRequestDto): DevSignInResponseDto = functions.invokeJson(
        function = FUNCTION_NAME,
        request = request,
        requestSerializer = DevSignInRequestDto.serializer(),
        responseSerializer = DevSignInResponseDto.serializer(),
        json = json,
    )

    override suspend fun signIn(tokenHash: String) {
        auth.signInWithTokenHash(tokenHash)
    }

    private companion object {
        const val FUNCTION_NAME = "dev-sign-in"
    }
}
