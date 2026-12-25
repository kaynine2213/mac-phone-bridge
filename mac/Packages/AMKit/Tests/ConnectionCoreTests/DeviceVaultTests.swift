@testable import ConnectionCore
import Foundation
import Testing

struct DeviceVaultTests {
    @Test func secretsComeBackAndCanBeDeleted() throws {
        let item = KeychainItem(service: "pocket-tests", account: UUID().uuidString)
        defer { try? item.delete() }
        #expect(try item.read() == nil)
        try item.write(Data("one".utf8))
        try item.write(Data("two".utf8))
        #expect(try item.read() == Data("two".utf8))
        try item.delete()
        #expect(try item.read() == nil)
    }

    @Test func theIdentityStaysTheSame() throws {
        let name = "pocket-tests-" + UUID().uuidString
        defer { for part in ["-key", "-certificate"] { try? DeviceVault.delete(name + part) } }
        let first = try VaultIdentityProvider(name: name).identity()
        let again = try VaultIdentityProvider(name: name).identity()
        #expect(first.deviceID == again.deviceID)
        #expect(try TLSIdentity(secIdentity: again.secIdentity).certificateDER == first.certificateDER)
    }
}
