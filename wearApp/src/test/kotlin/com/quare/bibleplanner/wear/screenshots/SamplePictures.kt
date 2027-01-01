package com.quare.bibleplanner.wear.screenshots

import android.app.Application
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import kotlinx.coroutines.Dispatchers

private const val PICTURES_DIRECTORY_PROPERTY = "playArt.episodesDir"

internal fun getSamplePicturePath(name: String): String =
    checkNotNull(System.getProperty(PICTURES_DIRECTORY_PROPERTY)) {
        "$PICTURES_DIRECTORY_PROPERTY is not set: configurePlayArtTests sets it"
    } + "/$name.webp"

// Why: the capture doesn't wait for a picture that loads on another thread, so each is read where it is asked for.
@OptIn(DelicateCoilApi::class)
internal fun installSamplePictures() {
    val interceptor = Interceptor { chain ->
        val path = chain.request.data as String
        SuccessResult(
            image = checkNotNull(BitmapFactory.decodeFile(path)) { "No sample picture at $path" }.asImage(),
            request = chain.request,
            dataSource = DataSource.MEMORY,
        )
    }
    val imageLoader = ImageLoader
        .Builder(ApplicationProvider.getApplicationContext<Application>())
        .coroutineContext(Dispatchers.Unconfined)
        .components { add(interceptor) }
        .build()
    SingletonImageLoader.setUnsafe(imageLoader)
}
