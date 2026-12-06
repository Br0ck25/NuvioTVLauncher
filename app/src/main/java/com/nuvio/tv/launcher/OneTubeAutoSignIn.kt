package com.nuvio.tv.launcher

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Signed out, OneTube's tabs showed "Sign in to see …" in the middle with a button the remote didn't land on, and the
 * sign-in card (code and QR) only came after finding "Sign in" in the header's far corner. When [needed] (the page
 * would show that message), sign-in starts by itself so the card shows straight away. Once per visit: after Cancel the
 * message and its button stay. Called by OneTube's screen.
 */
@Composable
fun OneTubeAutoSignIn(needed: Boolean, start: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(needed) {
        if (needed && !started) {
            started = true
            start()
        }
    }
}
