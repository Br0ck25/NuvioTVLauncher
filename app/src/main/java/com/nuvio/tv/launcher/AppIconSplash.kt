package com.nuvio.tv.launcher

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import android.util.Base64
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.model.KeyPath
import com.airbnb.lottie.value.LottieValueCallback
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.AppIconOption
import com.nuvio.tv.ui.components.LaunchAnimationState
import org.json.JSONArray
import org.json.JSONObject

/**
 * The start-up animation in each app icon colour. There is one animation (raw/splash), drawn in the
 * Original colours; the other icon colours only change its logo gradients, listed in
 * raw/splash_palettes.json and swapped in while it plays. The word ULTRA (layer "ULTRA") is in the
 * icon's colours, or white.
 */
object AppIconSplash {
    private const val ULTRA_STOPS = 5 // Colours in the word's gradient
    const val PREFS = "livetv_app_icon"
    const val KEY_LAUNCHER_FOLLOWS_COLOUR = "launcher_follows_icon_color"

    /** Goes up when a colour setting here changes, so a logo already on screen follows. */
    var changes by mutableIntStateOf(0)
        internal set

    fun launcherFollowsColour(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LAUNCHER_FOLLOWS_COLOUR, true)

    /** The colour picked in Themes & Look > App Icon (saved when it is picked). */
    fun selectedOption(context: Context): AppIconOption =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("color", null)
            ?.let { name -> AppIconOption.entries.firstOrNull { it.name == name } }
            ?: AppIconOption.ORIGINAL

    /** The start-up animation for the chosen icon colour and ULTRA setting. */
    internal fun launchAnimation(context: Context) = LaunchAnimationState(
        R.raw.splash,
        R.drawable.ic_splash_logo,
        option = selectedOption(context),
        colouredLauncher = launcherFollowsColour(context)
    )

    /** Recolours the loaded splash for [option], with ULTRA white or in the icon's colours. */
    fun apply(context: Context, lottie: LottieDrawable, option: AppIconOption, colouredLauncher: Boolean) {
        // Lottie only reads a picture inside the file itself when it draws in a LottieAnimationView.
        lottie.composition?.images?.values?.filter { it.bitmap == null }?.forEach { glow ->
            val data = Base64.decode(glow.fileName.substringAfter("base64,"), Base64.DEFAULT)
            glow.bitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
        }
        recolour(context, option, colouredLauncher,
            { k, v -> lottie.addValueCallback(k, LottieProperty.COLOR_FILTER, LottieValueCallback(v)) },
            { k, v -> lottie.addValueCallback(k, LottieProperty.GRADIENT_COLOR, LottieValueCallback(v)) })
    }

    /** As above, for a preview view. */
    fun apply(context: Context, view: LottieAnimationView, option: AppIconOption, colouredLauncher: Boolean) =
        recolour(context, option, colouredLauncher,
            { k, v -> view.addValueCallback(k, LottieProperty.COLOR_FILTER, LottieValueCallback(v)) },
            { k, v -> view.addValueCallback(k, LottieProperty.GRADIENT_COLOR, LottieValueCallback(v)) })

    private inline fun recolour(
        context: Context,
        option: AppIconOption,
        colouredLauncher: Boolean,
        tint: (KeyPath, ColorFilter) -> Unit,
        gradient: (KeyPath, Array<Int>) -> Unit
    ) {
        val ultra = KeyPath("ULTRA", "**")
        if (!colouredLauncher) gradient(ultra, Array(ULTRA_STOPS) { Color.WHITE })
        if (option == AppIconOption.ORIGINAL) return // The animation is already in these colours.
        val palette = palettes(context).optJSONObject(option.name) ?: return
        val logo = palette.getJSONObject("logo")
        logo.keys().forEach { layer -> gradient(KeyPath(layer, "**"), colours(logo.getJSONArray(layer))) }
        if (colouredLauncher) gradient(ultra, colours(palette.getJSONArray("ultra")))
        tint(KeyPath("Glow"), PorterDuffColorFilter(Color.parseColor(palette.getString("glow")), PorterDuff.Mode.SRC_IN))
    }

    private fun colours(array: JSONArray): Array<Int> = Array(array.length()) { Color.parseColor(array.getString(it)) }

    @Volatile private var cached: JSONObject? = null

    private fun palettes(context: Context): JSONObject = cached ?: context.resources
        .openRawResource(R.raw.splash_palettes).bufferedReader().use { JSONObject(it.readText()) }
        .also { cached = it }
}
