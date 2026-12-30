package com.quare.bibleplanner.wear.audio

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRoute2Info
import android.media.MediaRouter2
import android.media.RouteDiscoveryPreference
import android.media.RoutingSessionInfo
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.core.content.getSystemService
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

/*
 * Why: the same outputs ExoPlayer accepts with setSuppressPlaybackOnUnsuitableOutput, so the screen asks for headphones
 * exactly when the player would refuse to play. From Android 15 on, the system may play media on the watch's speaker,
 * once the person picks it in the system's list; below it, only headphones count.
 */
internal class WearAudioOutput(
    private val context: Context,
) : WatchAudioOutput {
    private val audioManager = checkNotNull(context.getSystemService<AudioManager>())
    private val headphoneTypes = buildSet {
        // Why: no TYPE_BLUETOOTH_SCO, the call profile, which ExoPlayer doesn't take as an output for media.
        add(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
        add(AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
        add(AudioDeviceInfo.TYPE_WIRED_HEADSET)
        add(AudioDeviceInfo.TYPE_USB_HEADSET)
        add(AudioDeviceInfo.TYPE_HEARING_AID)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(AudioDeviceInfo.TYPE_BLE_HEADSET)
            add(AudioDeviceInfo.TYPE_BLE_SPEAKER)
        }
    }

    override val isSpeakerOffered: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_AUDIO_OUTPUT) &&
            audioManager.hasOutput { type -> type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }

    override fun observeIsReady(): Flow<Boolean> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        observeSystemRouting { controller -> controller.isReady() }
    } else {
        observeAudioDevices(::hasHeadphones)
    }.distinctUntilChanged()

    override fun observeDevice(): Flow<WatchAudioDeviceModel?> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            observeSystemRouting { controller -> controller.findDeviceOrNull() }
        } else {
            observeAudioDevices(::findHeadphonesOrNull)
        }.distinctUntilChanged()

    override fun openHeadphoneSettings() {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            .putExtra(EXTRA_CONNECTION_ONLY, true)
            .putExtra(EXTRA_CLOSE_ON_CONNECT, true)
            .putExtra(EXTRA_FILTER_TYPE, AUDIO_FILTER_TYPE)
        // Why: not every watch has a screen for these settings.
        try {
            context.startActivity(intent)
        } catch (exception: ActivityNotFoundException) {
            Logger.w(exception) { "This watch has no Bluetooth settings to open" }
        }
    }

    override fun openSpeakerPicker() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            MediaRouter2.getInstance(context).showSystemOutputSwitcher()
        }
    }

    // Why: the system's own list of outputs is from Android 15 on; before it, the Bluetooth settings change the headphones.
    override fun openOutputPicker() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            openSpeakerPicker()
        } else {
            openHeadphoneSettings()
        }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun <T> observeSystemRouting(readValue: (MediaRouter2.RoutingController) -> T): Flow<T> = callbackFlow {
        val router = MediaRouter2.getInstance(context)
        val routeCallback = object : MediaRouter2.RouteCallback() {}
        val controllerCallback = object : MediaRouter2.ControllerCallback() {
            override fun onControllerUpdated(controller: MediaRouter2.RoutingController) {
                trySend(readValue(router.systemController))
            }
        }
        // Why: the router only follows the system's routes while a route callback is registered, even an empty one.
        router.registerRouteCallback(
            Runnable::run,
            routeCallback,
            RouteDiscoveryPreference.Builder(emptyList(), false).build(),
        )
        router.registerControllerCallback(Runnable::run, controllerCallback)
        trySend(readValue(router.systemController))
        awaitClose {
            router.unregisterControllerCallback(controllerCallback)
            router.unregisterRouteCallback(routeCallback)
        }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun MediaRouter2.RoutingController.isReady(): Boolean {
        val wasPickedByPerson = wasTransferInitiatedBySelf() &&
            routingSessionInfo.transferReason != RoutingSessionInfo.TRANSFER_REASON_FALLBACK
        return selectedRoutes.any { route ->
            when (route.suitabilityStatus) {
                MediaRoute2Info.SUITABILITY_STATUS_SUITABLE_FOR_DEFAULT_TRANSFER -> true
                MediaRoute2Info.SUITABILITY_STATUS_SUITABLE_FOR_MANUAL_TRANSFER -> wasPickedByPerson
                else -> false
            }
        }
    }

    private fun <T> observeAudioDevices(readValue: () -> T): Flow<T> = callbackFlow {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                trySend(readValue())
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                trySend(readValue())
            }
        }
        audioManager.registerAudioDeviceCallback(callback, null)
        trySend(readValue())
        awaitClose { audioManager.unregisterAudioDeviceCallback(callback) }
    }.flowOn(Dispatchers.Main)

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun MediaRouter2.RoutingController.findDeviceOrNull(): WatchAudioDeviceModel? =
        selectedRoutes.firstOrNull()?.let { route ->
            WatchAudioDeviceModel(
                name = route.name.toString(),
                isWatchSpeaker = route.type == MediaRoute2Info.TYPE_BUILTIN_SPEAKER,
            )
        }

    private fun findHeadphonesOrNull(): WatchAudioDeviceModel? = audioManager
        .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        .firstOrNull { device -> device.type in headphoneTypes }
        ?.let { device ->
            WatchAudioDeviceModel(
                name = device.productName.toString(),
                isWatchSpeaker = false,
            )
        }

    private fun hasHeadphones(): Boolean = audioManager.hasOutput(headphoneTypes::contains)

    private fun AudioManager.hasOutput(isMatch: (Int) -> Boolean): Boolean =
        getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { device -> isMatch(device.type) }

    private companion object {
        // Why: the Bluetooth settings of Wear OS read these three, which the SDK has no constants for.
        const val EXTRA_CONNECTION_ONLY = "EXTRA_CONNECTION_ONLY"
        const val EXTRA_CLOSE_ON_CONNECT = "EXTRA_CLOSE_ON_CONNECT"
        const val EXTRA_FILTER_TYPE = "android.bluetooth.devicepicker.extra.FILTER_TYPE"
        const val AUDIO_FILTER_TYPE = 1
    }
}
