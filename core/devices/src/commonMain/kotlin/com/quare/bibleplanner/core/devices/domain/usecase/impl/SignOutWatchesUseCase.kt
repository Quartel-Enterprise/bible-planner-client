package com.quare.bibleplanner.core.devices.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import com.quare.bibleplanner.core.devices.domain.usecase.ObserveDevices
import com.quare.bibleplanner.core.devices.domain.usecase.SignOutDevice
import com.quare.bibleplanner.core.devices.domain.usecase.SignOutWatches
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class SignOutWatchesUseCase(
    private val observeDevices: ObserveDevices,
    private val signOutDevice: SignOutDevice,
) : SignOutWatches {
    private val signOutTimeout: Duration = 5.seconds

    // Why: only a phone has watches of its own. Leaving the account on a tablet or a computer changes nothing for them.
    override suspend fun invoke() {
        withTimeoutOrNull(signOutTimeout) {
            // Why: whatever goes wrong here, the person still gets to leave the account on the phone.
            suspendRunCatching { signOutWatches() }
                .onFailure { throwable -> Logger.e(throwable) { "Could not sign the watches out" } }
        }
    }

    private suspend fun signOutWatches() {
        val devices = observeDevices().first()
        val isPhone = devices.any { device ->
            device.isCurrentDevice && device.formFactor == DeviceFormFactor.PHONE
        }
        if (!isPhone) return
        coroutineScope {
            devices
                .filter { device -> device.formFactor == DeviceFormFactor.WATCH }
                .forEach { watch -> launch { signOutDevice(watch.id) } }
        }
    }
}
