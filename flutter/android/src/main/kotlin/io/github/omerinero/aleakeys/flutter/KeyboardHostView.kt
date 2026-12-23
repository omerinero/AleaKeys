package io.github.omerinero.aleakeys.flutter

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowInsets
import io.flutter.embedding.android.FlutterView
import io.flutter.plugin.common.MethodChannel
import io.github.omerinero.aleakeys.AleaEvent
import io.github.omerinero.aleakeys.AleaKeyboard

/** Contains the keyboard and tells Flutter which height it needs. */
@SuppressLint("ViewConstructor")
internal class KeyboardHostView(context: Context, private val channel: MethodChannel) :
    ViewGroup(context), ViewTreeObserver.OnGlobalLayoutListener {
    private var keyboard: AleaKeyboard? = null
    private var reportedHeight = -1
    private var sides = Rect()
    private var place = emptyList<Int>()
    private val updateSides = Runnable { apply(coveredInsets()) }

    /** Replaces the current keyboard, whose input is wiped. */
    fun start(arguments: KeyboardArguments) {
        stop()
        val keyboard = AleaKeyboard(arguments.config)
        this.keyboard = keyboard
        keyboard.onEvent = { event ->
            when (event) {
                is AleaEvent.InputChanged -> channel.invokeMethod("inputChanged", event.length)
                AleaEvent.Reshuffled -> channel.invokeMethod("reshuffled", null)
                AleaEvent.Confirmed -> channel.invokeMethod("confirmed", null)
                AleaEvent.SendRequested -> channel.invokeMethod("sendRequested", null)
            }
        }
        val length = arguments.length ?: arguments.config.profile.defaultLength
        keyboard.startSecureEntry(this, length) { input ->
            // The channel copies the bytes to its message before it returns.
            input.withBytes { bytes -> channel.invokeMethod("submit", bytes) }
            input.wipe()
        }
        applyBackground()
    }

    fun stop() {
        keyboard?.detach()
        keyboard = null
    }

    fun reshuffle() {
        keyboard?.reshuffle()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnGlobalLayoutListener(this)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnGlobalLayoutListener(this)
        stopFollowing()
        super.onDetachedFromWindow()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyBackground()
    }

    /** The keyboard always gets the height that it needs, also before Flutter gives it to this view. */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        screen()?.takeIf { fills(it, width) }?.let { sides = it.coveredInsets() }
        setMeasuredDimension(width, MeasureSpec.getSize(heightMeasureSpec))
        getChildAt(0)?.measure(
            MeasureSpec.makeMeasureSpec(maxOf(0, width - sides.left - sides.right), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        getChildAt(0)?.run { layout(sides.left, 0, sides.left + measuredWidth, measuredHeight) }
    }

    /** Also called when only the position in the window or the insets changed. */
    override fun onGlobalLayout() {
        val view = getChildAt(0) ?: return
        if (width == 0) return
        followSides()
        val height = view.measuredHeight + coveredInsets().bottom
        if (height == reportedHeight) return
        reportedHeight = height
        channel.invokeMethod("height", (height / resources.displayMetrics.density).toDouble())
    }

    /**
     * Page transitions move this view sideways. The keys must not change their size meanwhile, so the insets
     * are those of the position where the transition ends.
     */
    private fun followSides() {
        val screen = screen() ?: return
        // With the width of the screen, it can only end at both edges.
        if (fills(screen, width)) {
            stopFollowing()
            return apply(screen.coveredInsets())
        }
        val safeArea = rootWindowInsets?.safeArea() ?: return
        val x = xInWindow()
        val newPlace = listOf(x, width, rootView.width, safeArea.left, safeArea.right)
        if (newPlace == place) return
        // Without a transition, the first place is final. A screen that slides in starts partly outside.
        val isInside = x >= screen.xInWindow() && x + width <= screen.xInWindow() + screen.width
        if (place.isEmpty() && isInside) apply(coveredInsets())
        place = newPlace
        removeCallbacks(updateSides)
        postDelayed(updateSides, SETTLE_MILLISECONDS)
    }

    /** The insets are updated again when this view comes back to the same place. */
    private fun stopFollowing() {
        removeCallbacks(updateSides)
        place = emptyList()
    }

    /** The view of Flutter, which does not move in page transitions. It may be smaller than the window. */
    private fun screen(): View? = generateSequence(parent) { it.parent }.firstOrNull { it is FlutterView } as View?

    /** Page transitions may also make this view a little narrower while they run. */
    private fun fills(screen: View, width: Int) = width >= screen.width * 0.98f

    private fun apply(newSides: Rect) {
        if (newSides.left == sides.left && newSides.right == sides.right) return
        sides = newSides
        requestLayout()
    }

    private fun View.xInWindow() = IntArray(2).also(::getLocationInWindow)[0]

    /** The parts of the safe area that a view covers. The top is not used. */
    private fun View.coveredInsets(): Rect {
        val safeArea = rootWindowInsets?.safeArea() ?: return Rect()
        val (x, y) = IntArray(2).also(::getLocationInWindow)
        return Rect(
            (safeArea.left - x).coerceIn(0, safeArea.left),
            0,
            (x + width - (rootView.width - safeArea.right)).coerceIn(0, safeArea.right),
            (y + height - (rootView.height - safeArea.bottom)).coerceIn(0, safeArea.bottom),
        )
    }

    private fun WindowInsets.safeArea(): Rect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val area = getInsets(WindowInsets.Type.navigationBars() or WindowInsets.Type.displayCutout())
            return Rect(area.left, 0, area.right, area.bottom)
        }
        // The stable insets do not include the cutout.
        val cutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) displayCutout else null
        @Suppress("DEPRECATION")
        return Rect(
            maxOf(stableInsetLeft, cutout?.safeInsetLeft ?: 0),
            0,
            maxOf(stableInsetRight, cutout?.safeInsetRight ?: 0),
            maxOf(stableInsetBottom, cutout?.safeInsetBottom ?: 0),
        )
    }

    /** The area around the keys has the color of the keyboard. */
    private fun applyBackground() {
        val theme = keyboard?.config?.theme ?: return
        val isNight = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        setBackgroundColor((if (isNight) theme.darkColors else theme.lightColors).background)
    }

    private companion object {
        /** Without movement for this time, the position is final. */
        const val SETTLE_MILLISECONDS = 300L
    }
}
