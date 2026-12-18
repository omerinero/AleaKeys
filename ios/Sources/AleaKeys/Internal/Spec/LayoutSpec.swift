import Foundation

/// Reads the layouts in `layouts/`, which are packaged with the library.
enum LayoutSpec {
    private static let numeric = load("numeric")
    private static let alphanumericLatin = load("alphanumeric-latin")

    static func layout(_ layout: AleaLayout) -> Layout {
        switch layout {
        case .numeric: numeric
        case .alphanumeric: alphanumericLatin
        }
    }

    static func parse(_ data: Data) throws -> Layout {
        let file = try JSONDecoder().decode(LayoutFile.self, from: data)
        return Layout(
            id: file.id,
            pages: file.pages.map { page in
                Page(id: page.id, columns: page.columns, rows: page.rows.map { $0.map(Key.init) })
            }
        )
    }

    private static func load(_ name: String) -> Layout {
        guard let url = Bundle.module.url(forResource: name, withExtension: "json", subdirectory: "Layouts") else {
            fatalError("Missing layout \(name)")
        }
        do {
            return try parse(Data(contentsOf: url))
        } catch {
            fatalError("Invalid layout \(name): \(error)")
        }
    }
}

extension KeyRole: Decodable {}
extension PageId: Decodable {}

private struct LayoutFile: Decodable {
    struct PageFile: Decodable {
        let id: PageId
        let columns: Int
        let rows: [[KeyFile]]
    }

    struct KeyFile: Decodable {
        let role: KeyRole
        let value: String?
        let shiftedValue: String?
        let display: String?
        let shiftedDisplay: String?
        let page: PageId?
        let width: Int?
        let shufflable: Bool
    }

    let id: String
    let pages: [PageFile]
}

private extension Key {
    init(_ file: LayoutFile.KeyFile) {
        let value = file.value ?? ""
        let display = file.display ?? ""
        self.init(
            role: file.role,
            value: Array(value.utf8),
            shiftedValue: Array((file.shiftedValue ?? value).utf8),
            display: display,
            shiftedDisplay: file.shiftedDisplay ?? display,
            page: file.page,
            width: file.width ?? 1,
            isShufflable: file.shufflable
        )
    }
}
