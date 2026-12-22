import AleaKeys
import AleaKeysSwiftUI
import SwiftUI

/// Applied to every keyboard of the example. Change it to compare the policies.
private let shuffle = AleaShuffle.onShow

struct ContentView: View {
    @State private var pinKeyboard = AleaKeyboard(config: AleaConfig(profile: .pin, shuffle: shuffle))
    @State private var passwordKeyboard = AleaKeyboard(config: AleaConfig(profile: .password, shuffle: shuffle))
    @State private var messageKeyboard = AleaKeyboard(config: AleaConfig(profile: .message, shuffle: shuffle))
    @State private var padKeyboard = AleaKeyboard(
        config: AleaConfig(profile: .pin, shuffle: shuffle, showReshuffleKey: true, reshuffleKeyPosition: .top)
    )
    @State private var pin = ""
    @State private var password = ""
    @State private var message = ""
    @State private var pinLength = 0
    @State private var isEditingField = false
    @State private var status = "Enter a 4 to 6 digit PIN"

    var body: some View {
        VStack(spacing: 16) {
            // Field mode: the keyboard shows and hides itself.
            AleaTextField("PIN", text: $pin, keyboard: pinKeyboard, isSecure: true)
                .fieldStyle()
            AleaTextField("Password", text: $password, keyboard: passwordKeyboard)
                .fieldStyle()
            AleaTextEditor(text: $message, keyboard: messageKeyboard)
                .frame(height: 64)
                .overlay(alignment: .topLeading) {
                    if message.isEmpty {
                        Text("Message").foregroundStyle(.tertiary).padding(8).allowsHitTesting(false)
                    }
                }
                .accessibilityLabel("Message")
                .fieldStyle()

            Text(status)

            HStack(spacing: 16) {
                ForEach(0..<6, id: \.self) { index in
                    Circle()
                        .fill(index < pinLength ? AnyShapeStyle(.primary) : AnyShapeStyle(.quaternary))
                        .frame(width: 14, height: 14)
                }
            }
            .accessibilityElement()
            .accessibilityLabel("\(pinLength) digits entered")

            Spacer()
        }
        .padding()
        // Secure mode: the PIN is delivered as wipeable bytes and never becomes a string.
        .aleaKeyboard(padKeyboard, isPresented: !isEditingField) { pin in
            // A real app would verify the bytes here.
            status = "PIN received (\(pin.count) digits)"
            pin.wipe()
        }
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillShowNotification)) { _ in
            isEditingField = true
        }
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillHideNotification)) { _ in
            isEditingField = false
        }
        .onAppear {
            padKeyboard.onEvent = { event in
                if case .inputChanged(let length) = event { pinLength = length }
            }
            messageKeyboard.onEvent = { event in
                guard event == .sendRequested else { return }
                status = "Message sent (\(message.count) characters)"
                message = ""
            }
        }
    }
}

private extension View {
    func fieldStyle() -> some View {
        padding(12).background(.quaternary, in: .rect(cornerRadius: 8))
    }
}

#Preview {
    ContentView()
}
