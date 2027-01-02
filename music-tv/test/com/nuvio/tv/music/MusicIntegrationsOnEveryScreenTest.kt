package com.nuvio.tv.music

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.test.core.app.ApplicationProvider
import com.nuvio.tv.ui.testing.EveryScreen
import com.nuvio.tv.youtube.AccountScope
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** Settings › Music › Integrations, with Last.fm signed in (a build without its key has its Log In switched off) and the rest not linked yet. */
@Config(application = MusicScreenTestApp::class)
class MusicIntegrationsOnEveryScreenTest : EveryScreen("music integrations") {
    private val app get() = ApplicationProvider.getApplicationContext<Context>()

    @Before fun openMusic() {
        val opening = CoroutineScope(Dispatchers.Main).launch { MusicRuntime.attach(1, AccountScope.MUSIC) {} }
        repeat(100) { if (opening.isActive) { Thread.sleep(20); ShadowLooper.idleMainLooper() } }
        assertTrue(opening.isCompleted)
        // Android's key store isn't here.
        mockkObject(MusicSecurePreferencesStore.Companion)
        every { MusicSecurePreferencesStore.create(any(), any()) } answers {
            app.getSharedPreferences(secondArg(), Context.MODE_PRIVATE).also {
                if ("lastfm" in secondArg<String>()) it.edit().putString("username", "Someone With a Long Name").putString("session_key", "key").putBoolean("enabled", true).commit()
            }
        }
    }

    @After fun closeMusic() {
        MusicRuntime.current?.close(app)
        unmockkAll()
    }

    @Composable override fun Page() = MusicIntegrationsInSettings({}, {})
}
