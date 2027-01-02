package com.nuvio.tv.youtube

import android.content.Context
import android.media.MediaCodecInfo.CodecProfileLevel
import android.media.MediaFormat as PlatformFormat
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.C
import androidx.media3.common.Timeline
import androidx.media3.common.TrackGroup
import androidx.media3.exoplayer.RendererCapabilities
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.TrackGroupArray
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.test.core.app.ApplicationProvider
import com.liskovsoft.mediaserviceinterfaces.data.MediaFormat
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo
import com.nuvio.sabr.manifest.SabrManifestParser
import com.nuvio.tv.ui.screens.player.NuTubeQualityChoice
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.MediaCodecInfoBuilder

/** A video that YouTube's TV client gives in HDR too ("vp9.2"): its HDR formats are only for a decoder that plays them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class NuTubeHdrDecoderTest {
    private val app = ApplicationProvider.getApplicationContext<Context>()

    private fun format(itag: String, codecs: String, size: Int, rate: Int): MediaFormat = mockk(relaxed = true) {
        every { iTag } returns itag
        every { mimeType } returns "video/webm; codecs=\"$codecs\""
        every { height } returns size
        every { width } returns size * 16 / 9
        every { bitrate } returns rate.toString()
        every { fps } returns "30"
        every { isVb } returns false
        every { isDrc } returns false
        every { globalSegmentList } returns null
        every { segmentUrlList } returns null
    }

    private val video: List<Format> by lazy {
        val info = mockk<MediaItemFormatInfo>(relaxed = true) {
            every { isLive } returns false
            every { lengthSeconds } returns "60"
            every { serverAbrStreamingUrl } returns "https://rr1---sn-x.googlevideo.com/videoplayback?expire=1"
            every { videoPlaybackUstreamerConfig } returns "AAAA"
            every { clientInfo } returns mockk(relaxed = true) {
                every { clientName } returns "TVHTML5"
                every { clientVersion } returns "7"
            }
            every { adaptiveFormats } returns listOf(
                format("313", "vp9", 2160, 15_000_000), format("337", "vp9.2", 2160, 18_000_000),
                format("248", "vp9", 1080, 2_000_000), format("335", "vp9.2", 1080, 3_000_000),
            )
        }
        requireNotNull(SabrManifestParser.parse(info)).adaptationSets.single().representations.map { it.format }
    }

    /** A box's VP9 decoder that plays [profiles]. */
    private fun decoder(vararg profiles: Int): MediaCodecInfo {
        val platform = PlatformFormat.createVideoFormat(MimeTypes.VIDEO_VP9, 3840, 2160)
        val capabilities = MediaCodecInfoBuilder.CodecCapabilitiesBuilder.newBuilder().setMediaFormat(platform)
            .setProfileLevels(profiles.map { CodecProfileLevel().apply { profile = it; level = CodecProfileLevel.VP9Level51 } }.toTypedArray())
            .setColorFormats(intArrayOf(android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)).build()
        return MediaCodecInfo.newInstance("OMX.box.vp9.decode", MimeTypes.VIDEO_VP9, MimeTypes.VIDEO_VP9, capabilities, true, false, true, false, false)
    }

    /** The itags the player plays and moves between on a box with [decoder]. */
    private fun played(decoder: MediaCodecInfo, height: Int): Set<String> {
        YouTubeSettings.setCompatibilityMode(app, YouTubeSettings.COMPATIBILITY_OFF)
        YouTubeSettings.setPreferredHeight(app, height)
        val renderer = object : RendererCapabilities {
            override fun getName() = "video"
            override fun getTrackType() = C.TRACK_TYPE_VIDEO
            override fun supportsMixedMimeTypeAdaptation() = RendererCapabilities.ADAPTIVE_SEAMLESS
            // The size is left out: Robolectric's decoders have none of their own
            override fun supportsFormat(format: Format): Int = RendererCapabilities.create(
                if (decoder.isFormatSupported(format.buildUpon().setWidth(0).setHeight(0).build())) C.FORMAT_HANDLED else C.FORMAT_EXCEEDS_CAPABILITIES,
                RendererCapabilities.ADAPTIVE_SEAMLESS, RendererCapabilities.TUNNELING_NOT_SUPPORTED,
            )
        }
        val selector = DefaultTrackSelector(app)
        selector.parameters = selector.buildUponParameters().also { NuTubeQualityChoice.startWith(app, it); it.clearViewportSizeConstraints() }.build()
        selector.init({ }, mockk(relaxed = true))
        val result = selector.selectTracks(
            arrayOf(renderer), TrackGroupArray(TrackGroup(*video.toTypedArray())), MediaSource.MediaPeriodId(Any()), Timeline.EMPTY,
        )
        val selection = requireNotNull(result.selections[0])
        return (0 until selection.length()).map { requireNotNull(selection.getFormat(it).id) }.toSet()
    }

    @Test fun `a box without HDR plays the normal picture only`() {
        val shield = decoder(CodecProfileLevel.VP9Profile0)
        assertEquals("Auto", setOf("313", "248"), played(shield, height = 0))
        assertEquals("2160p", setOf("313"), played(shield, height = 2160))
    }

    @Test fun `a box with HDR still gets it`() =
        assertEquals(setOf("337"), played(decoder(CodecProfileLevel.VP9Profile0, CodecProfileLevel.VP9Profile2HDR, CodecProfileLevel.VP9Profile2), height = 2160))
}
