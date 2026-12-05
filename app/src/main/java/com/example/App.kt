package com.example

import android.app.Application
import android.os.StrictMode
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.example.di.appModule
import com.example.downloader.DownloadCoordinator
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import java.io.File

class App : Application(), SingletonImageLoader.Factory {

    private val downloadCoordinator: DownloadCoordinator by inject()
    private val okHttpClient: OkHttpClient by inject()

    @Volatile
    private var mediaRuntimeStarted = false

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
        }
        if (org.koin.core.context.GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@App)
                modules(appModule)
            }
        }
        downloadCoordinator.ensureNotificationChannel()
    }

    fun startMediaRuntime() {
        if (mediaRuntimeStarted) return
        synchronized(this) {
            if (mediaRuntimeStarted) return
            mediaRuntimeStarted = true
            downloadCoordinator.reconcileOnStartup()
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { okHttpClient }))
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "suii_image_cache").toOkioPath())
                    .maxSizeBytes(96L * 1024L * 1024L)
                    .build()
            }
            .build()
    }
}
