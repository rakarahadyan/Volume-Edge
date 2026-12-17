package com.raka.volumeedge.overlay

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.raka.volumeedge.R
import com.raka.volumeedge.data.EdgeSettings
import kotlin.math.roundToInt

/**
 * Manages the floating Material-styled volume panel overlay with live volume sync,
 * mute toggles, smooth animations, and auto-close support.
 */
class VolumePanelOverlay(
    private val context: Context,
    private val windowManager: WindowManager,
    private val audioManager: AudioManager
) {
    private data class StreamSpec(
        val label: String,
        val streamType: Int,
        val iconRes: Int
    )

    private data class StreamRowHolder(
        val spec: StreamSpec,
        val iconView: ImageView,
        val iconContainer: LinearLayout,
        val valueLabel: TextView,
        val seekBar: SeekBar,
        var lastNonZeroVolume: Int
    )

    private val handler = Handler(Looper.getMainLooper())
    private var panelView: View? = null
    private var isClosing = false
    private var currentSettings: EdgeSettings = EdgeSettings()
    private val rowHolders = mutableListOf<StreamRowHolder>()

    private val autoCloseRunnable = Runnable { close() }

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == VOLUME_CHANGED_ACTION) {
                syncAllStreams()
            }
        }
    }
    private var isReceiverRegistered = false

    val isOpen: Boolean get() = panelView != null && !isClosing

    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    @SuppressLint("ClickableViewAccessibility", "RtlHardcoded")
    fun open(settings: EdgeSettings) {
        if (panelView != null) return
        currentSettings = settings
        isClosing = false
        rowHolders.clear()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(18))
            elevation = dp(12).toFloat()
            background = GradientDrawable().apply {
                setColor(COLOR_SURFACE)
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), COLOR_BORDER)
            }
        }

        // Header row
        root.addView(createHeader())

        // Stream rows
        val streams = listOf(
            StreamSpec("Media", AudioManager.STREAM_MUSIC, R.drawable.ic_volume_media),
            StreamSpec("Nada dering", AudioManager.STREAM_RING, R.drawable.ic_volume_ring),
            StreamSpec("Notifikasi", AudioManager.STREAM_NOTIFICATION, R.drawable.ic_volume_notification),
            StreamSpec("Alarm", AudioManager.STREAM_ALARM, R.drawable.ic_volume_alarm)
        )

        streams.forEachIndexed { index, spec ->
            val holder = createStreamRow(spec, topMarginDp = if (index == 0) 12 else 10)
            rowHolders.add(holder.first)
            root.addView(holder.second)
        }

        root.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_OUTSIDE -> close()
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> resetAutoClose()
            }
            true
        }

        val screenHeight = context.resources.displayMetrics.heightPixels
        val yOffsetPx = ((settings.handleOffsetPercent / 100f) * screenHeight * 0.5f).toInt()

        val layoutParams = WindowManager.LayoutParams(
            dp(296),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_VERTICAL or if (settings.isLeftSide) Gravity.LEFT else Gravity.RIGHT
            x = dp(12)
            y = yOffsetPx
        }

        // Prepare entrance animation
        val startOffsetX = if (settings.isLeftSide) -dp(36).toFloat() else dp(36).toFloat()
        root.alpha = 0f
        root.translationX = startOffsetX
        root.scaleX = 0.94f
        root.scaleY = 0.94f

        windowManager.addView(root, layoutParams)
        panelView = root

        root.animate()
            .alpha(1f)
            .translationX(0f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(200)
            .setInterpolator(DecelerateInterpolator())
            .start()

        registerVolumeReceiver()
        resetAutoClose()
    }

    fun close() {
        val view = panelView ?: return
        if (isClosing) return
        isClosing = true

        handler.removeCallbacks(autoCloseRunnable)
        unregisterVolumeReceiver()

        val exitOffsetX = if (currentSettings.isLeftSide) -dp(32).toFloat() else dp(32).toFloat()
        view.animate()
            .alpha(0f)
            .translationX(exitOffsetX)
            .scaleX(0.95f)
            .scaleY(0.95f)
            .setDuration(150)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                removeViewImmediate(view)
            }
            .start()
    }

    fun destroy() {
        handler.removeCallbacks(autoCloseRunnable)
        unregisterVolumeReceiver()
        panelView?.let { removeViewImmediate(it) }
        panelView = null
        isClosing = false
        rowHolders.clear()
    }

    private fun removeViewImmediate(view: View) {
        runCatching { windowManager.removeView(view) }
        if (panelView === view) {
            panelView = null
        }
        isClosing = false
        rowHolders.clear()
    }

    private fun createHeader(): LinearLayout {
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(context).apply {
            text = "Volume"
            setTextColor(COLOR_TEXT_PRIMARY)
            textSize = 16f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val closeBtn = LinearLayout(context).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(COLOR_CHIP_BG)
            }
            setOnClickListener { close() }
        }
        val closeIcon = ImageView(context).apply {
            setImageResource(R.drawable.ic_close)
            setColorFilter(COLOR_TEXT_SECONDARY)
        }
        closeBtn.addView(closeIcon, LinearLayout.LayoutParams(dp(18), dp(18)))
        header.addView(closeBtn, LinearLayout.LayoutParams(dp(32), dp(32)))

        return header
    }

    private fun createStreamRow(
        spec: StreamSpec,
        topMarginDp: Int
    ): Pair<StreamRowHolder, LinearLayout> {
        val minVol = audioManager.getStreamMinVolume(spec.streamType)
        val maxVol = audioManager.getStreamMaxVolume(spec.streamType)
        val currentVol = audioManager.getStreamVolume(spec.streamType)

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(topMarginDp)
            }
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val iconContainer = LinearLayout(context).apply {
            gravity = Gravity.CENTER
        }
        val iconView = ImageView(context)
        iconContainer.addView(iconView, LinearLayout.LayoutParams(dp(18), dp(18)))
        topRow.addView(iconContainer, LinearLayout.LayoutParams(dp(34), dp(34)))

        val labelView = TextView(context).apply {
            text = spec.label
            setTextColor(COLOR_TEXT_PRIMARY)
            textSize = 14f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(10), 0, dp(8), 0)
        }
        topRow.addView(labelView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val valueLabel = TextView(context).apply {
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        topRow.addView(valueLabel)

        val seekBar = SeekBar(context).apply {
            min = minVol
            max = maxVol
            progress = currentVol
            splitTrack = false
            progressDrawable = createPillProgressDrawable()
            thumb = createThumbDrawable()
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }

        val holder = StreamRowHolder(
            spec = spec,
            iconView = iconView,
            iconContainer = iconContainer,
            valueLabel = valueLabel,
            seekBar = seekBar,
            lastNonZeroVolume = if (currentVol > minVol) currentVol else ((maxVol + minVol) / 2).coerceAtLeast(1)
        )

        updateRowVisuals(holder, currentVol, minVol, maxVol)

        iconContainer.setOnClickListener {
            resetAutoClose()
            if (currentSettings.hapticFeedback) {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            val nowVol = audioManager.getStreamVolume(spec.streamType)
            val targetVol = if (nowVol > minVol) {
                holder.lastNonZeroVolume = nowVol
                minVol
            } else {
                holder.lastNonZeroVolume.coerceIn(minVol + 1, maxVol)
            }
            applyStreamVolume(holder, targetVol)
        }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                if (!fromUser) return
                resetAutoClose()
                if (value > minVol) {
                    holder.lastNonZeroVolume = value
                }
                applyStreamVolume(holder, value)
            }

            override fun onStartTrackingTouch(bar: SeekBar) {
                resetAutoClose()
            }

            override fun onStopTrackingTouch(bar: SeekBar) {
                resetAutoClose()
            }
        })

        container.addView(topRow)
        container.addView(
            seekBar,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34)).apply {
                topMargin = dp(2)
            }
        )

        return holder to container
    }

    private fun applyStreamVolume(holder: StreamRowHolder, targetValue: Int) {
        val minVol = audioManager.getStreamMinVolume(holder.spec.streamType)
        val maxVol = audioManager.getStreamMaxVolume(holder.spec.streamType)
        try {
            audioManager.setStreamVolume(holder.spec.streamType, targetValue, 0)
            val actual = audioManager.getStreamVolume(holder.spec.streamType)
            holder.seekBar.progress = actual
            updateRowVisuals(holder, actual, minVol, maxVol)
        } catch (_: SecurityException) {
            // System may reject Ring/Notification changes when Do Not Disturb is active.
            val actual = audioManager.getStreamVolume(holder.spec.streamType)
            holder.seekBar.progress = actual
            updateRowVisuals(holder, actual, minVol, maxVol)
        }
    }

    private fun syncAllStreams() {
        rowHolders.forEach { holder ->
            val minVol = audioManager.getStreamMinVolume(holder.spec.streamType)
            val maxVol = audioManager.getStreamMaxVolume(holder.spec.streamType)
            val current = audioManager.getStreamVolume(holder.spec.streamType)
            if (holder.seekBar.progress != current) {
                holder.seekBar.progress = current
            }
            updateRowVisuals(holder, current, minVol, maxVol)
        }
    }

    private fun updateRowVisuals(
        holder: StreamRowHolder,
        current: Int,
        min: Int,
        max: Int
    ) {
        val isMuted = current <= min
        val range = (max - min).coerceAtLeast(1)
        val percent = (((current - min).toFloat() / range) * 100f).roundToInt().coerceIn(0, 100)

        holder.iconView.setImageResource(
            if (isMuted) R.drawable.ic_volume_mute else holder.spec.iconRes
        )
        holder.iconView.setColorFilter(if (isMuted) COLOR_MUTED_FG else COLOR_ACCENT)
        holder.iconContainer.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (isMuted) COLOR_MUTED_BG else COLOR_ACCENT_BG)
        }

        holder.valueLabel.text = if (isMuted) "Senyap" else "$percent%"
        holder.valueLabel.setTextColor(if (isMuted) COLOR_MUTED_FG else COLOR_ACCENT)
    }

    private fun createPillProgressDrawable(): LayerDrawable {
        val radius = dp(6).toFloat()
        val track = GradientDrawable().apply {
            setColor(COLOR_TRACK_BG)
            cornerRadius = radius
            setSize(-1, dp(8))
        }
        val progressShape = GradientDrawable().apply {
            setColor(COLOR_ACCENT)
            cornerRadius = radius
            setSize(-1, dp(8))
        }
        val progressClip = ClipDrawable(progressShape, Gravity.START, ClipDrawable.HORIZONTAL)
        return LayerDrawable(arrayOf(track, progressClip)).apply {
            setId(0, android.R.id.background)
            setId(1, android.R.id.progress)
        }
    }

    private fun createThumbDrawable(): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.WHITE)
            setSize(dp(18), dp(18))
            setStroke(dp(2), COLOR_ACCENT)
        }
    }

    private fun resetAutoClose() {
        handler.removeCallbacks(autoCloseRunnable)
        val delaySec = currentSettings.autoCloseSeconds
        if (delaySec > 0) {
            handler.postDelayed(autoCloseRunnable, delaySec * 1000L)
        }
    }

    private fun registerVolumeReceiver() {
        if (isReceiverRegistered) return
        val filter = IntentFilter(VOLUME_CHANGED_ACTION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(volumeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(volumeReceiver, filter)
        }
        isReceiverRegistered = true
    }

    private fun unregisterVolumeReceiver() {
        if (!isReceiverRegistered) return
        runCatching { context.unregisterReceiver(volumeReceiver) }
        isReceiverRegistered = false
    }

    companion object {
        private const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"

        private val COLOR_SURFACE = Color.parseColor("#F21C1D21")
        private val COLOR_BORDER = Color.parseColor("#29FFFFFF")
        private val COLOR_TEXT_PRIMARY = Color.parseColor("#F5F5F7")
        private val COLOR_TEXT_SECONDARY = Color.parseColor("#B0B4BE")
        private val COLOR_CHIP_BG = Color.parseColor("#1FFFFFFF")
        private val COLOR_TRACK_BG = Color.parseColor("#383B44")
        private val COLOR_ACCENT = Color.parseColor("#9ECAFF")
        private val COLOR_ACCENT_BG = Color.parseColor("#249ECAFF")
        private val COLOR_MUTED_FG = Color.parseColor("#FF8A80")
        private val COLOR_MUTED_BG = Color.parseColor("#26FF8A80")
    }
}
