package com.nuvio.tv.livetv.data

import android.content.Context
import android.content.SharedPreferences
import com.nuvio.tv.core.profile.ProfileManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** A power cut can leave a settings file full of zeros; the app then crashed at every start (#156). */
class LiveTvDamagedSettingsTest {
    @get:Rule val folder = TemporaryFolder()

    private val edit = mockk<SharedPreferences.Editor>(relaxed = true) { every { remove(any()) } returns this }
    private val context by lazy {
        mockk<Context>(relaxed = true) {
            every { applicationContext } returns this
            every { filesDir } returns folder.root
            every { getSharedPreferences("livetv_cloud_sync", any()) } returns mockk(relaxed = true) { every { edit() } returns edit }
        }
    }

    private fun file(name: String) = File(folder.root, "datastore/$name")
    private fun damage(name: String) = file("$name.preferences_pb").writeBytes(ByteArray(64))

    private fun preferences() = LiveTvPreferences(
        context, mockk<ProfileManager>(relaxed = true) { every { activeProfileId } returns MutableStateFlow(1) },
        mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
        mockk(relaxed = true) { every { changes } returns flowOf(Unit) }, sharingNative = mockk(relaxed = true)
    )

    private suspend fun savedFavorite() {
        val first = preferences()
        first.toggleFavorite("main|abc|ABC")
        withTimeout(10_000) { while (!file("live_tv.preferences_pb.bak").exists()) delay(20) }
        first.close()
        // A copy made before the favorite was saved is replaced on Android; Windows, where this runs, keeps the old one.
        file("live_tv.preferences_pb").copyTo(file("live_tv.preferences_pb.bak"), overwrite = true)
    }

    @Test
    fun `damaged settings come back from their copy`() = runBlocking<Unit> {
        savedFavorite()
        damage("live_tv")
        damage("live_tv_device")
        val again = preferences()
        assertEquals(listOf("main|abc|ABC"), again.userState.first().favorites)
        again.close()
        verify(exactly = 0) { edit.remove("base_user") }
    }

    @Test
    fun `without a copy they start empty, and sync doesn't take that for a removal`() = runBlocking<Unit> {
        savedFavorite()
        file("live_tv.preferences_pb.bak").delete()
        damage("live_tv")
        val again = preferences()
        assertEquals(emptyList<String>(), again.userState.first().favorites)
        again.close()
        verify { edit.remove("base_user") }
    }
}
