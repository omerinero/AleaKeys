/// When a held delete key repeats. Checked against `test-resources/defaults.json`.
enum DeleteRepeat {
    /// From the touch to the first repetition.
    static let delayMilliseconds = 500
    /// Between repetitions.
    static let intervalMilliseconds = 100
}
