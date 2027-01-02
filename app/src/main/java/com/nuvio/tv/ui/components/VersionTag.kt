package com.nuvio.tv.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.content.res.ResourcesCompat
import com.nuvio.tv.BuildConfig
import com.nuvio.tv.R
import com.nuvio.tv.core.launcher.LauncherSetup
import com.nuvio.tv.mobile.MobileMode
import kotlin.math.roundToInt

/**
 * The small glass label under the A of ULTRA: how the app runs here and its version ("Launcher 1.3.0", "TV 1.3.0",
 * "Mobile 1.3.0"). Drawn over the launch animation, in its units. Make it off the main thread: it asks Android for the Home app.
 */
internal class VersionTag(context: Context, place: Place) {
    /** Where the logo is, and the label's size there on a phone and on a TV, which is read from the couch. Over the profiles the logo is small. */
    enum class Place(val phoneSize: Float, val tvSize: Float) { Launch(1.2f, 1.5f), Profiles(1.6f, 1.77f) }

    private val size = if (MobileMode.isPhoneDevice(context)) place.phoneSize else place.tvSize
    private val height = 42f * size
    private val letters: List<Path>
    private val kindLetters: Int // How many of them name the kind of app, before the version
    private val left: Float
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glass = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
    private val pill = RectF()

    init {
        val cap = 21f * size
        val paint = Paint().apply {
            typeface = ResourcesCompat.getFont(context, R.font.version_tag)
            textSize = cap / CAP_HEIGHT
            textScaleX = 1.05f
        }
        val bounds = RectF()
        var x = 0f
        val drawn = mutableListOf<Path>()
        var kind = 0
        for (char in text(context)) {
            if (char == ' ') {
                kind = drawn.size
                x += cap * 0.62f - LETTER_GAP * size
                continue
            }
            val letter = Path().also { paint.getTextPath(char.toString(), 0, 1, 0f, 0f, it) }
            letter.computeBounds(bounds, true)
            letter.offset(x - bounds.left, TOP + (height + cap) / 2f)
            x += bounds.width() + LETTER_GAP * size
            drawn += letter
        }
        val width = x - LETTER_GAP * size
        val edge = 18f * size
        drawn.forEach { it.offset(RIGHT - edge - width, 0f) }
        letters = drawn
        kindLetters = kind
        left = RIGHT - width - 2f * edge
        glass.shader = fade(0.13f, 0.5f, 0.055f, 0.04f)
        rim.shader = fade(0.34f, 0.55f, 0.10f, 0.16f)
    }

    private fun fade(from: Float, at: Float, middle: Float, to: Float) = LinearGradient(
        0f, TOP, 0f, TOP + height, intArrayOf(white(from), white(middle), white(to)), floatArrayOf(0f, at, 1f), Shader.TileMode.CLAMP
    )

    private fun white(alpha: Float) = Color.argb((alpha * 255).roundToInt(), 255, 255, 255)

    /** Draws the label as it is at [frame] of the launch animation, which fills the square of [side] pixels from the canvas's corner. */
    fun draw(canvas: Canvas, side: Float, frame: Float = LaunchMotion.FRAMES) {
        val shown = LaunchMotion.part(frame, 74f, 82f)
        if (shown <= 0f) return
        val centre = LaunchMotion.CANVAS / 2f
        canvas.save()
        canvas.scale(side / LaunchMotion.CANVAS, side / LaunchMotion.CANVAS)
        canvas.translate(centre, centre)
        LaunchMotion.logoScale(frame).let { canvas.scale(it, it) }
        canvas.translate(LaunchMotion.WORD_SHIFT / 2f - centre, LaunchMotion.wordRise(frame) - centre)
        // The glass grows out from under the A, and the letters slide into it from its end.
        val width = height + (RIGHT - left - height) * LaunchMotion.easeOut(LaunchMotion.part(frame, 74f, 92f))
        pill.set(RIGHT - width, TOP, RIGHT, TOP + height)
        for (paint in arrayOf(glass, rim)) {
            paint.alpha = (shown * 255).roundToInt()
            canvas.drawRoundRect(pill, height / 2f, height / 2f, paint)
        }
        letters.forEachIndexed { i, letter ->
            val from = 80f + (letters.size - 1 - i) * 6f / letters.size
            val arrived = LaunchMotion.easeOut(LaunchMotion.part(frame, from, from + 11f))
            if (arrived <= 0f) return@forEachIndexed
            ink.color = if (i < kindLetters) KIND_INK else VERSION_INK
            ink.alpha = (arrived * 255).roundToInt()
            canvas.save()
            canvas.translate(18f * (1f - arrived), 0f)
            canvas.drawPath(letter, ink)
            canvas.restore()
        }
        canvas.restore()
    }

    companion object {
        private const val CAP_HEIGHT = 0.7f // Of the font
        private const val LETTER_GAP = 5f
        private const val RIGHT = 1306.4f // The glass ends where the A ends
        private const val TOP = 987f // Further from ULTRA than ULTRA is from NUVIO, or it reads as the logo's third line
        private val KIND_INK = Color.rgb(150, 150, 176) // theme-check: ok: the brand's launch animation
        private val VERSION_INK = Color.rgb(226, 224, 240) // theme-check: ok: the brand's launch animation

        internal fun text(context: Context): String {
            val kind = when {
                MobileMode.isPhoneDevice(context) -> R.string.version_tag_mobile
                LauncherSetup.isDefaultHome(context) || LauncherSetup.isHomeRoleHeld(context) -> R.string.version_tag_launcher
                else -> R.string.version_tag_tv
            }
            return context.getString(kind) + " " + BuildConfig.VERSION_NAME.takeWhile { it.isDigit() || it == '.' }
        }
    }
}
