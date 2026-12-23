import AleaKeys
import Flutter
import UIKit

/// Contains the keyboard and tells Flutter which height it needs.
final class KeyboardHostView: UIView {
    private let channel: FlutterMethodChannel
    private var keyboard: AleaKeyboard?
    private var reportedHeight: CGFloat?

    init(frame: CGRect, channel: FlutterMethodChannel) {
        self.channel = channel
        super.init(frame: frame)
        clipsToBounds = true
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    /// Replaces the current keyboard, whose input is wiped.
    func start(_ arguments: KeyboardArguments) {
        keyboard?.detach()
        let keyboard = AleaKeyboard(config: arguments.config)
        self.keyboard = keyboard
        keyboard.onEvent = { [channel] event in
            switch event {
            case .inputChanged(let length): channel.invokeMethod("inputChanged", arguments: length)
            case .reshuffled: channel.invokeMethod("reshuffled", arguments: nil)
            case .confirmed: channel.invokeMethod("confirmed", arguments: nil)
            case .sendRequested: channel.invokeMethod("sendRequested", arguments: nil)
            }
        }
        keyboard.startSecureEntry(in: self, length: arguments.length) { [channel] input in
            // The channel copies the bytes to its message before it returns.
            input.withBytes { bytes in
                channel.invokeMethod("submit", arguments: FlutterStandardTypedData(bytes: Data(bytes)))
            }
            input.wipe()
        }
        setNeedsLayout()
    }

    func reshuffle() {
        keyboard?.reshuffle()
    }

    override func safeAreaInsetsDidChange() {
        super.safeAreaInsetsDidChange()
        setNeedsLayout()
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        guard window != nil, bounds.width > 0, let view = subviews.first else { return }
        // Includes the safe area that the keyboard covers.
        let height = view.systemLayoutSizeFitting(
            CGSize(width: bounds.width, height: 0),
            withHorizontalFittingPriority: .required,
            verticalFittingPriority: .fittingSizeLevel
        ).height
        guard height != reportedHeight else { return }
        reportedHeight = height
        channel.invokeMethod("height", arguments: Double(height))
    }
}
