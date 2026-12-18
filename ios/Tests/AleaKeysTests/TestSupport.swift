import Foundation
import Testing
import UIKit
@testable import AleaKeys

extension Key {
    /// Identifies a key as ADR 0003, section 4, defines.
    var id: String {
        switch role {
        case .character: value.text
        case .pageSwitch: "page:\(page!.rawValue)"
        default: role.rawValue
        }
    }
}

extension [KeyRow] {
    func key(_ id: String) throws -> Key {
        try #require(flatMap(\.keys).first { $0.id == id }, "\(id)")
    }
}

extension Sequence<UInt8> {
    var text: String { String(decoding: Array(self), as: UTF8.self) }
    var hex: String { map { String(format: "%02x", $0) }.joined() }
}

/// Reads a file of `test-resources/`.
func readTestResource<File: Decodable>(_ path: String) throws -> File {
    let root = URL(filePath: #filePath).appending(path: "../../../..").standardized
    return try JSONDecoder().decode(File.self, from: Data(contentsOf: root.appending(path: "test-resources/\(path)")))
}

@MainActor
func keyView(_ label: String, in view: UIView) throws -> KeyView {
    func find(_ view: UIView) -> KeyView? {
        if let key = view as? KeyView, key.accessibilityLabel == label { return key }
        return view.subviews.lazy.compactMap(find).first
    }
    return try #require(find(view), "\(label)")
}

@MainActor
func tap(_ label: String, in view: UIView) throws {
    let key = try keyView(label, in: view)
    #expect(key.touchDown(pointer: 0))
    key.touchUp(isInside: true)
}
