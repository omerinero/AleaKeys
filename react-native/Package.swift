// swift-tools-version: 6.0

import PackageDescription

// For React Native apps that use Swift Package Manager. React Native links this folder at
// `build/generated/autolinking/libs/AleaKeysReactNative` in the iOS project of the app, so the paths
// to the packages that it generates start there.

// ALEAKEYS_SWIFT_PACKAGE: path of a local copy of the Swift package, to develop both together.
let aleaKeys: Package.Dependency = if let path = Context.environment["ALEAKEYS_SWIFT_PACKAGE"] {
    .package(name: "AleaKeys", path: path)
} else {
    .package(url: "https://github.com/omerinero/AleaKeys.git", from: "1.5.0")
}

let package = Package(
    name: "AleaKeysReactNative",
    platforms: [.iOS(.v17)],
    products: [
        .library(name: "AleaKeysReactNative", targets: ["AleaKeysReactNative"]),
    ],
    dependencies: [
        aleaKeys,
        .package(name: "ReactNative", path: "../../../../xcframeworks"),
        .package(name: "React-GeneratedCode", path: "../../../ios"),
    ],
    targets: [
        .target(
            name: "AleaKeysReactNative",
            dependencies: [
                "AleaKeysReactNativeHost",
                .product(name: "ReactHeaders", package: "ReactNative"),
                .product(name: "ReactNativeHeaders", package: "ReactNative"),
                .product(name: "ReactNativeDependenciesHeaders", package: "ReactNative"),
                .product(name: "ReactAppHeaders", package: "React-GeneratedCode"),
            ],
            path: "ios",
            exclude: ["Host"],
            publicHeadersPath: ".",
            cxxSettings: [
                // React Native is built with these, and they change its C++ classes.
                .define("DEBUG", .when(configuration: .debug)),
                .define("NDEBUG", .when(configuration: .release)),
            ]
        ),
        // Swift and Objective-C++ cannot be in the same target.
        .target(
            name: "AleaKeysReactNativeHost",
            dependencies: [.product(name: "AleaKeys", package: "AleaKeys")],
            path: "ios/Host"
        ),
    ],
    cxxLanguageStandard: .cxx20
)
