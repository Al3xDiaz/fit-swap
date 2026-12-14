package com.example.fitswap

import android.app.Application
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.example.fitswap.timer.createFitSwapNotificationChannels
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FitSwapApp : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) createFitSwapNotificationChannels()
    }

    /** Cargador de imágenes de la app: soporta GIF animados (animaciones de los ejercicios). */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) add(ImageDecoderDecoder.Factory())
            else add(GifDecoder.Factory())
        }
        .crossfade(true)
        .build()
}
