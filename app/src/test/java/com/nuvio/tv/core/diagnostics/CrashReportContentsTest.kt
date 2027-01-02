package com.nuvio.tv.core.diagnostics

import io.sentry.Breadcrumb
import io.sentry.Hint
import io.sentry.JsonSerializer
import io.sentry.SentryEvent
import io.sentry.SentryOptions
import io.sentry.protocol.Device
import io.sentry.protocol.Mechanism
import io.sentry.protocol.Message
import io.sentry.protocol.OperatingSystem
import io.sentry.protocol.Request
import io.sentry.protocol.SentryException
import io.sentry.protocol.SentryStackFrame
import io.sentry.protocol.SentryStackTrace
import io.sentry.protocol.SentryThread
import io.sentry.protocol.User
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringWriter
import java.util.TimeZone

class CrashReportContentsTest {
    private val secret = "http://my.iptv-host.com/live/SECRETUSER/SECRETPASS/12.ts"

    @Test fun `only what the question promises is in the report`() {
        val event = SentryEvent().apply {
            message = Message().apply { formatted = secret }
            request = Request().apply { url = secret }
            user = User().apply { id = "SECRETUSER"; email = "SECRETUSER" }
            transaction = secret; logger = secret; serverName = "my.iptv-host.com"
            setExtra("url", secret); setTag("url", secret); setTag("app.version_name", "1.3.0")
            fingerprints = listOf(secret)
            addBreadcrumb(Breadcrumb.http(secret, "GET"))
            exceptions = listOf(SentryException().apply {
                type = "UnknownHostException"; value = "Unable to resolve host $secret"
                mechanism = Mechanism().apply { description = secret; data = mapOf("url" to secret) }
                stacktrace = SentryStackTrace(listOf(SentryStackFrame().apply { function = "openChannel"; filename = "Player.kt"; lineno = 42 }))
            })
            threads = listOf(SentryThread().apply { name = "main" }, SentryThread().apply { name = "OkHttp $secret" })
            contexts.setDevice(Device().apply { name = "SECRETUSER's TV"; id = "SECRETUSER"; model = "Tivo Stream 4K"; timezone = TimeZone.getTimeZone("Europe/Oslo") })
            contexts.setOperatingSystem(OperatingSystem().apply { name = "Android"; version = "10"; kernelVersion = "SECRETUSER" })
            contexts.put("other", mapOf("url" to secret))
        }

        keepOnlyPromised(event, Hint())
        val sent = StringWriter().also { JsonSerializer(SentryOptions()).serialize(event, it) }.toString()

        for (hidden in listOf("SECRET", "iptv-host", "Oslo", "OkHttp")) assertFalse("$hidden in $sent", hidden in sent)
        for (kept in listOf("UnknownHostException", "openChannel", "Player.kt", "42", "Tivo Stream 4K", "Android", "\"10\"", "1.3.0", "main")) assertTrue("$kept not in $sent", kept in sent)
    }
}
