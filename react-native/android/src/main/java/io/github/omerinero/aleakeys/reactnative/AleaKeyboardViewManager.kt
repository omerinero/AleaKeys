package io.github.omerinero.aleakeys.reactnative

import com.facebook.react.bridge.Dynamic
import com.facebook.react.uimanager.SimpleViewManager
import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.uimanager.ViewManagerDelegate
import com.facebook.react.uimanager.annotations.ReactProp
import com.facebook.react.viewmanagers.AleaKeyboardViewManagerDelegate
import com.facebook.react.viewmanagers.AleaKeyboardViewManagerInterface

internal class AleaKeyboardViewManager :
    SimpleViewManager<AleaKeyboardHostView>(), AleaKeyboardViewManagerInterface<AleaKeyboardHostView> {
    private val delegate = AleaKeyboardViewManagerDelegate(this)

    override fun getName(): String = "AleaKeyboardView"

    override fun getDelegate(): ViewManagerDelegate<AleaKeyboardHostView> = delegate

    override fun createViewInstance(context: ThemedReactContext) = AleaKeyboardHostView(context)

    @ReactProp(name = "options")
    override fun setOptions(view: AleaKeyboardHostView, value: Dynamic) {
        view.start(AleaOptions.parse(value.asMap()))
    }

    override fun reshuffle(view: AleaKeyboardHostView) = view.reshuffle()

    override fun setActive(view: AleaKeyboardHostView, active: Boolean) = view.setActive(active)

    override fun onDropViewInstance(view: AleaKeyboardHostView) {
        view.stop()
        super.onDropViewInstance(view)
    }
}
