package com.nuvio.tv.ui.components

import android.graphics.Canvas
import android.graphics.HardwareRenderer
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.Process
import android.view.Choreographer
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * An animation drawn on its own thread and its own see-through surface above the window, so that it keeps moving while the
 * main thread is busy building a page. Show it with [SurfaceAnimationView]; only where [LaunchAnimationGpu] allows it.
 */
@RequiresApi(Build.VERSION_CODES.Q)
internal abstract class SurfaceAnimation(name: String) : SurfaceHolder.Callback {
    private val thread = HandlerThread(name, Process.THREAD_PRIORITY_URGENT_DISPLAY).apply { start() }
    protected val handler = Handler(thread.looper)
    protected val mainHandler = Handler(Looper.getMainLooper())
    private val surfaceLock = Any()

    // Guarded by surfaceLock.
    private var renderer: HardwareRenderer? = null
    private var width = 0
    private var height = 0
    private var released = false

    // Only touched on the animation's thread.
    private val renderNode = RenderNode(name)
    private var done = false
    private var frameScheduled = false
    private val frameCallback = Choreographer.FrameCallback { now ->
        frameScheduled = false
        if (!done && onFrame(now)) scheduleFrame()
    }

    /** One step of the animation, on its own thread: draws with [draw] and returns whether another step follows. */
    protected abstract fun onFrame(frameTimeNanos: Long): Boolean

    protected fun scheduleFrame() {
        if (done || frameScheduled) return
        frameScheduled = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    /** Puts one picture on the surface; false when there is no surface to draw on now. */
    protected fun draw(frameTimeNanos: Long, content: (Canvas) -> Unit): Boolean = synchronized(surfaceLock) {
        val target = renderer ?: return false
        if (width <= 0 || height <= 0) return false
        renderNode.setPosition(0, 0, width, height)
        val canvas = renderNode.beginRecording()
        try {
            content(canvas)
        } finally {
            renderNode.endRecording()
        }
        val result = target.createRenderRequest().setVsyncTime(frameTimeNanos).syncAndDraw()
        result and (HardwareRenderer.SYNC_LOST_SURFACE_REWARD_IF_FOUND or HardwareRenderer.SYNC_CONTEXT_IS_STOPPED) == 0
    }

    open fun release() {
        synchronized(surfaceLock) { released = true }
        destroyRenderer()
        handler.post { done = true }
        thread.quitSafely()
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        synchronized(surfaceLock) {
            if (released) return
            val frame = holder.surfaceFrame
            width = frame.width()
            height = frame.height()
            renderer = HardwareRenderer().apply {
                setOpaque(false)
                setContentRoot(renderNode)
                setSurface(holder.surface)
            }
        }
        handler.post(::scheduleFrame)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        synchronized(surfaceLock) {
            this.width = width
            this.height = height
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) = destroyRenderer()

    // HardwareRenderer.destroy waits for RenderThread to finish the last frame and closes its EGL surface.
    // SurfaceView disconnects the surface right after surfaceDestroyed, and a frame still in flight then aborts the app.
    private fun destroyRenderer() {
        synchronized(surfaceLock) {
            renderer?.destroy()
            renderer = null
        }
    }
}

/** The surface [animation] draws on, over the whole page. */
@RequiresApi(Build.VERSION_CODES.Q)
@Composable
internal fun SurfaceAnimationView(animation: SurfaceAnimation) = AndroidView(
    factory = { context ->
        SurfaceView(context).apply {
            setZOrderOnTop(true)
            holder.setFormat(PixelFormat.TRANSLUCENT)
            holder.addCallback(animation)
        }
    },
    modifier = Modifier.fillMaxSize()
)

/**
 * An animation's time. A frame that comes late doesn't skip what it missed: the animation goes on where it was and makes up
 * for the lost time a little faster. On time it is exactly the clock's; it is never more than [MOST_BEHIND_MS] behind it.
 */
internal class SmoothClock(private var startNanos: Long = -1L) {
    private var lastNanos = -1L
    private var ms = 0f

    /** The animation's time in milliseconds at the frame [nanos]. */
    fun at(nanos: Long): Float {
        if (startNanos < 0) startNanos = nanos
        val real = (nanos - startNanos) / 1_000_000f
        if (lastNanos < 0) {
            ms = real.coerceAtLeast(0f)
        } else {
            val step = ((nanos - lastNanos) / 1_000_000f * CATCH_UP).coerceIn(0f, LONGEST_STEP_MS)
            ms = (ms + step).coerceAtLeast(real - MOST_BEHIND_MS).coerceAtMost(maxOf(real, ms))
        }
        lastNanos = nanos
        return ms
    }

    companion object {
        private const val CATCH_UP = 1.5f
        private const val LONGEST_STEP_MS = 50f // Three frames
        const val MOST_BEHIND_MS = 600f
    }
}
