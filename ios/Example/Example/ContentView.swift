import AleaKeys
import AleaKeysSwiftUI
import SwiftUI

/// Applied to every keyboard of the example. Change it to compare the policies.
private let shuffle = AleaShuffle.onShow
/// The PIN that the example accepts. A real app would verify the bytes in another way.
private let correctPin = Array("1234".utf8)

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
    @State private var isPinWrong = false
    @State private var isEditingField = false
    @State private var status = "Enter the PIN 1234"

    var body: some View {
        // Scrolls because the keyboard takes most of the height in landscape.
        ScrollView {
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

                AleaPinIndicator(length: pinLength, capacity: 6, isError: isPinWrong)
            }
            .padding()
        }
        // Secure mode: the PIN is delivered as wipeable bytes and never becomes a string.
        .aleaKeyboard(padKeyboard, isPresented: !isEditingField) { pin in
            isPinWrong = pin.withBytes { !$0.elementsEqual(correctPin) }
            pin.wipe()
            status = isPinWrong ? "Wrong PIN, try again" : "Correct PIN"
        }
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillShowNotification)) { _ in
            isEditingField = true
        }
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillHideNotification)) { _ in
            isEditingField = false
        }
        .onAppear {
            padKeyboard.onEvent = { event in
                guard case .inputChanged(let length) = event else { return }
                pinLength = length
                // The error stays until the user types again.
                if length > 0 { isPinWrong = false }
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
