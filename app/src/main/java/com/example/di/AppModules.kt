package com.example.di

import com.example.account.AuthStore
import com.example.account.MediaSessionManager
import com.example.account.SecretCipher
import com.example.account.AndroidKeystoreCipher
import com.example.cast.CastCoordinator
import com.example.cast.LocalStreamProxy
import com.example.core.ContentSnapshots
import com.example.core.PreferenceStore
import com.example.data.local.AppDatabase
import com.example.data.local.LibraryRepository
import com.example.data.media.ChallengeSolver
import com.example.data.media.OkHttpMediaClient
import com.example.data.media.YouTubeEngine
import com.example.downloader.DownloadCoordinator
import com.example.player.MediaSourceResolver
import com.example.player.PlaybackEngine
import com.example.ui.state.MainAppViewModel
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

val appModule = module {
    single {
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
            .connectTimeout(18, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    single { PreferenceStore(androidContext()) }
    single { ContentSnapshots(androidContext()) }
    single<SecretCipher> { AndroidKeystoreCipher() }
    single { AuthStore(androidContext(), get()) }

    single { AppDatabase.build(androidContext()) }
    single { get<AppDatabase>().savedVideoDao() }
    single { get<AppDatabase>().watchLaterDao() }
    single { get<AppDatabase>().likedVideoDao() }
    single { get<AppDatabase>().watchHistoryDao() }
    single { get<AppDatabase>().playlistDao() }
    single { get<AppDatabase>().subscriptionDao() }
    single { get<AppDatabase>().searchHistoryDao() }
    single { get<AppDatabase>().downloadDao() }

    single { ChallengeSolver(androidContext()) }

    single {
        val http = OkHttpMediaClient(get())
        MediaSessionManager(
            authStore = get(),
            preferenceStore = get(),
            snapshots = get(),
            httpProvider = { http }
        )
    }

    single {
        YouTubeEngine(
            context = androidContext(),
            okHttpClient = get(),
            sessionManager = get(),
            preferenceStore = get(),
            snapshots = get(),
            challengeSolver = get()
        )
    }

    single {
        LibraryRepository(
            db = get(),
            sessionManager = get(),
            preferenceStore = get(),
            engine = get()
        )
    }

    single { MediaSourceResolver(androidContext(), get()) }

    single {
        PlaybackEngine(
            context = androidContext(),
            sourceResolver = get(),
            youtubeEngine = get(),
            libraryRepo = get(),
            downloadDao = get(),
            preferenceStore = get()
        )
    }

    single { DownloadCoordinator(androidContext(), get(), get()) }
    single { LocalStreamProxy(get()) }
    single { CastCoordinator(androidContext(), get(), get()) }

    viewModel {
        MainAppViewModel(
            context = androidContext(),
            engine = get(),
            libraryRepo = get(),
            playbackEngine = get(),
            downloadCoordinator = get(),
            castCoordinator = get(),
            sessionManager = get(),
            preferenceStore = get()
        )
    }
}
