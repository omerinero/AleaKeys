package io.github.omerinero.aleakeys.internal.attach

import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import io.github.omerinero.aleakeys.internal.ui.KeyboardView

/** Shows [keyboard] at the bottom of the window of [editText] while the field is focused. */
internal class FieldPresenter(
    private val editText: EditText,
    private val keyboard: KeyboardView,
) : View.OnAttachStateChangeListener {
    private val focusListener = ViewTreeObserver.OnGlobalFocusChangeListener { _, _ -> update() }
    // The insets arrive before the layout, when the content still has its old place.
    private val layoutListener = ViewTreeObserver.OnGlobalLayoutListener(::updateInsets)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var observer: ViewTreeObserver? = null
    private var backHandlers: List<BackHandler> = emptyList()
    private var focusHolder: View? = null
    private var content: FrameLayout? = null
    private var showedSoftInputOnFocus = true

    init {
        keyboard.setOnApplyWindowInsetsListener { _, insets ->
            updateInsets()
            insets
        }
        keyboard.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> keepFieldVisible() }
    }

    fun start() {
        showedSoftInputOnFocus = editText.showSoftInputOnFocus
        editText.showSoftInputOnFocus = false
        editText.addOnAttachStateChangeListener(this)
        if (editText.isAttachedToWindow) onViewAttachedToWindow(editText)
    }

    fun stop() {
        editText.removeOnAttachStateChangeListener(this)
        stopObserving()
        releaseFocusHolder()
        hide()
        editText.showSoftInputOnFocus = showedSoftInputOnFocus
    }

    override fun onViewAttachedToWindow(view: View) {
        observer = editText.viewTreeObserver.also {
            it.addOnGlobalFocusChangeListener(focusListener)
            it.addOnGlobalLayoutListener(layoutListener)
        }
        // The field may have moved to another window before the pending hide() ran.
        if (content?.rootView !== editText.rootView) hide()
        update()
    }

    override fun onViewDetachedFromWindow(view: View) {
        stopObserving()
        // When the whole window goes away, the parent of the keyboard is iterating over its children
        // right now, and removing one of them would crash it.
        mainHandler.post { if (!editText.isAttachedToWindow) hide() }
    }

    private fun stopObserving() {
        observer?.takeIf { it.isAlive }?.let {
            it.removeOnGlobalFocusChangeListener(focusListener)
            it.removeOnGlobalLayoutListener(layoutListener)
        }
        observer = null
    }

    private fun update() {
        if (focusHolder?.isFocused == false) releaseFocusHolder()
        if (editText.hasFocus()) show() else hide()
    }

    private fun show() {
        if (content != null) return
        val content = editText.rootView.findViewById<FrameLayout>(android.R.id.content) ?: return
        this.content = content
        // Another field may have left the system keyboard open.
        if (Build.VERSION.SDK_INT >= 30) {
            editText.windowInsetsController?.hide(WindowInsets.Type.ime())
        } else {
            editText.context.getSystemService(InputMethodManager::class.java)
                ?.hideSoftInputFromWindow(editText.windowToken, 0)
        }
        updateInsets()
        content.addView(keyboard, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
        keyboard.requestApplyInsets()
        // Apps that do not use back callbacks still get the back button as a key event, also on
        // Android 13 and later. Only one of the two receives it.
        backHandlers = buildList {
            add(BackKey(::dismiss))
            if (Build.VERSION.SDK_INT >= 33) add(BackCallback(::dismiss))
        }
        backHandlers.forEach { it.start(editText) }
    }

    /** Closes the keyboard, and leaves no field focused. */
    fun dismiss() {
        val content = content
        // Losing the focus lets the next tap on the field show the keyboard again.
        if (Build.VERSION.SDK_INT >= 28 || content == null) {
            editText.clearFocus()
        } else {
            // Before Android 9, a view that clears its focus gives it to the first field of the screen,
            // which would show a keyboard again. The content holds it until a field takes it.
            content.isFocusableInTouchMode = true
            content.requestFocus()
            focusHolder = content
        }
        hide()
    }

    private fun releaseFocusHolder() {
        focusHolder?.isFocusableInTouchMode = false
        focusHolder = null
    }

    private fun hide() {
        val content = content ?: return
        this.content = null
        backHandlers.forEach { it.stop(editText) }
        backHandlers = emptyList()
        content.removeView(keyboard)
        content.moveAppContent(0f)
    }

    private fun updateInsets() {
        content?.let { keyboard.setInsets(it.coveredInsets()) }
    }

    /** Moves the app content up when the keyboard would cover the field. */
    private fun keepFieldVisible() {
        val content = content ?: return
        val offset = content.getChildAt(0).translationY
        val fieldBottom = editText.bottomInWindow() - offset
        val keyboardTop = keyboard.bottomInWindow() - keyboard.height
        content.moveAppContent(minOf(0f, keyboardTop - fieldBottom))
    }

    private fun FrameLayout.moveAppContent(offset: Float) {
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child !== keyboard) child.translationY = offset
        }
    }

    /**
     * The space inside the padding of the content that the system bars and the display cutout cover. It is
     * measured from the root insets because the insets dispatched to the content may have been consumed by
     * its ancestors.
     */
    private fun View.coveredInsets(): Rect {
        val safeArea = rootWindowInsets?.safeArea() ?: return Rect()
        val (x, y) = IntArray(2).also(::getLocationInWindow)
        return Rect(
            maxOf(0, safeArea.left - (x + paddingLeft)),
            0,
            maxOf(0, safeArea.right - (rootView.width - (x + width - paddingRight))),
            maxOf(0, safeArea.bottom - (rootView.height - (y + height - paddingBottom))),
        )
    }

    private fun WindowInsets.safeArea(): Rect {
        if (Build.VERSION.SDK_INT >= 30) {
            val area = getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            return Rect(area.left, 0, area.right, area.bottom)
        }
        // These insets may leave out the cutout. The system keyboard is hidden while this keyboard is
        // shown, so it is not part of them.
        @Suppress("DEPRECATION")
        val area = Rect(systemWindowInsetLeft, 0, systemWindowInsetRight, systemWindowInsetBottom)
        if (Build.VERSION.SDK_INT >= 28) {
            displayCutout?.let {
                area.left = maxOf(area.left, it.safeInsetLeft)
                area.right = maxOf(area.right, it.safeInsetRight)
                area.bottom = maxOf(area.bottom, it.safeInsetBottom)
            }
        }
        return area
    }

    private fun View.bottomInWindow(): Int {
        val location = IntArray(2)
        getLocationInWindow(location)
        return location[1] + height
    }
}

/** Closes the keyboard with the back gesture or button, which would otherwise leave the screen. */
private interface BackHandler {
    fun start(editText: EditText)
    fun stop(editText: EditText)
}

// `RequiresApi` would need AndroidX, and the library has no dependencies. Only `show()` creates it.
@SuppressLint("UseRequiresApi")
@TargetApi(33)
private class BackCallback(onBack: () -> Unit) : BackHandler {
    private val callback = OnBackInvokedCallback(onBack)
    private var dispatcher: OnBackInvokedDispatcher? = null

    override fun start(editText: EditText) {
        dispatcher = editText.findOnBackInvokedDispatcher()?.also {
            it.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY, callback)
        }
    }

    override fun stop(editText: EditText) {
        dispatcher?.unregisterOnBackInvokedCallback(callback)
        dispatcher = null
    }
}

/**
 * The back button as a key event, sent to the focused view: before Android 13, and later in apps that do
 * not use back callbacks. This replaces the key listener of the field while the keyboard is shown,
 * because a view cannot report its own listener.
 */
private class BackKey(private val onBack: () -> Unit) : BackHandler {
    override fun start(editText: EditText) {
        editText.setOnKeyListener { _, keyCode, event ->
            if (keyCode != KeyEvent.KEYCODE_BACK) return@setOnKeyListener false
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) onBack()
            true
        }
    }

    override fun stop(editText: EditText) = editText.setOnKeyListener(null)
}
