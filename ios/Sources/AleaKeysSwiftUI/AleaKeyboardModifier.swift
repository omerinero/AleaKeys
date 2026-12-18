import AleaKeys
import SwiftUI

/// Secure mode for SwiftUI.
public extension View {
    /// Secure mode: shows `keyboard` at the bottom of this view while `isPresented` is true.
    ///
    /// See `AleaKeyboard.startSecureEntry(in:length:onSubmit:)` for the parameters and the lifetime of the
    /// buffer.
    func aleaKeyboard(
        _ keyboard: AleaKeyboard,
        isPresented: Bool = true,
        length: ClosedRange<Int>? = nil,
        onSubmit: @escaping (AleaSecureBuffer) -> Void
    ) -> some View {
        safeAreaInset(edge: .bottom, spacing: 0) {
            if isPresented {
                SecureKeyboardView(keyboard: keyboard, length: length, onSubmit: onSubmit)
                    .background(KeyboardBackground(theme: keyboard.config.theme))
            }
        }
    }
}

/// Extends the keyboard background below the home indicator.
private struct KeyboardBackground: View {
    let theme: AleaTheme
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        Color(uiColor: (colorScheme == .dark ? theme.darkColors : theme.lightColors).background)
            .ignoresSafeArea()
    }
}

struct SecureKeyboardView: UIViewRepresentable {
    let keyboard: AleaKeyboard
    let length: ClosedRange<Int>?
    let onSubmit: (AleaSecureBuffer) -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator(keyboard: keyboard, length: length, onSubmit: onSubmit)
    }

    func makeUIView(context: Context) -> UIView {
        let container = UIView()
        context.coordinator.start(in: container)
        return container
    }

    func updateUIView(_ container: UIView, context: Context) {
        context.coordinator.onSubmit = onSubmit
        context.coordinator.use(keyboard, length: length, in: container)
    }

    func sizeThatFits(_ proposal: ProposedViewSize, uiView container: UIView, context: Context) -> CGSize? {
        guard let width = proposal.width, width.isFinite else { return nil }
        return container.systemLayoutSizeFitting(
            CGSize(width: width, height: 0),
            withHorizontalFittingPriority: .required,
            verticalFittingPriority: .fittingSizeLevel
        )
    }

    static func dismantleUIView(_ container: UIView, coordinator: Coordinator) {
        coordinator.stop(in: container)
    }

    @MainActor
    final class Coordinator {
        private var keyboard: AleaKeyboard
        private var length: ClosedRange<Int>?
        var onSubmit: (AleaSecureBuffer) -> Void

        init(keyboard: AleaKeyboard, length: ClosedRange<Int>?, onSubmit: @escaping (AleaSecureBuffer) -> Void) {
            self.keyboard = keyboard
            self.length = length
            self.onSubmit = onSubmit
        }

        func start(in container: UIView) {
            keyboard.startSecureEntry(in: container, length: length) { [weak self] in self?.onSubmit($0) }
        }

        /// Starts over with an empty input if the parameters changed.
        func use(_ newKeyboard: AleaKeyboard, length newLength: ClosedRange<Int>?, in container: UIView) {
            guard newKeyboard !== keyboard || newLength != length else { return }
            stop(in: container)
            keyboard = newKeyboard
            length = newLength
            start(in: container)
        }

        /// Does nothing if the keyboard already moved to another view: SwiftUI creates the replacement
        /// of a view before it dismantles the old one.
        func stop(in container: UIView) {
            if !container.subviews.isEmpty { keyboard.detach() }
        }
    }
}
