package io.github.omerinero.aleakeys.internal.ui

import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import io.github.omerinero.aleakeys.internal.InternalAleaKeysApi

/**
 * Keeps `FLAG_SECURE` set on a window while at least one keyboard is visible in it.
 *
 * Windows are identified by their root view. The context of a view only leads to the window of the
 * activity, which is the wrong one when the keyboard is inside a dialog or a popup.
 */
@InternalAleaKeysApi
public object ScreenCaptureBlocker {
    private class Hold(private val root: View) : ViewTreeObserver.OnPreDrawListener {
        val wasSecure = root.isWindowSecure
        var count = 0

        // Others may clear the flag later: a Compose Dialog does it right after showing its content.
        override fun onPreDraw(): Boolean {
            root.isWindowSecure = true
            return true
        }
    }

    // Every keyboard releases its hold when it leaves the window, so no root view is leaked.
    private val holds = HashMap<View, Hold>()

    /** Protects the window of [root], the root view of an attached keyboard. */
    public fun acquire(root: View) {
        val hold = holds.getOrPut(root) { Hold(root).also(root.viewTreeObserver::addOnPreDrawListener) }
        hold.count++
        root.isWindowSecure = true
    }

    /** Must receive the same [root] as [acquire]. */
    public fun release(root: View) {
        val hold = holds[root] ?: return
        if (--hold.count > 0) return
        holds.remove(root)
        root.viewTreeObserver.removeOnPreDrawListener(hold)
        // Keeps the flag if the app had set it on its own.
        root.isWindowSecure = hold.wasSecure
    }

    private var View.isWindowSecure: Boolean
        get() = (layoutParams as? WindowManager.LayoutParams)?.let { it.flags and FLAG_SECURE != 0 } ?: false
        set(isSecure) {
            val params = layoutParams as? WindowManager.LayoutParams ?: return
            // A root view without a parent no longer belongs to a window.
            if (isSecure == isWindowSecure || parent == null) return
            params.flags = params.flags xor FLAG_SECURE
            context.getSystemService(WindowManager::class.java).updateViewLayout(this, params)
        }
}
