package io.github.omerinero.aleakeys.flutter

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowInsets
import io.flutter.plugin.common.MethodChannel
import io.github.omerinero.aleakeys.AleaEvent
import io.github.omerinero.aleakeys.AleaKeyboard

/** Contains the keyboard and tells Flutter which height it needs. */
@SuppressLint("ViewConstructor")
internal class KeyboardHostView(context: Context, private val channel: MethodChannel) :
    ViewGroup(context), ViewTreeObserver.OnGlobalLayoutListener {
    private var keyboard: AleaKeyboard? = null
    private var reportedHeight = -1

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
        super.onDetachedFromWindow()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyBackground()
    }

    /** The keyboard always gets the height that it needs, also before Flutter gives it to this view. */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(width, MeasureSpec.getSize(heightMeasureSpec))
        getChildAt(0)?.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        getChildAt(0)?.run { layout(0, 0, measuredWidth, measuredHeight) }
    }

    /** Also called when only the position in the window or the insets changed. */
    override fun onGlobalLayout() {
        val view = getChildAt(0) ?: return
        if (width == 0) return
        val height = view.measuredHeight + coveredInset()
        if (height == reportedHeight) return
        reportedHeight = height
        channel.invokeMethod("height", (height / resources.displayMetrics.density).toDouble())
    }

    /** The part of the bottom safe area that this view covers. */
    private fun coveredInset(): Int {
        val insets = rootWindowInsets ?: return 0
        val inset = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            insets.getInsets(WindowInsets.Type.navigationBars() or WindowInsets.Type.displayCutout()).bottom
        } else {
            @Suppress("DEPRECATION")
            insets.stableInsetBottom
        }
        val location = IntArray(2).also(::getLocationInWindow)
        return (location[1] + height - (rootView.height - inset)).coerceIn(0, inset)
    }

    /** The area below the keys has the color of the keyboard. */
    private fun applyBackground() {
        val theme = keyboard?.config?.theme ?: return
        val isNight = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        setBackgroundColor((if (isNight) theme.darkColors else theme.lightColors).background)
    }
}
