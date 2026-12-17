package com.raka.volumeedge.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.raka.volumeedge.data.EdgeSettings
import kotlin.math.abs

/**
 * Manages the slim edge-swipe handle overlay attached to WindowManager.
 */
class EdgeHandleOverlay(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onOpenPanel: () -> Unit
) {
    private var handleView: View? = null

    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    @SuppressLint("ClickableViewAccessibility", "RtlHardcoded")
    fun show(settings: EdgeSettings) {
        hide()

        val touchWidthPx = dp(24)
        val visibleWidthPx = dp(settings.handleWidthDp)
        val heightPx = dp(settings.handleHeightDp)
        val insetPx = (touchWidthPx - visibleWidthPx).coerceAtLeast(0)
        val alpha = ((settings.handleOpacityPercent / 100f) * 255).toInt().coerceIn(25, 255)
        val pillColor = Color.argb(alpha, 255, 255, 255)

        val pillDrawable = GradientDrawable().apply {
            setColor(pillColor)
            cornerRadius = dp(4).toFloat()
        }

        val view = object : View(context) {
            private val exclusionRect = Rect()
            private val exclusionRects = listOf(exclusionRect)

            override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
                super.onLayout(changed, l, t, r, b)
                // Prevent Android's edge back gesture from hijacking swipes on the handle.
                exclusionRect.set(0, 0, width, height)
                systemGestureExclusionRects = exclusionRects
            }
        }

        view.background = InsetDrawable(
            pillDrawable,
            if (settings.isLeftSide) 0 else insetPx,
            0,
            if (settings.isLeftSide) insetPx else 0,
            0
        )

        var startX = 0f
        var startY = 0f
        var triggered = false
        val swipeThresholdPx = dp(24)

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    triggered = false
                    v.animate().scaleX(1.3f).scaleY(1.04f).setDuration(120).start()
                }

                MotionEvent.ACTION_MOVE -> {
                    if (!triggered) {
                        val dx = if (settings.isLeftSide) event.rawX - startX else startX - event.rawX
                        val dy = abs(event.rawY - startY)
                        if (dx > swipeThresholdPx && dx > dy) {
                            triggered = true
                            if (settings.hapticFeedback) {
                                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            onOpenPanel()
                        }
                    }
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
                    if (!triggered && event.actionMasked == MotionEvent.ACTION_UP) {
                        val dx = if (settings.isLeftSide) event.rawX - startX else startX - event.rawX
                        if (dx > swipeThresholdPx && dx > abs(event.rawY - startY)) {
                            if (settings.hapticFeedback) {
                                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            onOpenPanel()
                        }
                    }
                }
            }
            true
        }

        val screenHeight = context.resources.displayMetrics.heightPixels
        val yOffsetPx = ((settings.handleOffsetPercent / 100f) * screenHeight * 0.5f).toInt()

        val layoutParams = WindowManager.LayoutParams(
            touchWidthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_VERTICAL or if (settings.isLeftSide) Gravity.LEFT else Gravity.RIGHT
            y = yOffsetPx
        }

        windowManager.addView(view, layoutParams)
        handleView = view
    }

    fun hide() {
        handleView?.let {
            runCatching { windowManager.removeView(it) }
        }
        handleView = null
    }
}
