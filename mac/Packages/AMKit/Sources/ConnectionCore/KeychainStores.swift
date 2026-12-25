import AMProtocol
import Foundation
import os
import Security

/// One small secret. Pocket keeps it in `DeviceVault`, not the login keychain (see there why).
public struct KeychainItem: Sendable {
    let service: String
    let account: String

    public init(service: String, account: String) {
        self.service = service
        self.account = account
    }

    private var name: String { service + "." + account }

    public func read() throws -> Data? { try DeviceVault.read(name) }

    public func write(_ data: Data) throws { try DeviceVault.write(data, name) }

    /// Removes the item; nothing to do if it is not there.
    public func delete() throws { try DeviceVault.delete(name) }
}

/// Paired phones as one JSON array in the login keychain.
public final class KeychainPairedPhoneStore: PairedPhoneStore, @unchecked Sendable {
    public static let defaultService = "io.github.anmirror.mac"
    private let item: KeychainItem
    private let lock = NSLock()

    public init(service: String = KeychainPairedPhoneStore.defaultService) {
        item = KeychainItem(service: service, account: "paired-phones")
    }

    public func all() throws -> [PairedPhone] {
        lock.lock(); defer { lock.unlock() }
        return try load()
    }

    public func save(_ phone: PairedPhone) throws {
        lock.lock(); defer { lock.unlock() }
        var phones = try load()
        if let i = phones.firstIndex(where: { $0.id == phone.id }) { phones[i] = phone } else { phones.append(phone) }
        try item.write(try JSONEncoder().encode(phones))
    }

    public func remove(id: String) throws {
        lock.lock(); defer { lock.unlock() }
        let phones = try load().filter { $0.id != id }
        try item.write(try JSONEncoder().encode(phones))
    }

    private func load() throws -> [PairedPhone] {
        guard let data = try item.read() else { return [] }
        return try JSONDecoder().decode([PairedPhone].self, from: data)
    }
}

/// The discovery key (32 random bytes, created on first use) in the login keychain.
public final class KeychainSecretStore: SecretStore, @unchecked Sendable {
    private static let log = Logger(subsystem: "io.github.anmirror.mac", category: "keychain")
    private let item: KeychainItem
    private let lock = NSLock()

    public init(service: String = KeychainPairedPhoneStore.defaultService) {
        item = KeychainItem(service: service, account: "discovery-key")
    }

    public func discoveryKey() throws -> Data {
        lock.lock(); defer { lock.unlock() }
        if let key = try item.read() {
            if key.count == 32 { return key }
            // Paired phones match the advertisement by this key, so a new one orphans them.
            Self.log.error("the discovery key has \(key.count, privacy: .public) bytes, not 32; making a new one")
        }
        let key = PairingCrypto.randomBytes(32)
        try item.write(key)
        return key
    }
}
