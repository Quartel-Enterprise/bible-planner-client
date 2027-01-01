package com.quare.bibleplanner.android.screenshots.testing

import android.graphics.BitmapFactory
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import org.robolectric.RuntimeEnvironment
import java.io.File

private const val PICTURES_DIRECTORY_PROPERTY = "playArt.episodesDir"

/**
 * The folder of the captures' pictures: what scripts/store-screenshots/prepare-pictures.mjs put together, or the versioned
 * scripts/store-screenshots/episodes in a checkout without it.
 */
fun getSamplePicturesDirectory(): File = File(
    checkNotNull(System.getProperty(PICTURES_DIRECTORY_PROPERTY)) {
        "$PICTURES_DIRECTORY_PROPERTY is not set: configurePlayArtTests sets it"
    },
)

fun getSamplePicturePath(name: String): String = File(getSamplePicturesDirectory(), "$name.webp").path

// Why: the capture doesn't wait for a picture that loads on another thread, so each is read where it is asked for.
@OptIn(DelicateCoilApi::class)
fun installSamplePictures() {
    val interceptor = Interceptor { chain ->
        val path = chain.request.data as String
        SuccessResult(
            image = checkNotNull(BitmapFactory.decodeFile(path)) { "No sample picture at $path" }.asImage(),
            request = chain.request,
            dataSource = DataSource.MEMORY,
        )
    }
    val imageLoader = ImageLoader
        .Builder(RuntimeEnvironment.getApplication())
        .coroutineContext(Dispatchers.Unconfined)
        .components { add(interceptor) }
        .build()
    SingletonImageLoader.setUnsafe(imageLoader)
}
