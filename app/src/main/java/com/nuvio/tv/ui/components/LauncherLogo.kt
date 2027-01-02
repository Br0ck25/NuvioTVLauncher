package com.nuvio.tv.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PointF
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.model.KeyPath
import com.airbnb.lottie.value.LottieRelativePointValueCallback
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.AppIconOption
import com.nuvio.tv.launcher.AppIconSplash
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The start-up animation's canvas, and the box its last frame (the logo with ULTRA under it) fills, centred.
private const val CANVAS = 1536f
private const val LOGO_W = 1096f
private const val LOGO_H = 352f

/** Width of the logo as a share of the start-up animation's width (for a box cropped like the animation). */
const val LAUNCHER_LOGO_WIDTH_FRACTION = LOGO_W / CANVAS

/** The Nuvio Ultra logo: the start-up animation's last frame, in [option]'s colours, sized by its height or width. */
@Composable
fun LauncherLogo(
    modifier: Modifier = Modifier,
    option: AppIconOption = AppIconOption.ORIGINAL,
    colouredLauncher: Boolean? = null,
    /** With the version label under it, as the start-up animation ends. */
    tagged: Boolean = false,
    /** Read while drawing: how far the light has passed over the logo, 0 to 1. Null or 0: none. */
    light: (() -> Float)? = null
) {
    val context = LocalContext.current
    val coloured = colouredLauncher ?: remember(context, AppIconSplash.changes) { AppIconSplash.launcherFollowsColour(context) }
    val composition by produceState<LottieComposition?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching { LottieCompositionFactory.fromRawResSync(context.applicationContext, R.raw.splash).value }
                .getOrNull()
        }
    }
    val drawable = remember(composition, option, coloured) {
        composition?.let {
            LottieDrawable().apply {
                setComposition(it)
                AppIconSplash.apply(context, this, option, coloured)
                progress = 1f
            }
        }
    }
    val tag by produceState<VersionTag?>(null, tagged) {
        value = if (tagged) withContext(Dispatchers.IO) { VersionTag(context.applicationContext, VersionTag.Place.Profiles) } else null
    }
    val painter = remember(drawable) { drawable?.let { LogoPainter(it, lit = light != null) } }
    val description = stringResource(R.string.cd_nuvio_logo)
    Spacer(
        modifier
            .aspectRatio(LOGO_W / LOGO_H)
            .semantics { contentDescription = description }
            .drawBehind {
                val logo = painter ?: return@drawBehind
                drawIntoCanvas { logo.draw(it.nativeCanvas, size.width, size.height, tag, light?.invoke() ?: 0f) }
            }
    )
}

private const val LIGHT_FROM = 103f // The frame of the animation the light comes in at

/** Draws the finished [logo] with its label into a [LauncherLogo]'s box; [lit]: light may pass over it. */
internal class LogoPainter(private val logo: LottieDrawable, private val lit: Boolean) {
    private val edge = if (lit) LogoEdge(logo) else null

    /** [passed]: how far the light has passed, 0 to 1. */
    fun draw(canvas: Canvas, width: Float, height: Float, tag: VersionTag?, passed: Float) {
        val side = CANVAS * width / LOGO_W
        logo.setBounds(0, 0, side.toInt(), side.toInt())
        // The animation's own last moments are the light passing; the logo still grows a little in them, which is taken out.
        val frame = if (passed > 0f) LIGHT_FROM + (LaunchMotion.FRAMES - LIGHT_FROM) * passed else LaunchMotion.FRAMES
        if (lit) {
            logo.progress = frame / LaunchMotion.FRAMES
            edge?.pull(passed)
        }
        canvas.save()
        canvas.translate((width - side) / 2f, (height - side) / 2f)
        tag?.draw(canvas, side)
        (LaunchMotion.logoScale(LaunchMotion.FRAMES) / LaunchMotion.logoScale(frame)).let { canvas.scale(it, it, side / 2f, side / 2f) }
        logo.draw(canvas)
        canvas.restore()
    }

    companion object {
        /** The profile picker's logo, lit, for drawing off the main thread; null if it can't be read. Fast once a [LauncherLogo] has shown. */
        fun load(context: Context): LogoPainter? = runCatching { LottieCompositionFactory.fromRawResSync(context, R.raw.splash).value }.getOrNull()?.let {
            LogoPainter(LottieDrawable().apply {
                setComposition(it)
                AppIconSplash.apply(context, this, AppIconOption.ORIGINAL, AppIconSplash.launcherFollowsColour(context))
            }, lit = true)
        }
    }
}

/** The logo's outer edge, which draws in a little as the light meets it. */
private class LogoEdge(logo: LottieDrawable) {
    private val offset = LottieRelativePointValueCallback(PointF())

    init {
        for (piece in arrayOf("Wing upper", "Wing fold", "Wing lower")) logo.addValueCallback(KeyPath(piece), LottieProperty.TRANSFORM_POSITION, offset)
    }

    fun pull(passed: Float) = offset.setValue(PointF(-20f * sin(PI.toFloat() * (passed / 0.48f).coerceIn(0f, 1f)), 0f))
}

/** [LauncherLogo] in the chosen icon colour as a PNG, for the pages a phone opens. Null if it can't be drawn; call off the main thread. */
fun launcherLogoPng(context: Context, widthPx: Int): ByteArray? = runCatching {
    val app = context.applicationContext
    val composition = LottieCompositionFactory.fromRawResSync(app, R.raw.splash).value ?: return null
    val logo = LottieDrawable().apply {
        setComposition(composition)
        AppIconSplash.apply(app, this, AppIconSplash.selectedOption(app), AppIconSplash.launcherFollowsColour(app))
        progress = 1f
    }
    val bitmap = Bitmap.createBitmap(widthPx, (widthPx * LOGO_H / LOGO_W).toInt(), Bitmap.Config.ARGB_8888)
    val side = CANVAS * widthPx / LOGO_W
    logo.setBounds(0, 0, side.toInt(), side.toInt())
    Canvas(bitmap).apply { translate((bitmap.width - side) / 2f, (bitmap.height - side) / 2f) }.let(logo::draw)
    ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
}.getOrNull()
