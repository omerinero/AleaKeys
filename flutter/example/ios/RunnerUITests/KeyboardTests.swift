import XCTest

/// Presses the native keys, which Dart tests cannot see. The keys are found by their label because their
/// positions are random.
@MainActor
final class KeyboardTests: XCTestCase {
    private let app = XCUIApplication()

    override func setUp() async throws {
        continueAfterFailure = false
        app.launch()
    }

    override func tearDown() async throws {
        XCUIDevice.shared.orientation = .portrait
    }

    func testPinArrivesAsBytes() {
        open("PIN")
        type("4321")
        app.keys["Confirm"].tap()
        expect("Wrong PIN")
        expect("Incorrect. 0 of 4 characters entered")
        expect("Events: length 4, reshuffled, confirmed, length 0")

        type("19")
        expect("2 of 4 characters entered")
        app.keys["Delete"].tap()
        type("234")
        app.keys["Confirm"].tap()
        expect("Correct PIN")
        expect("0 of 4 characters entered")
    }

    func testShortPinIsNotAccepted() {
        open("PIN")
        type("123")
        app.keys["Confirm"].tap()
        expect("3 of 4 characters entered")
        expect("Enter 1234")
    }

    func testReshuffle() {
        open("PIN")
        let first = digitPositions()
        app.buttons["Reshuffle"].tap()
        expect("Events: reshuffled, reshuffled")
        let second = digitPositions()
        XCTAssertNotEqual(first, second)
        app.keys["Shuffle keys"].tap()
        expect("Events: reshuffled, reshuffled, reshuffled")
        XCTAssertNotEqual(second, digitPositions())
    }

    func testHeightAndRotation() {
        open("PIN")
        type("12")
        checkKeyboardIsAtTheBottom(safeArea: 34)
        XCUIDevice.shared.orientation = .landscapeLeft
        XCTAssertTrue(app.wait(for: \.frame.isLandscape, toEqual: true, timeout: 5))
        checkKeyboardIsAtTheBottom(safeArea: 20...21)
        expect("2 of 4 characters entered")
        type("34")
        app.keys["Confirm"].tap()
        expect("Correct PIN")
        XCUIDevice.shared.orientation = .portrait
        XCTAssertTrue(app.wait(for: \.frame.isLandscape, toEqual: false, timeout: 5))
        checkKeyboardIsAtTheBottom(safeArea: 34)
    }

    func testLeavingWhileTypingWipesTheInput() {
        for _ in 1...3 {
            open("PIN")
            expect("0 of 4 characters entered")
            type("12")
            app.buttons["Back"].tap()
        }
        XCTAssertTrue(app.buttons["PIN"].waitForExistence(timeout: 5))
    }

    func testPasswordAndMessage() {
        open("Password")
        type("ab")
        app.keys["Confirm"].tap()
        expect("Received 2 bytes")
        app.buttons["Back"].tap()

        open("Message")
        type("a")
        app.keys["Space"].tap()
        type("b")
        app.keys["Send"].tap()
        expect("Received 3 bytes")
        expect("Events: length 3, reshuffled, send requested, length 0")
    }

    private func open(_ screen: String) {
        app.buttons[screen].firstMatch.tap()
        XCTAssertTrue(app.keys["Delete"].waitForExistence(timeout: 10))
    }

    private func type(_ text: String) {
        for character in text { app.keys[String(character)].tap() }
    }

    private func expect(_ label: String, line: UInt = #line) {
        let element = app.descendants(matching: .any)[label].firstMatch
        XCTAssertTrue(element.waitForExistence(timeout: 5), "Not found: \(label)", line: line)
    }

    private func digitPositions() -> [CGRect] {
        (0...9).map { app.keys[String($0)].frame }
    }

    private func checkKeyboardIsAtTheBottom(safeArea: CGFloat, line: UInt = #line) {
        checkKeyboardIsAtTheBottom(safeArea: safeArea...safeArea, line: line)
    }

    private func checkKeyboardIsAtTheBottom(safeArea: ClosedRange<CGFloat>, line: UInt = #line) {
        // The margin below the keys is 6.
        let bottom = { [app] in app.frame.maxY - app.keys["Confirm"].frame.maxY - 6 }
        let isInPlace = NSPredicate { _, _ in MainActor.assumeIsolated { safeArea.contains(bottom().rounded()) } }
        let result = XCTWaiter.wait(for: [expectation(for: isInPlace, evaluatedWith: nil)], timeout: 5)
        XCTAssertEqual(result, .completed, "Margin: \(bottom())", line: line)
        for digit in 0...9 {
            XCTAssertEqual(app.keys[String(digit)].frame.height, 52, accuracy: 0.5, line: line)
        }
    }
}

private extension CGRect {
    var isLandscape: Bool { width > height }
}
