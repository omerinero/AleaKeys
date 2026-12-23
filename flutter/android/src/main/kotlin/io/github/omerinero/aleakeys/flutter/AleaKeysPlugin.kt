package io.github.omerinero.aleakeys.flutter

import android.content.Context
import android.view.View
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.StandardMessageCodec
import io.flutter.plugin.platform.PlatformView
import io.flutter.plugin.platform.PlatformViewFactory

/** Registers the platform view that shows the keyboard. */
class AleaKeysPlugin : FlutterPlugin {
    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        binding.platformViewRegistry.registerViewFactory(VIEW_TYPE, KeyboardFactory(binding.binaryMessenger))
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) = Unit
}

private const val VIEW_TYPE = "aleakeys/keyboard"

private class KeyboardFactory(private val messenger: BinaryMessenger) :
    PlatformViewFactory(StandardMessageCodec.INSTANCE) {
    override fun create(context: Context, viewId: Int, args: Any?): PlatformView =
        KeyboardPlatformView(context, MethodChannel(messenger, "${VIEW_TYPE}_$viewId"))
}

private class KeyboardPlatformView(context: Context, private val channel: MethodChannel) : PlatformView {
    private val host = KeyboardHostView(context, channel)

    init {
        channel.setMethodCallHandler { call, result ->
            when (call.method) {
                "start" -> try {
                    host.start(KeyboardArguments(call.arguments))
                    result.success(null)
                } catch (error: InvalidArgument) {
                    result.error("invalid_argument", error.message, null)
                }
                "reshuffle" -> {
                    host.reshuffle()
                    result.success(null)
                }
                else -> result.notImplemented()
            }
        }
    }

    override fun getView(): View = host

    override fun dispose() {
        host.stop()
        channel.setMethodCallHandler(null)
    }
}
