import Flutter
import UIKit

@objc(AleaKeysPlugin)
public final class AleaKeysPlugin: NSObject, FlutterPlugin {
    public static func register(with registrar: any FlutterPluginRegistrar) {
        registrar.register(KeyboardFactory(messenger: registrar.messenger()), withId: "aleakeys/keyboard")
    }
}

private final class KeyboardFactory: NSObject, FlutterPlatformViewFactory {
    private let messenger: any FlutterBinaryMessenger

    init(messenger: any FlutterBinaryMessenger) {
        self.messenger = messenger
    }

    func create(
        withFrame frame: CGRect,
        viewIdentifier viewId: Int64,
        arguments args: Any?
    ) -> any FlutterPlatformView {
        KeyboardPlatformView(
            frame: frame,
            channel: FlutterMethodChannel(name: "aleakeys/keyboard_\(viewId)", binaryMessenger: messenger)
        )
    }
}

private final class KeyboardPlatformView: NSObject, FlutterPlatformView {
    private let host: KeyboardHostView
    private let channel: FlutterMethodChannel

    init(frame: CGRect, channel: FlutterMethodChannel) {
        host = KeyboardHostView(frame: frame, channel: channel)
        self.channel = channel
        super.init()
        channel.setMethodCallHandler { [weak host] call, result in
            guard let host else { return result(FlutterMethodNotImplemented) }
            switch call.method {
            case "start":
                do {
                    try host.start(KeyboardArguments(call.arguments))
                    result(nil)
                } catch {
                    let message = (error as? InvalidArgument)?.message
                    result(FlutterError(code: "invalid_argument", message: message, details: nil))
                }
            case "setRightToLeft":
                host.traitOverrides.layoutDirection = call.arguments as? Bool == true ? .rightToLeft : .leftToRight
                result(nil)
            case "reshuffle":
                host.reshuffle()
                result(nil)
            default:
                result(FlutterMethodNotImplemented)
            }
        }
    }

    deinit {
        channel.setMethodCallHandler(nil)
    }

    func view() -> UIView { host }
}
