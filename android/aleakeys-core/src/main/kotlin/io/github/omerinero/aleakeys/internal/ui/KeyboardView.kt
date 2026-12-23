package io.github.omerinero.aleakeys.internal.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.LinearLayout
import io.github.omerinero.aleakeys.AleaConfig
import io.github.omerinero.aleakeys.AleaHaptics
import io.github.omerinero.aleakeys.internal.attach.KeyboardSession
import io.github.omerinero.aleakeys.internal.engine.DeleteRepeat
import io.github.omerinero.aleakeys.internal.engine.Numerals
import io.github.omerinero.aleakeys.internal.engine.TouchGuard
import io.github.omerinero.aleakeys.internal.model.Key
import io.github.omerinero.aleakeys.internal.model.KeyRow
import kotlin.math.roundToInt

/** Draws the state of [session] and forwards the touches. Keys look the same while pressed. */
@SuppressLint("ViewConstructor")
internal class KeyboardView(
    context: Context,
    private val session: KeyboardSession,
    private val config: AleaConfig,
) : LinearLayout(context) {
    private val metrics = KeyboardMetrics(config.theme)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val touchGuard = TouchGuard()
    private val keyViews = mutableListOf<KeyView>()
    private var shape: List<Pair<Boolean, List<Int>>>? = null
    private var touchedView: KeyView? = null
    private var touchedPointer = -1
    private val hold = Runnable(::onHold)
    private var protectedRoot: View? = null

    init {
        orientation = VERTICAL
        isSoundEffectsEnabled = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setInsets(Rect())
        updateKeys()
    }

    /** Keeps the keys out of [insets]. The background still fills them. */
    fun setInsets(insets: Rect) {
        val padding = dp(config.theme.keySpacing / 2)
        setPadding(padding + insets.left, padding, padding + insets.right, padding + insets.bottom)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        session.onStateChanged = ::updateKeys
        if (config.blockScreenCapture) protectedRoot = rootView.also(ScreenCaptureBlocker::acquire)
        session.show()
    }

    override fun onDetachedFromWindow() {
        protectedRoot?.let(ScreenCaptureBlocker::release)
        protectedRoot = null
        session.onStateChanged = null
        cancelTouch()
        session.wipe()
        super.onDetachedFromWindow()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // The language of the labels may have changed.
        updateKeys()
        applyColors()
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = true

    /** Touches between keys end here too, so that they do not reach the views behind the keyboard. */
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val pointer = event.getPointerId(event.actionIndex)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val view = keyViews.find { it.contains(event, event.actionIndex, margin = 0) }
                if (view != null && touchGuard.touchDown(pointer, view.key)) {
                    touchedView = view
                    touchedPointer = pointer
                    postDelayed(hold, DeleteRepeat.DELAY_MILLISECONDS)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(touchedPointer)
                if (index >= 0 && touchedView?.contains(event, index, touchSlop) != true) cancelTouch()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val view = touchedView
                if (pointer == touchedPointer) stopFollowing()
                if (touchGuard.touchUp(pointer, view?.key) && view != null) press(view.key)
            }
            MotionEvent.ACTION_CANCEL -> cancelTouch()
        }
        return true
    }

    private fun cancelTouch() {
        touchGuard.touchCancelled(touchedPointer)
        stopFollowing()
    }

    private fun stopFollowing() {
        touchedView = null
        removeCallbacks(hold)
    }

    /** Repetitions do not vibrate. */
    private fun onHold() {
        val key = touchedView?.key
        if (touchGuard.touchHeld(touchedPointer, key) && key != null) session.press(key)
        // The app may have removed the keyboard when it was told about the press.
        if (touchedView != null) postDelayed(hold, DeleteRepeat.INTERVAL_MILLISECONDS)
    }

    private fun KeyView.contains(event: MotionEvent, index: Int, margin: Int): Boolean {
        val bounds = Rect(-margin, -margin, width + margin, height + margin)
        offsetDescendantRectToMyCoords(this, bounds)
        return bounds.contains(event.getX(index).toInt(), event.getY(index).toInt())
    }

    private fun press(key: Key) {
        if (config.haptics == AleaHaptics.Uniform) {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        session.press(key)
    }

    private fun updateKeys() {
        val rows = session.state.rows
        val newShape = rows.map { row -> row.hasFixedKeys to row.keys.map(row::width) }
        if (newShape != shape) {
            shape = newShape
            buildRows(rows)
            applyColors()
        }
        val numerals = Numerals(config.numerals, resources.configuration.locales[0])
        keyViews.zip(rows.flatMap { it.keys }).forEach { (view, key) -> view.show(key, session.state.shift, numerals) }
    }

    private fun buildRows(rows: List<KeyRow>) {
        cancelTouch()
        removeAllViews()
        keyViews.clear()
        val margin = dp(config.theme.keySpacing / 2)
        rows.forEachIndexed { index, row ->
            val isTopBar = session.state.hasTopBar && index == 0
            val rowView = LinearLayout(context)
            // Labels have different sizes, and aligning their baselines would misalign the keys.
            rowView.isBaselineAligned = false
            if (isTopBar) rowView.gravity = Gravity.END
            if (!row.hasFixedKeys) {
                rowView.gravity = Gravity.CENTER_HORIZONTAL
                rowView.weightSum = session.state.columns.toFloat()
                // Only the fixed keys follow the layout direction.
                rowView.layoutDirection = LAYOUT_DIRECTION_LTR
            }
            row.keys.forEach { key ->
                val view = KeyView(context, config.theme, key, ::press)
                val width = row.width(key)
                // A wide key also takes the gaps between the keys that it replaces.
                val height = dp(metrics.keyHeight(row, session.state))
                val params =
                    if (isTopBar) LayoutParams(dp(metrics.topBarHeight), height)
                    else LayoutParams(2 * margin * (width - 1), height, width.toFloat())
                params.setMargins(margin, margin, margin, margin)
                rowView.addView(view, params)
                keyViews += view
            }
            addView(rowView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
    }

    private fun applyColors() {
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val colors = if (isNight) config.theme.darkColors else config.theme.lightColors
        setBackgroundColor(colors.background)
        keyViews.forEachIndexed { index, view ->
            view.setTextColor(colors.label)
            // The key of the top bar is only an icon.
            if (session.state.hasTopBar && index == 0) return@forEachIndexed
            view.background = GradientDrawable().apply {
                setColor(colors.key)
                cornerRadius = dp(config.theme.cornerRadius).toFloat()
            }
        }
    }

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()
}
