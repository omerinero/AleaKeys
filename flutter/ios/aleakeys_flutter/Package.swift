// swift-tools-version: 5.9

import PackageDescription

// `ALEAKEYS_PATH` replaces the published library with a local copy. See `example/README.md`.
let localPath = Context.environment["ALEAKEYS_PATH"]
let aleaKeys: Package.Dependency = localPath.map { .package(path: $0) }
    ?? .package(url: "https://github.com/omerinero/AleaKeys.git", from: "1.5.0")
// Local packages are identified by the name of their folder.
let aleaKeysPackage = localPath?.split(separator: "/").last.map(String.init) ?? "AleaKeys"

let package = Package(
    name: "aleakeys_flutter",
    platforms: [.iOS("17.0")],
    products: [
        // Flutter expects the name of the plugin with hyphens.
        .library(name: "aleakeys-flutter", targets: ["aleakeys_flutter"]),
    ],
    dependencies: [
        .package(name: "FlutterFramework", path: "../FlutterFramework"),
        aleaKeys,
    ],
    targets: [
        .target(
            name: "aleakeys_flutter",
            dependencies: [
                .product(name: "FlutterFramework", package: "FlutterFramework"),
                .product(name: "AleaKeys", package: aleaKeysPackage),
            ]
        ),
    ]
)
