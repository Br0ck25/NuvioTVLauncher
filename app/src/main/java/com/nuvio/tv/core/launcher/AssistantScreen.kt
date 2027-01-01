package com.nuvio.tv.core.launcher

/**
 * Gemini's answers on Google TV are a screen of Google's own launcher, so the takeover saw that launcher come up and
 * covered them. This says which of its windows belong to an answer: they stay, until the launcher's home screen shows.
 */
internal class AssistantScreen {
    private var open = false

    /** For every window change; true when the window belongs to an answer and must be left alone. */
    fun covers(pkg: String, className: String): Boolean {
        when {
            pkg == ASSISTANT -> Unit // the "listening" bar over whatever is open
            pkg != DeviceCommands.GOOGLE_TV_LAUNCHER -> open = false
            ".gemini." in className -> open = true
            className.endsWith("HomeActivity") -> open = false
            // Anything else of the launcher (a pop-up, say) is part of the answer while one is open.
        }
        return open && pkg == DeviceCommands.GOOGLE_TV_LAUNCHER
    }

    private companion object { const val ASSISTANT = "com.google.android.katniss" }
}
