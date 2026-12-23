import AleaKeys
import SwiftUI

/// Shows how many characters of a PIN were entered, as dots. It only knows the length, never the
/// characters: take it from `AleaEvent.inputChanged`.
public struct AleaPinIndicator: View {
    private let length: Int
    private let capacity: Int
    private let isError: Bool
    private let theme: AleaTheme

    /// - Parameters:
    ///   - length: The number of filled dots. It is limited to `capacity`.
    ///   - capacity: The number of dots. Must be greater than 0.
    ///   - isError: Draws the dots in red, and shakes them when it turns `true`, unless the system reduces
    ///     motion.
    ///   - theme: The dots use the color of the labels.
    public init(length: Int, capacity: Int, isError: Bool = false, theme: AleaTheme = AleaTheme()) {
        self.length = length
        self.capacity = capacity
        self.isError = isError
        self.theme = theme
    }

    public var body: some View {
        PinIndicatorView(length: length, capacity: capacity, isError: isError, theme: theme)
    }
}

struct PinIndicatorView: UIViewRepresentable {
    let length: Int
    let capacity: Int
    let isError: Bool
    let theme: AleaTheme

    func makeCoordinator() -> Coordinator {
        Coordinator(capacity: capacity, theme: theme)
    }

    func makeUIView(context: Context) -> UIView {
        let container = UIView()
        context.coordinator.indicator.isError = isError
        context.coordinator.show(in: container)
        return container
    }

    func updateUIView(_ container: UIView, context: Context) {
        context.coordinator.use(capacity: capacity, theme: theme, in: container)
        context.coordinator.indicator.length = length
        context.coordinator.indicator.isError = isError
    }

    func sizeThatFits(_ proposal: ProposedViewSize, uiView container: UIView, context: Context) -> CGSize? {
        context.coordinator.indicator.intrinsicContentSize
    }

    @MainActor
    final class Coordinator {
        private(set) var indicator: AleaPinIndicatorView
        private var theme: AleaTheme

        init(capacity: Int, theme: AleaTheme) {
            self.theme = theme
            indicator = AleaPinIndicatorView(capacity: capacity, theme: theme)
        }

        func show(in container: UIView) {
            indicator.frame = container.bounds
            indicator.autoresizingMask = [.flexibleWidth, .flexibleHeight]
            container.addSubview(indicator)
        }

        /// Replaces the view if what it cannot change is different.
        func use(capacity: Int, theme newTheme: AleaTheme, in container: UIView) {
            guard capacity != indicator.capacity
                || newTheme.lightColors.label != theme.lightColors.label
                || newTheme.darkColors.label != theme.darkColors.label
            else { return }
            let wasError = indicator.isError
            indicator.removeFromSuperview()
            theme = newTheme
            indicator = AleaPinIndicatorView(capacity: capacity, theme: newTheme)
            // Only a new error shakes the dots.
            indicator.isError = wasError
            show(in: container)
        }
    }
}
