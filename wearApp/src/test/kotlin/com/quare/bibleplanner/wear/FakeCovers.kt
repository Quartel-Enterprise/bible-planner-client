package com.quare.bibleplanner.wear

import android.app.Application
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.SuccessResult

const val COVER_URL = "https://media.test/cover.webp"

// Why: null for a picture that can't be downloaded.
@OptIn(DelicateCoilApi::class)
fun setCover(cover: Bitmap?) {
    val interceptor = Interceptor { chain ->
        if (cover == null) {
            ErrorResult(
                image = null,
                request = chain.request,
                throwable = IllegalStateException("No picture"),
            )
        } else {
            SuccessResult(
                image = cover.asImage(),
                request = chain.request,
                dataSource = DataSource.NETWORK,
            )
        }
    }
    val imageLoader = ImageLoader
        .Builder(ApplicationProvider.getApplicationContext<Application>())
        .components { add(interceptor) }
        .build()
    SingletonImageLoader.setUnsafe(imageLoader)
}

// Why: the loader is the process's, so the next test class would get this one's pictures.
@OptIn(DelicateCoilApi::class)
fun resetCover() {
    SingletonImageLoader.reset()
}
