package com.quare.bibleplanner.core.provider.supabase.session

import com.quare.bibleplanner.core.connection.domain.ServerTroubleFailure
import kotlinx.io.IOException

internal class TemporaryRefreshFailureException(
    statusCode: Int,
) : IOException("The server could not renew the session for now (status code $statusCode)"),
    ServerTroubleFailure
