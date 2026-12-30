package com.quare.bibleplanner.core.devsignin.data.datasource

import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInRequestDto
import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInResponseDto

internal interface DevSignInRemoteDataSource {
    suspend fun fetchSignIn(request: DevSignInRequestDto): DevSignInResponseDto

    suspend fun signIn(tokenHash: String)
}
