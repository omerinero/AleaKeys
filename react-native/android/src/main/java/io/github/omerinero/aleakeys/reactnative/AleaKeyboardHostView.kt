package io.github.omerinero.aleakeys.reactnative

import android.annotation.SuppressLint
import android.graphics.Rect
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowInsets
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.WritableMap
import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.uimanager.UIManagerHelper
import com.facebook.react.uimanager.events.Event
import io.github.omerinero.aleakeys.AleaEvent
import io.github.omerinero.aleakeys.AleaKeyboard

/** Contains the native keyboard, reports the height that it needs, and forwards its events. */
@SuppressLint("ViewConstructor")
internal class AleaKeyboardHostView(private val reactContext: ThemedReactContext) :
    ViewGroup(reactContext), ViewTreeObserver.OnPreDrawListener {
    private var options: AleaOptions? = null
    private var isActive = false
    private var keyboard: AleaKeyboard? = null
    private var reportedHeight = 0f
    private var basePadding = Rect()
    private var safeArea = Rect()
    private val updateLayout = Runnable(::layoutKeyboard)

    /** Starts over with empty input, unless [newOptions] are the current ones. */
    fun start(newOptions: AleaOptions) {
        if (newOptions == options) return
        options = newOptions
        restart()
    }

    /**
     * There is no keyboard while this is not active: React also creates, and keeps, the views of a hidden
     * `Activity`.
     */
    fun setActive(active: Boolean) {
        if (active == isActive) return
        isActive = active
        restart()
    }

    private fun restart() {
        keyboard?.detach()
        keyboard = null
        val options = options
        if (options == null || !isActive) return
        keyboard = AleaKeyboard(options.config).also {
            it.onEvent = ::send
            it.startSecureEntry(this, options.length) { buffer ->
                val bytes = Arguments.createArray()
                buffer.withBytes { input -> input.forEach { byte -> bytes.pushInt(byte.toInt()) } }
                buffer.wipe()
                emit("topSubmitBytes", Arguments.createMap().apply { putArray("bytes", bytes) })
            }
        }
        val view = getChildAt(0)
        basePadding = Rect(view.paddingLeft, view.paddingTop, view.paddingRight, view.paddingBottom)
        safeArea = Rect()
        layoutKeyboard()
    }

    fun stop() {
        options = null
        restart()
    }

    fun reshuffle() {
        keyboard?.reshuffle()
    }

    private fun send(event: AleaEvent) {
        val (type, length) = when (event) {
            is AleaEvent.InputChanged -> "inputChanged" to event.length
            AleaEvent.Reshuffled -> "reshuffled" to 0
            AleaEvent.Confirmed -> "confirmed" to 0
            AleaEvent.SendRequested -> "sendRequested" to 0
        }
        emit("topKeyboardEvent", Arguments.createMap().apply {
            putString("type", type)
            putInt("length", length)
        })
    }

    private fun emit(name: String, data: WritableMap) {
        UIManagerHelper.getEventDispatcher(reactContext)
            ?.dispatchEvent(KeyboardEvent(UIManagerHelper.getSurfaceId(this), id, name, data))
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(this)
        emit("topViewReady", Arguments.createMap())
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(this)
        super.onDetachedFromWindow()
    }

    /** The safe area can change without a layout of this view, for example when a parent moves. */
    override fun onPreDraw(): Boolean {
        if (safeArea != currentSafeArea()) layoutKeyboard()
        return true
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) = layoutKeyboard()

    /** React Native ignores layout requests, but the keyboard needs them when its keys change. */
    override fun requestLayout() {
        super.requestLayout()
        // Null while the superclass is being created.
        @Suppress("UNNECESSARY_SAFE_CALL", "SENSELESS_COMPARISON")
        if (updateLayout != null) {
            removeCallbacks(updateLayout)
            post(updateLayout)
        }
    }

    private fun layoutKeyboard() {
        val view = getChildAt(0) ?: return
        if (width == 0) return
        val area = currentSafeArea()
        if (area != safeArea) {
            safeArea = area
            view.setPadding(
                basePadding.left + area.left,
                basePadding.top,
                basePadding.right + area.right,
                basePadding.bottom + area.bottom,
            )
        }
        view.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
        )
        view.layout(0, 0, width, view.measuredHeight)
        val newHeight = view.measuredHeight / resources.displayMetrics.density
        if (newHeight == reportedHeight) return
        reportedHeight = newHeight
        emit("topHeightChange", Arguments.createMap().apply { putDouble("height", newHeight.toDouble()) })
    }

    /**
     * How much of this view is under the system bars or the display cutout. Scrolling and
     * animations are ignored, so that they do not change the height.
     */
    private fun currentSafeArea(): Rect {
        val root = rootView
        val insets = rootWindowInsets ?: return safeArea
        var left = 0
        var bottom = height
        var view: View = this
        while (view !== root) {
            left += view.left
            bottom += view.top
            view = view.parent as? View ?: break
        }
        val bars = insets.systemBars()
        return Rect(
            (bars.left - left).coerceIn(0, bars.left),
            0,
            (left + width - (root.width - bars.right)).coerceIn(0, bars.right),
            (bottom - (root.height - bars.bottom)).coerceIn(0, bars.bottom),
        )
    }

    @Suppress("DEPRECATION")
    private fun WindowInsets.systemBars(): Rect {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            // The stable insets do not include the cutout.
            val cutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) displayCutout else null
            return Rect(
                maxOf(stableInsetLeft, cutout?.safeInsetLeft ?: 0),
                maxOf(stableInsetTop, cutout?.safeInsetTop ?: 0),
                maxOf(stableInsetRight, cutout?.safeInsetRight ?: 0),
                maxOf(stableInsetBottom, cutout?.safeInsetBottom ?: 0),
            )
        }
        val bars = getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        return Rect(bars.left, bars.top, bars.right, bars.bottom)
    }
}

private class KeyboardEvent(surfaceId: Int, viewId: Int, private val name: String, private val data: WritableMap) :
    Event<KeyboardEvent>(surfaceId, viewId) {
    override fun getEventName(): String = name

    override fun getEventData(): WritableMap = data

    /** Every event matters: the lengths and the order of the events are part of the API. */
    override fun canCoalesce(): Boolean = false
}
