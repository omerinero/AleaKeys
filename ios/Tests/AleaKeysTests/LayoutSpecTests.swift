import Testing
@testable import AleaKeys

struct LayoutSpecTests {
    @Test(arguments: [AleaLayout.numeric, .alphanumeric])
    func everyLayoutIsPackagedAndValid(layout: AleaLayout) {
        let keys = LayoutSpec.layout(layout).pages.flatMap { $0.rows.joined() }
        #expect(!keys.isEmpty)
        for key in keys {
            let writes = [.character, .space, .newline].contains(key.role)
            // The secure buffer counts one byte for each character.
            #expect(key.value.count == (writes ? 1 : 0))
            #expect(key.shiftedValue.count == key.value.count)
            #expect((key.page != nil) == (key.role == .pageSwitch))
            #expect(!key.display.isEmpty == [.character, .pageSwitch].contains(key.role))
        }
    }

    @Test func theAlphanumericLayoutCoversPrintableAscii() {
        let characters = LayoutSpec.layout(.alphanumeric).pages
            .flatMap { $0.rows.joined() }
            .filter { $0.role == .character }
            .flatMap { [$0.value, $0.shiftedValue] }
        #expect(Set(characters) == Set((0x21...0x7E).map { [$0] }))
    }
}
