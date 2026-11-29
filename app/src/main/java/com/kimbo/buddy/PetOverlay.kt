package com.kimbo.buddy

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import kotlin.math.roundToInt

/** Draws one cached frame, scaled up with hard pixel edges. */
@SuppressLint("ViewConstructor")
private class PetView(context: Context) : View(context) {
    private val renderer = PetRenderer()
    private val cache = HashMap<Triple<PetActivity, Int, Facing>, Bitmap>()
    private val paint = Paint().apply { isFilterBitmap = false }
    private val target = Rect()
    private var frame: Bitmap? = null

    fun show(state: PetState) {
        val key = Triple(state.activity, state.walkFrame, state.facing)
        val next = cache.getOrPut(key) {
            val grid = renderer.render(state.activity, state.walkFrame, state.facing)
            Bitmap.createBitmap(grid.pixels, grid.width, grid.height, Bitmap.Config.ARGB_8888)
        }
        if (next !== frame) {
            frame = next
            invalidate() // only redraw when the picture actually changes
        }
    }

    override fun onDraw(canvas: Canvas) {
        target.set(0, 0, width, height)
        frame?.let { canvas.drawBitmap(it, null, target, paint) }
    }
}

/** Owns the floating window: adds it, moves it, schedules animation, removes it. */
class PetOverlay(context: Context, private val settings: SettingsManager) {

    private val display: Display = (context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager)
        .getDisplay(Display.DEFAULT_DISPLAY)

    // Android 11+ wants a window context for correct metrics outside an Activity.
    private val windowContext: Context =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.createDisplayContext(display)
                .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
        } else {
            context
        }

    private val windowManager = windowContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private val state = PetState()
    private val animator = PetAnimator(state)

    private var view: PetView? = null
    private var params: WindowManager.LayoutParams? = null
    private var area = Rect()
    private var lastTick = 0L
    private var running = false

    val isShown: Boolean get() = view != null

    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            val now = SystemClock.uptimeMillis()
            val delay = animator.tick(now - lastTick)
            lastTick = now
            reposition()
            handler.postDelayed(this, delay)
        }
    }

    /** Returns false if Android refused the window (permission missing or revoked). */
    fun show(): Boolean {
        if (view != null) return true
        val newView = PetView(windowContext)
        val newParams = WindowManager.LayoutParams(
            1,
            1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // The window is only as big as the character, never takes keyboard focus,
            // and touches outside it go to the app underneath.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        newParams.gravity = Gravity.TOP or Gravity.LEFT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            newParams.setFitInsetsTypes(0) // we subtract system bars ourselves
        }

        view = newView
        params = newParams
        measure()
        state.x = settings.positionFraction * animator.maxX
        newView.show(state)

        try {
            windowManager.addView(newView, newParams)
        } catch (e: RuntimeException) {
            view = null
            params = null
            return false
        }
        reposition()
        resume()
        return true
    }

    fun hide() {
        val current = view ?: return
        pause()
        view = null
        params = null
        if (current.isAttachedToWindow || current.parent != null) {
            windowManager.removeViewImmediate(current)
        }
    }

    /** Stop all timers (screen off, or about to be removed). */
    fun pause() {
        if (running && animator.maxX > 0f) settings.positionFraction = state.x / animator.maxX
        running = false
        handler.removeCallbacks(ticker)
    }

    fun resume() {
        if (view == null || running) return
        running = true
        lastTick = SystemClock.uptimeMillis()
        handler.postDelayed(ticker, animator.startIdle())
        reposition()
    }

    /** Call after rotation, fold/unfold or any display size change. */
    fun onDisplayChanged() {
        if (view == null) return
        val fraction = if (animator.maxX > 0f) state.x / animator.maxX else 0.5f
        measure()
        state.x = fraction * animator.maxX
        reposition()
    }

    private fun measure() {
        val p = params ?: return
        area = usableArea()
        val density = windowContext.resources.displayMetrics.density
        // Whole-number scale keeps every art pixel the same size.
        val scale = (TARGET_HEIGHT_DP * density / PetRenderer.HEIGHT).roundToInt().coerceAtLeast(2)
        p.width = PetRenderer.WIDTH * scale
        p.height = PetRenderer.HEIGHT * scale
        animator.speed = WALK_SPEED_DP * density
        animator.setBounds((area.width() - p.width).toFloat())
    }

    private fun reposition() {
        val v = view ?: return
        val p = params ?: return
        p.x = area.left + state.x.roundToInt()
        p.y = area.bottom - p.height
        v.show(state)
        if (v.isAttachedToWindow) windowManager.updateViewLayout(v, p)
    }

    /** The screen minus status bar, navigation bar and camera cutout. */
    private fun usableArea(): Rect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
            )
            return Rect(metrics.bounds).apply {
                left += insets.left
                top += insets.top
                right -= insets.right
                bottom -= insets.bottom
            }
        }
        val size = Point()
        @Suppress("DEPRECATION")
        display.getSize(size) // already excludes the navigation bar
        return Rect(0, 0, size.x, size.y)
    }

    private companion object {
        const val TARGET_HEIGHT_DP = 72f
        const val WALK_SPEED_DP = 36f
    }
}
