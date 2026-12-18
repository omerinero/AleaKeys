// swift-tools-version: 6.4

import PackageDescription

let package = Package(
    name: "AleaKeys",
    defaultLocalization: "en",
    platforms: [.iOS(.v17)],
    products: [
        .library(name: "AleaKeys", targets: ["AleaKeys"]),
        .library(name: "AleaKeysSwiftUI", targets: ["AleaKeysSwiftUI"]),
    ],
    targets: [
        .target(
            name: "AleaKeys",
            path: "ios/Sources/AleaKeys",
            // `Layouts` is a link to `layouts/` at the root.
            resources: [.process("Resources/Localizable.xcstrings"), .copy("Resources/Layouts")]
        ),
        .target(name: "AleaKeysSwiftUI", dependencies: ["AleaKeys"], path: "ios/Sources/AleaKeysSwiftUI"),
        .testTarget(name: "AleaKeysTests", dependencies: ["AleaKeys", "AleaKeysSwiftUI"], path: "ios/Tests/AleaKeysTests"),
    ],
    swiftLanguageModes: [.v6]
)
