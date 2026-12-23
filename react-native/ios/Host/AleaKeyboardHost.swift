import AleaKeys
import UIKit

// Objective-C++ uses these types through `AleaKeyboardHost.h`. Change both files together.

/// `AleaEvent` for Objective-C.
@objc public enum AleaKeyboardHostEvent: Int {
    case inputChanged
    case reshuffled
    case confirmed
    case sendRequested
}

@MainActor
@objc public protocol AleaKeyboardHostDelegate: NSObjectProtocol {
    /// `bytes` is only valid during the call.
    @objc(keyboardDidSubmit:count:)
    func keyboardDidSubmit(_ bytes: UnsafePointer<UInt8>, count: Int)

    @objc(keyboardDidSend:length:)
    func keyboardDidSend(_ event: AleaKeyboardHostEvent, length: Int)

    /// The view is in the window.
    @objc func keyboardIsReady()

    @objc(keyboardNeedsHeight:)
    func keyboardNeedsHeight(_ height: CGFloat)
}

/// Contains the native keyboard, reports the height that it needs, and forwards its events.
@objc(AleaKeyboardHost)
public final class AleaKeyboardHost: UIView {
    @objc public weak var delegate: (any AleaKeyboardHostDelegate)?

    private var options: AleaOptions?
    private var isActive = false
    private var keyboard: AleaKeyboard?
    private var height: CGFloat = 0

    override public init(frame: CGRect) {
        super.init(frame: frame)
        // Until React Native applies the height, the keys do not fit.
        clipsToBounds = true
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    /// Starts over with empty input. Returns an error message if a value is not valid.
    @objc(startWithOptions:)
    public func start(options: Any?) -> String? {
        self.options = nil
        defer { restart() }
        do {
            self.options = try AleaOptions(options)
            return nil
        } catch {
            return "AleaKeys: \(error.name) is not valid"
        }
    }

    /// There is no keyboard while this is not active: React also creates, and keeps, the views of a hidden
    /// `Activity`.
    @objc(setActive:)
    public func setActive(_ active: Bool) {
        guard active != isActive else { return }
        isActive = active
        restart()
    }

    private func restart() {
        keyboard?.detach()
        keyboard = nil
        guard isActive, let options else { return }
        let keyboard = AleaKeyboard(config: options.config)
        self.keyboard = keyboard
        keyboard.onEvent = { [weak self] in self?.send($0) }
        keyboard.startSecureEntry(in: self, length: options.length) { [weak self] buffer in
            buffer.withBytes { bytes in
                let bytes = bytes.bindMemory(to: UInt8.self)
                guard let start = bytes.baseAddress else { return }
                self?.delegate?.keyboardDidSubmit(start, count: bytes.count)
            }
            buffer.wipe()
        }
        setNeedsLayout()
    }

    @objc public func reshuffle() {
        keyboard?.reshuffle()
    }

    override public func layoutSubviews() {
        super.layoutSubviews()
        guard let view = subviews.first, bounds.width > 0 else { return }
        let size = view.systemLayoutSizeFitting(
            CGSize(width: bounds.width, height: 0),
            withHorizontalFittingPriority: .required,
            verticalFittingPriority: .fittingSizeLevel
        )
        guard size.height != height else { return }
        height = size.height
        delegate?.keyboardNeedsHeight(height)
    }

    override public func didMoveToWindow() {
        super.didMoveToWindow()
        if window != nil { delegate?.keyboardIsReady() }
    }

    override public func safeAreaInsetsDidChange() {
        super.safeAreaInsetsDidChange()
        setNeedsLayout()
    }

    private func send(_ event: AleaEvent) {
        switch event {
        case .inputChanged(let length): delegate?.keyboardDidSend(.inputChanged, length: length)
        case .reshuffled: delegate?.keyboardDidSend(.reshuffled, length: 0)
        case .confirmed: delegate?.keyboardDidSend(.confirmed, length: 0)
        case .sendRequested: delegate?.keyboardDidSend(.sendRequested, length: 0)
        }
    }
}
