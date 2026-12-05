package com.chandramawas.jeda.service.overlay

import android.Manifest
import android.animation.ValueAnimator
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.chandramawas.jeda.domain.model.FrictionLevel
import com.chandramawas.jeda.domain.model.SensitivityPreset
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

@Singleton
class FrictionOverlayManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var tintOverlayView: View? = null

    @Volatile
    private var nudgeOverlayView: View? = null

    @Volatile
    private var pauseOverlayView: View? = null

    @Volatile
    private var previewModeActive: Boolean = false

    private var activeCountdown: CountDownTimer? = null
    private var breathingAnimator: ValueAnimator? = null
    private var grayscaleAppliedByJeda: Boolean = false

    private var activePillBreakCallback: (() -> Unit)? = null
    private var activePillDismissCallback: (() -> Unit)? = null
    private var activePauseExitCallback: (() -> Unit)? = null
    private var activePauseSnoozeCallback: (() -> Unit)? = null

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    fun hasActiveOverlay(): Boolean =
        tintOverlayView != null || nudgeOverlayView != null || pauseOverlayView != null

    fun isPreviewActive(): Boolean = previewModeActive && hasActiveOverlay()

    fun hasWriteSecureSettingsPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS,
        ) == PackageManager.PERMISSION_GRANTED

    fun previewLevel(
        level: FrictionLevel,
        doomscrollIndex: Double,
        preset: SensitivityPreset = SensitivityPreset.STANDARD,
        enableGrayscaleAdb: Boolean = false,
    ) {
        if (level == FrictionLevel.NONE) {
            clearAllOverlays()
            return
        }
        previewModeActive = true
        applyFrictionInternal(
            level = level,
            doomscrollIndex = doomscrollIndex,
            isPillInCooldown = false,
            enableGrayscaleAdb = enableGrayscaleAdb,
            onPillBreakClicked = { clearAllOverlays() },
            onPillDismissed = { clearAllOverlays() },
            onPauseExitHome = { clearAllOverlays() },
            onPauseSnooze = { clearAllOverlays() },
            preset = preset,
            isPreview = true,
        )
    }

    fun applyFriction(
        level: FrictionLevel,
        doomscrollIndex: Double,
        isPillInCooldown: Boolean,
        enableGrayscaleAdb: Boolean,
        onPillBreakClicked: () -> Unit,
        onPillDismissed: () -> Unit,
        onPauseExitHome: () -> Unit,
        onPauseSnooze: () -> Unit,
        preset: SensitivityPreset = SensitivityPreset.STANDARD,
    ) {
        applyFrictionInternal(
            level = level,
            doomscrollIndex = doomscrollIndex,
            isPillInCooldown = isPillInCooldown,
            enableGrayscaleAdb = enableGrayscaleAdb,
            onPillBreakClicked = onPillBreakClicked,
            onPillDismissed = onPillDismissed,
            onPauseExitHome = onPauseExitHome,
            onPauseSnooze = onPauseSnooze,
            preset = preset,
            isPreview = false,
        )
    }

    private fun applyFrictionInternal(
        level: FrictionLevel,
        doomscrollIndex: Double,
        isPillInCooldown: Boolean,
        enableGrayscaleAdb: Boolean,
        onPillBreakClicked: () -> Unit,
        onPillDismissed: () -> Unit,
        onPauseExitHome: () -> Unit,
        onPauseSnooze: () -> Unit,
        preset: SensitivityPreset,
        isPreview: Boolean,
    ) {
        mainHandler.post {
            if (!canDrawOverlays()) {
                previewModeActive = false
                return@post
            }
            previewModeActive = isPreview && level != FrictionLevel.NONE

            when (level) {
                FrictionLevel.NONE -> {
                    clearAllOverlaysInternal()
                }

                FrictionLevel.MILD_TINT -> {
                    removeViewSafely(nudgeOverlayView).also { nudgeOverlayView = null }
                    removePauseOverlayInternal()
                    val span = (preset.level2Threshold - preset.level1Threshold).coerceAtLeast(1.0)
                    val normalized = ((doomscrollIndex - preset.level1Threshold) / span).coerceIn(0.0, 1.0)
                    val alpha = (0.15f + (normalized * 0.30f)).toFloat()
                    showTintInternal(alpha)
                    applyOptionalSystemGrayscaleInternal(false)
                }

                FrictionLevel.NUDGE_PILL -> {
                    removePauseOverlayInternal()
                    showTintInternal(0.55f)
                    applyOptionalSystemGrayscaleInternal(enableGrayscaleAdb)
                    activePillBreakCallback = onPillBreakClicked
                    activePillDismissCallback = onPillDismissed
                    if (!isPillInCooldown) {
                        showNudgePillInternal()
                    } else {
                        removeViewSafely(nudgeOverlayView).also { nudgeOverlayView = null }
                    }
                }

                FrictionLevel.MINDFUL_PAUSE -> {
                    removeViewSafely(nudgeOverlayView).also { nudgeOverlayView = null }
                    showTintInternal(0.65f)
                    applyOptionalSystemGrayscaleInternal(enableGrayscaleAdb)
                    activePauseExitCallback = onPauseExitHome
                    activePauseSnoozeCallback = onPauseSnooze
                    if (pauseOverlayView == null) {
                        showMindfulPauseInternal()
                    }
                }
            }
        }
    }

    fun clearAllOverlays() {
        mainHandler.post { clearAllOverlaysInternal() }
    }

    private fun clearAllOverlaysInternal() {
        previewModeActive = false
        removeViewSafely(tintOverlayView).also { tintOverlayView = null }
        removeViewSafely(nudgeOverlayView).also { nudgeOverlayView = null }
        removePauseOverlayInternal()
        applyOptionalSystemGrayscaleInternal(false)
        activePillBreakCallback = null
        activePillDismissCallback = null
        activePauseExitCallback = null
        activePauseSnoozeCallback = null
    }

    private fun showTintInternal(alpha: Float) {
        val existing = tintOverlayView
        if (existing != null) {
            existing.alpha = alpha
            return
        }
        val view = View(context).apply {
            setBackgroundColor(Color.parseColor("#121F1B"))
            this.alpha = alpha
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        runCatching {
            windowManager.addView(view, params)
            tintOverlayView = view
        }
    }

    private fun showNudgePillInternal() {
        if (nudgeOverlayView != null) return

        val dark = isDarkTheme()
        val surfaceColor = Color.parseColor(if (dark) "#1A221F" else "#FFFFFF")
        val borderColor = Color.parseColor(if (dark) "#2D3834" else "#DDD8CE")
        val textColor = Color.parseColor(if (dark) "#EAE8E3" else "#1D2421")
        val mutedColor = Color.parseColor(if (dark) "#A3ACA7" else "#525C57")
        val accentColor = Color.parseColor(if (dark) "#7EC4B2" else "#2F6B5E")

        val safeArea = computeSafeAreaInsets()
        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        val dismissThresholdPx = dp(90)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = safeArea.top
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val container = object : LinearLayout(context) {
            private var downRawX = 0f
            private var downRawY = 0f
            private var initialX = 0
            private var initialY = 0
            private var isDragging = false

            override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = ev.rawX
                        downRawY = ev.rawY
                        initialX = params.x
                        initialY = params.y
                        isDragging = false
                        return false
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dx = ev.rawX - downRawX
                        val dy = ev.rawY - downRawY
                        if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                            isDragging = true
                            return true
                        }
                    }
                }
                return false
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = event.rawX
                        downRawY = event.rawY
                        initialX = params.x
                        initialY = params.y
                        isDragging = false
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downRawX
                        val dy = event.rawY - downRawY
                        if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                            isDragging = true
                        }
                        if (isDragging) {
                            val currentBounds = computeSafeAreaInsets()
                            val maxX = ((currentBounds.widthPx - width) / 2 - currentBounds.horizontal)
                                .coerceAtLeast(0)
                            val minY = currentBounds.top
                            val maxY = (currentBounds.heightPx - currentBounds.bottom - height - dp(12))
                                .coerceAtLeast(minY)
                            params.x = (initialX + dx.toInt()).coerceIn(-maxX, maxX)
                            params.y = (initialY + dy.toInt()).coerceIn(minY, maxY)
                            alpha = (1f - (abs(dx) / dp(140).toFloat())).coerceIn(0.35f, 1f)
                            runCatching { windowManager.updateViewLayout(this, params) }
                        }
                        return true
                    }

                    MotionEvent.ACTION_UP -> {
                        val dx = event.rawX - downRawX
                        if (isDragging) {
                            if (abs(dx) > dismissThresholdPx) {
                                removeViewSafely(nudgeOverlayView).also { nudgeOverlayView = null }
                                activePillDismissCallback?.invoke()
                            } else {
                                alpha = 1f
                                runCatching { windowManager.updateViewLayout(this, params) }
                            }
                        } else {
                            performClick()
                        }
                        isDragging = false
                        return true
                    }

                    MotionEvent.ACTION_CANCEL -> {
                        alpha = 1f
                        isDragging = false
                        return true
                    }
                }
                return super.onTouchEvent(event)
            }

            override fun performClick(): Boolean {
                super.performClick()
                activePillBreakCallback?.invoke()
                return true
            }
        }.apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            setPadding(dp(16), dp(12), dp(12), dp(12))
            elevation = dp(6).toFloat()
            background = GradientDrawable().apply {
                setColor(surfaceColor)
                setStroke(dp(1), borderColor)
                cornerRadius = dp(999).toFloat()
            }
        }

        val dot = View(context).apply {
            val size = dp(8)
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginEnd = dp(10)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accentColor)
            }
        }

        val label = TextView(context).apply {
            text = "Sudah cukup scroll-nya? Ambil jeda"
            setTextColor(textColor)
            textSize = 13f
            setOnClickListener { activePillBreakCallback?.invoke() }
        }

        val dismissBtn = TextView(context).apply {
            text = "  ✕"
            setTextColor(mutedColor)
            textSize = 14f
            setPadding(dp(8), dp(4), dp(4), dp(4))
            setOnClickListener {
                removeViewSafely(nudgeOverlayView).also { nudgeOverlayView = null }
                activePillDismissCallback?.invoke()
            }
        }

        container.addView(dot)
        container.addView(label)
        container.addView(dismissBtn)

        runCatching {
            windowManager.addView(container, params)
            nudgeOverlayView = container
        }
    }

    private fun showMindfulPauseInternal() {
        removePauseOverlayInternal()
        val dark = isDarkTheme()
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        val scrimColor = Color.parseColor("#CC121F1B")
        val cardColor = Color.parseColor(if (dark) "#1A221F" else "#FFFFFF")
        val borderColor = Color.parseColor(if (dark) "#2D3834" else "#DDD8CE")
        val textColor = Color.parseColor(if (dark) "#EAE8E3" else "#1D2421")
        val mutedColor = Color.parseColor(if (dark) "#A3ACA7" else "#525C57")
        val primaryColor = Color.parseColor(if (dark) "#7EC4B2" else "#2F6B5E")
        val onPrimaryColor = Color.parseColor(if (dark) "#111A17" else "#FFFFFF")
        val softRingColor = Color.argb(
            36,
            Color.red(primaryColor),
            Color.green(primaryColor),
            Color.blue(primaryColor),
        )

        val scrollView = object : ScrollView(context) {
            private var registeredBackCallback: Any? = null

            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                    return true
                }
                return super.dispatchKeyEvent(event)
            }

            override fun onAttachedToWindow() {
                super.onAttachedToWindow()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerBackCallbackApi33()
                }
            }

            override fun onDetachedFromWindow() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    unregisterBackCallbackApi33()
                }
                super.onDetachedFromWindow()
            }

            @RequiresApi(Build.VERSION_CODES.TIRAMISU)
            private fun registerBackCallbackApi33() {
                val callback = OnBackInvokedCallback {
                    // Consume predictive back gestures while mandatory 15s pause is active.
                }
                registeredBackCallback = callback
                findOnBackInvokedDispatcher()?.registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    callback,
                )
            }

            @RequiresApi(Build.VERSION_CODES.TIRAMISU)
            private fun unregisterBackCallbackApi33() {
                val callback = registeredBackCallback as? OnBackInvokedCallback ?: return
                findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(callback)
                registeredBackCallback = null
            }
        }.apply {
            isFillViewport = true
            isFocusableInTouchMode = true
            setBackgroundColor(scrimColor)
        }

        val outerContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }

        ViewCompat.setOnApplyWindowInsetsListener(scrollView) { _, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            outerContainer.setPadding(
                dp(24) + insets.left,
                dp(24) + insets.top,
                dp(24) + insets.right,
                dp(24) + insets.bottom,
            )
            windowInsets
        }

        val card = LinearLayout(context).apply {
            orientation = if (isLandscape) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = if (isLandscape) Gravity.CENTER_VERTICAL else Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
            elevation = dp(8).toFloat()
            background = GradientDrawable().apply {
                setColor(cardColor)
                setStroke(dp(1), borderColor)
                cornerRadius = dp(24).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }

        val title = TextView(context).apply {
            text = "Ambil Jeda Sejenak"
            setTextColor(textColor)
            textSize = if (isLandscape) 20f else 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(context).apply {
            text = "Tarik napas pelan 4 detik • Tahan 4 detik • Hembuskan 4 detik."
            setTextColor(mutedColor)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(16))
        }

        val ringSize = dp(if (isLandscape) 120 else 136)
        val breathingRingView = BreathingRingView(
            context = context,
            ringStrokeColor = primaryColor,
            softFillColor = softRingColor,
        ).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
        }

        val countdownText = TextView(context).apply {
            text = "15"
            setTextColor(primaryColor)
            textSize = if (isLandscape) 34f else 40f
            typeface = Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            )
        }

        val breathingContainer = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(ringSize, ringSize).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
            addView(breathingRingView)
            addView(countdownText)
        }

        val breathingPhaseText = TextView(context).apply {
            text = PHASE_INHALE
            setTextColor(primaryColor)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, if (isLandscape) 0 else dp(20))
        }

        val exitButton = Button(context).apply {
            text = "Tutup Aplikasi & Istirahat"
            setTextColor(onPrimaryColor)
            isAllCaps = false
            textSize = 14f
            minimumHeight = dp(48)
            setPadding(dp(24), dp(12), dp(24), dp(12))
            background = GradientDrawable().apply {
                setColor(primaryColor)
                cornerRadius = dp(999).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            isEnabled = false
            alpha = 0.5f
            setOnClickListener {
                val callback = activePauseExitCallback
                clearAllOverlaysInternal()
                callback?.invoke()
            }
        }

        val snoozeButton = TextView(context).apply {
            text = "Lanjut 5 Menit (Sadar)"
            setTextColor(mutedColor)
            textSize = 14f
            minHeight = dp(44)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(14), dp(16), dp(8))
            isEnabled = false
            alpha = 0.4f
            setOnClickListener {
                val callback = activePauseSnoozeCallback
                clearAllOverlaysInternal()
                callback?.invoke()
            }
        }

        if (isLandscape) {
            val leftColumn = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, 0, dp(20), 0)
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    0.42f,
                )
            }
            leftColumn.addView(breathingContainer)
            leftColumn.addView(breathingPhaseText)

            val rightColumn = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    0.58f,
                )
            }
            rightColumn.addView(title)
            rightColumn.addView(subtitle)
            rightColumn.addView(exitButton)
            rightColumn.addView(snoozeButton)

            card.addView(leftColumn)
            card.addView(rightColumn)
        } else {
            card.addView(title)
            card.addView(subtitle)
            card.addView(breathingContainer)
            card.addView(breathingPhaseText)
            card.addView(exitButton)
            card.addView(snoozeButton)
        }

        outerContainer.addView(card)
        scrollView.addView(outerContainer)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        runCatching {
            windowManager.addView(scrollView, params)
            pauseOverlayView = scrollView
            scrollView.requestFocus()
            ViewCompat.requestApplyInsets(scrollView)

            val animatorsEnabled = ValueAnimator.areAnimatorsEnabled()
            if (animatorsEnabled) {
                startBreathingAnimation(breathingRingView, breathingPhaseText)
            } else {
                breathingRingView.setProgress(0.65f)
            }

            activeCountdown = object : CountDownTimer(PAUSE_DURATION_MS, 1_000L) {
                override fun onTick(millisUntilFinished: Long) {
                    val seconds = ((millisUntilFinished + 999L) / 1_000L).coerceAtLeast(1L)
                    countdownText.text = seconds.toString()
                    if (!animatorsEnabled) {
                        val elapsedSec = ((PAUSE_DURATION_MS - millisUntilFinished) / 1_000L).toInt()
                        val phaseIdx = (elapsedSec / 4) % 3
                        breathingPhaseText.text = when (phaseIdx) {
                            0 -> PHASE_INHALE
                            1 -> PHASE_HOLD
                            else -> PHASE_EXHALE
                        }
                    }
                }

                override fun onFinish() {
                    countdownText.text = "Siap"
                    exitButton.isEnabled = true
                    exitButton.alpha = 1f
                    snoozeButton.isEnabled = true
                    snoozeButton.alpha = 1f
                }
            }.start()
        }
    }

    private fun startBreathingAnimation(
        ringView: BreathingRingView,
        phaseLabel: TextView,
    ) {
        breathingAnimator?.cancel()
        breathingAnimator = ValueAnimator.ofFloat(0f, 3f).apply {
            duration = BREATHING_CYCLE_MS * 3L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                val value = animator.animatedValue as Float
                when {
                    value < 1f -> {
                        phaseLabel.text = PHASE_INHALE
                        ringView.setProgress(easeInOut(value))
                    }

                    value < 2f -> {
                        phaseLabel.text = PHASE_HOLD
                        ringView.setProgress(1f)
                    }

                    else -> {
                        phaseLabel.text = PHASE_EXHALE
                        ringView.setProgress(1f - easeInOut(value - 2f))
                    }
                }
            }
            start()
        }
    }

    private fun easeInOut(t: Float): Float {
        val clamped = t.coerceIn(0f, 1f)
        return (0.5 - 0.5 * cos(PI * clamped)).toFloat()
    }

    private fun removePauseOverlayInternal() {
        breathingAnimator?.cancel()
        breathingAnimator = null
        activeCountdown?.cancel()
        activeCountdown = null
        removeViewSafely(pauseOverlayView)
        pauseOverlayView = null
    }

    private fun applyOptionalSystemGrayscaleInternal(enable: Boolean) {
        if (!hasWriteSecureSettingsPermission()) return
        if (!enable && !grayscaleAppliedByJeda) return

        runCatching {
            Settings.Secure.putInt(
                context.contentResolver,
                "accessibility_display_daltonizer_enabled",
                if (enable) 1 else 0,
            )
            if (enable) {
                Settings.Secure.putInt(
                    context.contentResolver,
                    "accessibility_display_daltonizer",
                    0,
                )
            }
            grayscaleAppliedByJeda = enable
        }
    }

    private fun computeSafeAreaInsets(): SafeAreaInsets {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.statusBars() or
                    WindowInsets.Type.navigationBars() or
                    WindowInsets.Type.displayCutout(),
            )
            val bounds = metrics.bounds
            return SafeAreaInsets(
                top = (insets.top + dp(12)).coerceAtLeast(dp(24)),
                bottom = insets.bottom.coerceAtLeast(dp(16)),
                horizontal = maxOf(insets.left, insets.right, dp(12)),
                widthPx = bounds.width(),
                heightPx = bounds.height(),
            )
        }
        val dm = context.resources.displayMetrics
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusBarHeight = if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
        return SafeAreaInsets(
            top = maxOf(statusBarHeight + dp(12), dp(48)),
            bottom = dp(24),
            horizontal = dp(12),
            widthPx = dm.widthPixels,
            heightPx = dm.heightPixels,
        )
    }

    private fun removeViewSafely(view: View?) {
        if (view != null) {
            runCatching { windowManager.removeView(view) }
        }
    }

    private fun isDarkTheme(): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private data class SafeAreaInsets(
        val top: Int,
        val bottom: Int,
        val horizontal: Int,
        val widthPx: Int,
        val heightPx: Int,
    )

    private class BreathingRingView(
        context: Context,
        ringStrokeColor: Int,
        softFillColor: Int,
    ) : View(context) {

        private var progress: Float = 0f

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = softFillColor
        }

        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * context.resources.displayMetrics.density
            color = Color.argb(
                135,
                Color.red(ringStrokeColor),
                Color.green(ringStrokeColor),
                Color.blue(ringStrokeColor),
            )
        }

        fun setProgress(value: Float) {
            val clamped = value.coerceIn(0f, 1f)
            if (clamped != progress) {
                progress = clamped
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val maxRadius = (minOf(width, height) / 2f) - ringPaint.strokeWidth
            if (maxRadius <= 0f) return

            val outerRadius = maxRadius * (0.62f + 0.38f * progress)
            val innerRadius = maxRadius * (0.50f + 0.32f * progress)

            canvas.drawCircle(cx, cy, outerRadius, fillPaint)
            canvas.drawCircle(cx, cy, innerRadius, ringPaint)
        }
    }

    private companion object {
        const val PAUSE_DURATION_MS = 15_000L
        const val BREATHING_CYCLE_MS = 4_000L
        const val PHASE_INHALE = "Tarik napas pelan"
        const val PHASE_HOLD = "Tahan sejenak"
        const val PHASE_EXHALE = "Hembuskan pelan"
    }
}
