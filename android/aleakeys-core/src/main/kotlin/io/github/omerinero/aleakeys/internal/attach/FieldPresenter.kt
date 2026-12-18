package io.github.omerinero.aleakeys.internal.attach

import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.ViewTreeObserver
import android.view.WindowInsets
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
    private val backCallback = OnBackInvokedCallback {
        // Losing the focus lets the next tap on the field show the keyboard again.
        editText.clearFocus()
        hide()
    }
    private val mainHandler = Handler(Looper.getMainLooper())
    private var observer: ViewTreeObserver? = null
    private var backDispatcher: OnBackInvokedDispatcher? = null
    private var content: FrameLayout? = null
    private var showedSoftInputOnFocus = true

    init {
        keyboard.setOnApplyWindowInsetsListener { _, insets ->
            content?.let { keyboard.setBottomInset(it.bottomInset()) }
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
        hide()
        editText.showSoftInputOnFocus = showedSoftInputOnFocus
    }

    override fun onViewAttachedToWindow(view: View) {
        observer = editText.viewTreeObserver.also { it.addOnGlobalFocusChangeListener(focusListener) }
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
        observer?.takeIf { it.isAlive }?.removeOnGlobalFocusChangeListener(focusListener)
        observer = null
    }

    private fun update() = if (editText.hasFocus()) show() else hide()

    private fun show() {
        if (content != null) return
        val content = editText.rootView.findViewById<FrameLayout>(android.R.id.content) ?: return
        this.content = content
        // Another field may have left the system keyboard open.
        editText.windowInsetsController?.hide(WindowInsets.Type.ime())
        keyboard.setBottomInset(content.bottomInset())
        content.addView(keyboard, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
        keyboard.requestApplyInsets()
        backDispatcher = editText.findOnBackInvokedDispatcher()?.also {
            it.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY, backCallback)
        }
    }

    private fun hide() {
        val content = content ?: return
        this.content = null
        backDispatcher?.unregisterOnBackInvokedCallback(backCallback)
        backDispatcher = null
        content.removeView(keyboard)
        content.moveAppContent(0f)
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
     * Part of the content covered by the system bars. It is measured from the root insets because
     * the insets dispatched to the content may have been consumed by its ancestors.
     */
    private fun View.bottomInset(): Int {
        val systemBars = rootWindowInsets?.getInsets(WindowInsets.Type.systemBars())?.bottom ?: 0
        return maxOf(0, systemBars - (rootView.height - bottomInWindow()))
    }

    private fun View.bottomInWindow(): Int {
        val location = IntArray(2)
        getLocationInWindow(location)
        return location[1] + height
    }
}
