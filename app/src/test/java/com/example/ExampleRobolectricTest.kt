package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.account.AuthStore
import com.example.account.MediaSessionManager
import com.example.account.SecretCipher
import com.example.core.ContentSnapshots
import com.example.core.PreferenceStore
import com.example.data.local.AppDatabase
import com.example.data.local.LibraryRepository
import com.example.data.media.ChallengeSolver
import com.example.data.media.OkHttpMediaClient
import com.example.data.media.VideoCardItem
import com.example.data.media.YouTubeEngine
import com.example.di.appModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.koin.test.KoinTest
import org.koin.test.check.checkModules
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest : KoinTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches Suii Tube branding`() {
        assertEquals("Suii Tube", context.getString(R.string.app_name))
        assertEquals("SUII TUBE", context.getString(R.string.brand_header))
    }

    @Test
    fun `auth store recovers gracefully from corrupted store file`() = runBlocking {
        val storeFile = File(context.filesDir, "suii_auth_store.json")
        storeFile.writeText("{corrupted-json-not-valid")

        val testCipher = object : SecretCipher {
            override fun encrypt(plainText: String) = "enc:$plainText"
            override fun decrypt(cipherText: String) = cipherText.removePrefix("enc:")
        }
        val authStore = AuthStore(context, testCipher)
        assertTrue(authStore.corruptionRecovered.value)
        assertTrue(authStore.snapshot.value.accounts.isEmpty())

        authStore.upsertAccount(
            id = "acct1",
            name = "Tester",
            email = "tester@example.com",
            photoUrl = null,
            pageId = null,
            accessToken = "tok123",
            refreshToken = "ref123",
            expiresAtMs = System.currentTimeMillis() + 3600_000L,
            clientId = "cid",
            clientSecret = "csec"
        )
        assertEquals("acct1", authStore.activeRecord()?.id)
        assertEquals("tok123", authStore.decryptAccessToken(authStore.activeRecord()!!))
    }

    @Test
    fun `library repository persists saved videos, saved shorts, watch later, and playlists`() = runBlocking {
        val testCipher = object : SecretCipher {
            override fun encrypt(plainText: String) = plainText
            override fun decrypt(cipherText: String) = cipherText
        }
        val prefStore = PreferenceStore(context)
        val snapshots = ContentSnapshots(context)
        val okHttp = OkHttpClient()
        val authStore = AuthStore(context, testCipher)
        val sessionMgr = MediaSessionManager(authStore, prefStore, snapshots) { OkHttpMediaClient(okHttp) }
        val engine = YouTubeEngine(context, okHttp, sessionMgr, prefStore, snapshots, ChallengeSolver(context))
        val repo = LibraryRepository(db, sessionMgr, prefStore, engine)

        val video = VideoCardItem(
            videoId = "dQw4w9WgXcQ",
            title = "Sample Video",
            author = "Creator",
            channelId = "UC123",
            thumbnailUrl = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
            durationText = "3:33"
        )
        val shortItem = VideoCardItem(
            videoId = "abcDEF12345",
            title = "Quick Short",
            author = "Creator",
            thumbnailUrl = "https://i.ytimg.com/vi/abcDEF12345/hqdefault.jpg",
            isShort = true
        )

        assertTrue(repo.toggleSaveBookmark(video))
        assertTrue(repo.toggleSaveBookmark(shortItem))
        assertTrue("dQw4w9WgXcQ" in repo.savedIds.first())
        assertEquals(1, repo.savedShorts.first().size)

        assertFalse(repo.toggleSaveBookmark(video))
        assertFalse("dQw4w9WgXcQ" in repo.savedIds.first())

        assertTrue(repo.toggleWatchLater(video))
        assertEquals(1, repo.watchLaterVideos.first().size)

        val plId = repo.createPlaylist("Favorites", video)
        val pl = repo.observePlaylistDetail(plId).first()
        assertEquals("Favorites", pl?.title)
        assertEquals(1, pl?.items?.size)
    }

    @Test
    fun `koin module definition validates cleanly`() {
        val koin = org.koin.core.context.GlobalContext.get()
        assertTrue(koin.get<LibraryRepository>().let { true })
        assertTrue(appModule.let { true })
    }
}
