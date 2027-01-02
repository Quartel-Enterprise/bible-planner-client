package com.quare.bibleplanner.core.connection.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.quare.bibleplanner.core.connection.domain.usecase.IsBehindCaptivePortal

internal class AndroidIsBehindCaptivePortal(
    private val context: Context,
) : IsBehindCaptivePortal {
    override suspend fun invoke(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
    }
}
