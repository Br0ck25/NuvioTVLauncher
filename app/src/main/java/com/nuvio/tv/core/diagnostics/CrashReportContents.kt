package com.nuvio.tv.core.diagnostics

import io.sentry.Hint
import io.sentry.SentryEvent
import io.sentry.protocol.Device
import io.sentry.protocol.OperatingSystem

/**
 * Leaves in a crash report only what the question about it promises: the kind of error, the lines of code, the app's
 * version, and the device's model and Android version. An error's own message goes too: it can name a playlist's
 * address with the login in it, and so can a network thread's name.
 */
internal fun keepOnlyPromised(event: SentryEvent, hint: Hint) {
    event.request = null
    event.user = null
    event.message = null
    event.logger = null
    event.transaction = null
    event.serverName = null
    event.fingerprints = null
    event.breadcrumbs = null
    event.setExtras(null)
    event.unknown = null
    event.tags?.keys?.filterNot { it.startsWith("app.") }?.forEach(event::removeTag)
    event.exceptions?.forEach { error ->
        error.value = null
        error.unknown = null
        error.mechanism?.apply { description = null; data = null; helpLink = null }
    }
    event.threads?.forEach { if (it.name != "main") it.name = null }
    val device = event.contexts.device
    val system = event.contexts.operatingSystem
    event.contexts.keys().toList().forEach { event.contexts.remove(it) }
    if (device != null) event.contexts.setDevice(Device().apply { manufacturer = device.manufacturer; brand = device.brand; model = device.model; archs = device.archs })
    if (system != null) event.contexts.setOperatingSystem(OperatingSystem().apply { name = system.name; version = system.version })
    hint.clear()
    hint.clearAttachments()
    hint.screenshot = null
    hint.viewHierarchy = null
    hint.threadDump = null
    hint.setTombstone(null)
}
