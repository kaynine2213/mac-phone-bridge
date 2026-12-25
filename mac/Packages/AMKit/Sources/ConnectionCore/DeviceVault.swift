import CryptoKit
import Foundation
import Security

/// Pocket's small secrets, as files only this user can read, in Application Support/Pocket/vault.
///
/// Upstream keeps them in the login keychain. macOS ties a keychain item to the exact build that
/// made it unless the app has an Apple team, so every update of Pocket would ask for the Mac's
/// password once per item. Here each file is sealed with a key made in this Mac's Secure Enclave:
/// a copy of the files is useless on another Mac. Unlike the keychain, another program already
/// running as this user could use them. Without a Secure Enclave the files are not sealed.
enum DeviceVault {
    private static let lock = NSLock()
    private static let plain: UInt8 = 0
    private static let sealed: UInt8 = 1
    private static let info = Data("pocket vault v1".utf8)

    static func read(_ name: String) throws -> Data? {
        lock.lock(); defer { lock.unlock() }
        let file = try url(name)
        guard FileManager.default.fileExists(atPath: file.path) else { return nil }
        let data = try Data(contentsOf: file)
        guard let kind = data.first else { throw IdentityError.keychain(errSecDecode) }
        let body = Data(data.dropFirst())
        if kind == plain { return body }
        guard kind == sealed, body.count > 65, let device = try deviceKey(create: false) else {
            throw IdentityError.keychain(errSecDecode)
        }
        let sender = try P256.KeyAgreement.PublicKey(x963Representation: body.prefix(65))
        let secret = try device.sharedSecretFromKeyAgreement(with: sender)
        return try AES.GCM.open(try AES.GCM.SealedBox(combined: body.dropFirst(65)), using: key(secret, sender), authenticating: Data(name.utf8))
    }

    static func write(_ data: Data, _ name: String) throws {
        lock.lock(); defer { lock.unlock() }
        var out = Data([plain]) + data
        if let device = try deviceKey(create: true) {
            let sender = P256.KeyAgreement.PrivateKey()
            let secret = try sender.sharedSecretFromKeyAgreement(with: device.publicKey)
            let box = try AES.GCM.seal(data, using: key(secret, sender.publicKey), authenticating: Data(name.utf8))
            guard let combined = box.combined else { throw IdentityError.keychain(errSecParam) }
            out = Data([sealed]) + sender.publicKey.x963Representation + combined
        }
        try store(out, at: try url(name))
    }

    static func delete(_ name: String) throws {
        lock.lock(); defer { lock.unlock() }
        let file = try url(name)
        if FileManager.default.fileExists(atPath: file.path) { try FileManager.default.removeItem(at: file) }
    }

    private static func key(_ secret: SharedSecret, _ sender: P256.KeyAgreement.PublicKey) -> SymmetricKey {
        secret.hkdfDerivedSymmetricKey(using: SHA256.self, salt: sender.x963Representation, sharedInfo: info, outputByteCount: 32)
    }

    private static func deviceKey(create: Bool) throws -> SecureEnclave.P256.KeyAgreement.PrivateKey? {
        guard SecureEnclave.isAvailable else { return nil }
        let file = try url("device-key")
        if FileManager.default.fileExists(atPath: file.path) {
            return try SecureEnclave.P256.KeyAgreement.PrivateKey(dataRepresentation: Data(contentsOf: file))
        }
        guard create else { return nil }
        // Usable while the screen is locked: the phone reconnects then too.
        guard let access = SecAccessControlCreateWithFlags(
            nil, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly, .privateKeyUsage, nil
        ) else { return nil }
        let made = try SecureEnclave.P256.KeyAgreement.PrivateKey(accessControl: access)
        try store(made.dataRepresentation, at: file)
        return made
    }

    private static func store(_ data: Data, at file: URL) throws {
        try data.write(to: file, options: .atomic)
        try FileManager.default.setAttributes([.posixPermissions: 0o600], ofItemAtPath: file.path)
    }

    private static func url(_ name: String) throws -> URL {
        let folder = try FileManager.default
            .url(for: .applicationSupportDirectory, in: .userDomainMask, appropriateFor: nil, create: true)
            .appendingPathComponent("Pocket/vault", isDirectory: true)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true, attributes: [.posixPermissions: 0o700])
        let safe = name.map { $0.isASCII && ($0.isLetter || $0.isNumber || $0 == "-" || $0 == ".") ? $0 : "_" }
        return folder.appendingPathComponent(String(safe))
    }
}

/// The Mac's long-lived identity, kept in `DeviceVault`: a P-256 key and its self-signed
/// certificate, made on first use. The key never enters a keychain, so nothing prompts.
public struct VaultIdentityProvider: IdentityProvider {
    let name: String
    private static let lock = NSLock()

    public init(name: String = "identity") { self.name = name }

    public func identity() throws -> TLSIdentity {
        Self.lock.lock(); defer { Self.lock.unlock() }
        let raw: Data
        if let saved = try DeviceVault.read(name + "-key") {
            raw = saved
        } else {
            raw = P256.Signing.PrivateKey().x963Representation
            try DeviceVault.write(raw, name + "-key")
        }
        let attributes: [String: Any] = [
            kSecAttrKeyType as String: kSecAttrKeyTypeECSECPrimeRandom,
            kSecAttrKeyClass as String: kSecAttrKeyClassPrivate,
        ]
        guard let key = SecKeyCreateWithData(raw as CFData, attributes as CFDictionary, nil) else {
            throw IdentityError.certificateCreation("the saved key is unreadable")
        }
        let der: Data
        if let saved = try DeviceVault.read(name + "-certificate") {
            der = saved
        } else {
            der = try KeychainIdentityProvider.makeSelfSignedCertificate(key: key)
            try DeviceVault.write(der, name + "-certificate")
        }
        guard let certificate = SecCertificateCreateWithData(nil, der as CFData), let identity = Self.pair(certificate, key) else {
            throw IdentityError.identityUnavailable
        }
        return TLSIdentity(secIdentity: identity, certificateDER: der)
    }

    /// `SecIdentityCreate` joins a certificate and an in-memory key. Security.framework exports it,
    /// but the public headers only offer ways that go through a keychain.
    private static func pair(_ certificate: SecCertificate, _ key: SecKey) -> SecIdentity? {
        typealias Create = @convention(c) (CFAllocator?, SecCertificate, SecKey) -> Unmanaged<SecIdentity>?
        guard let symbol = dlsym(UnsafeMutableRawPointer(bitPattern: -2), "SecIdentityCreate") else { return nil }
        return unsafeBitCast(symbol, to: Create.self)(nil, certificate, key)?.takeRetainedValue()
    }
}
