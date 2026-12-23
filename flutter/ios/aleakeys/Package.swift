// swift-tools-version: 5.9

import PackageDescription

// `ALEAKEYS_PATH` replaces the published library with a local copy. See `example/README.md`.
let localPath = Context.environment["ALEAKEYS_PATH"]
let aleaKeys: Package.Dependency = localPath.map { .package(path: $0) }
    ?? .package(url: "https://github.com/omerinero/AleaKeys.git", from: "1.5.0")
// Local packages are identified by the name of their folder.
let aleaKeysPackage = localPath?.split(separator: "/").last.map(String.init) ?? "AleaKeys"

let package = Package(
    name: "aleakeys",
    platforms: [.iOS("17.0")],
    products: [
        .library(name: "aleakeys", targets: ["AleaKeysFlutter", "AleaKeysRegistrant"]),
    ],
    dependencies: [
        .package(name: "FlutterFramework", path: "../FlutterFramework"),
        aleaKeys,
    ],
    targets: [
        .target(
            name: "AleaKeysFlutter",
            dependencies: [
                .product(name: "FlutterFramework", package: "FlutterFramework"),
                .product(name: "AleaKeys", package: aleaKeysPackage),
            ]
        ),
        // Flutter imports a header or a module with the name of the plugin. A module `aleakeys` would
        // collide with `AleaKeys` on file systems that ignore case, so this target provides the header.
        .target(
            name: "AleaKeysRegistrant",
            dependencies: [
                "AleaKeysFlutter",
                .product(name: "FlutterFramework", package: "FlutterFramework"),
            ]
        ),
    ]
)
