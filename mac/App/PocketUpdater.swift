import AppKit
import CryptoKit
import Observation
import os
import Security
import SwiftUI

/// One downloadable version of the Mac app.
struct UpdateInfo: Equatable, Sendable {
    let build: Int
    let version: String
    let url: URL
    let sha256: String
    let size: Int
    let notes: [String]
}

/// The update file on the `updates` branch: a first line `signature=<base64>` (RSA, SHA-256) over
/// everything after it, then `key=value` lines. The same file serves the phone app (`android.…`).
enum UpdateManifest {
    static let host = "https://raw.githubusercontent.com/kaynine2213/mac-phone-bridge/"
    static let url = URL(string: host + "updates/latest.txt")!
    /// Pocket's update key (public half, PKCS#1).
    private static let publicKey =
        "MIICCgKCAgEA6mSIMFq4JTK7wzJBs7j8raRlOEmaHBwg72xGXelM0SSr9PnPLIq5uRchQvO0r8xK4oobE3XXjtEW45MmCx8VwI31e5Gh6VXqPSLi+32/iQ3KFCipZ0k+CjKxWVn8wB0KSupa1isInJyqX2p0Tq/Nc7CwRaC3gO8/j0XbXZBE3skiTl3uxWayEer8bpiJHIEZXYyKQQdFizT1nt2adVpe2p3RXMWML0NCKefbYtJ3x82Ch9prT8H9Acf8LV270BEfCzPQFR3/hnE8sbcEUaEw65Y4u212xd22Iwem+dqZPTkKeyafS2EQgtDqMDm/F7nmoq90vVrbzx1Y2K1yH7F6/2CLIcKItD1XQFoPsHJ6ZTfLp5upClD+X0Ph6uPR1WDXWpJ+v/DD/wVWBe1HlT1JUcLLK1nMYDrnxBKUesgJXY5xJOy4c6u8mNAcjEjtKQ8PgVE+sEMjc880oepSa0ZkbvmLEnD8VWQMl9g4HKL2yCTqXBwjSgRfN8GZiYRWCkhIfGBTYyFmqub8O3G7h8EXva6ZZaZOaDfYBsEIJlqbbEfyHrhvXQAs1q1tAtr6+KbUU2jatQXqYgDNSElui42A82g66hMi5MviURq3SVWyqMedFiuj5hc4BzkdXwtHNPHEeslld+7R6wtDJbDDbYHDPcgx+IwA6mR9yCbJtZ8gcx8CAwEAAQ=="

    /// The Mac's entry, or nil when the text is not signed by Pocket's key or makes no sense.
    static func parse(_ data: Data) -> UpdateInfo? {
        guard let end = data.firstIndex(of: 0x0A),
              let first = String(data: data[..<end], encoding: .utf8), first.hasPrefix("signature="),
              let signature = Data(base64Encoded: String(first.dropFirst("signature=".count)).trimmingCharacters(in: .whitespaces))
        else { return nil }
        let body = Data(data[data.index(after: end)...])
        let attributes: [String: Any] = [
            kSecAttrKeyType as String: kSecAttrKeyTypeRSA, kSecAttrKeyClass as String: kSecAttrKeyClassPublic,
        ]
        guard let raw = Data(base64Encoded: publicKey), let key = SecKeyCreateWithData(raw as CFData, attributes as CFDictionary, nil),
              SecKeyVerifySignature(key, .rsaSignatureMessagePKCS1v15SHA256, body as CFData, signature as CFData, nil),
              let text = String(data: body, encoding: .utf8)
        else { return nil }
        var values: [String: String] = [:]
        var notes: [String] = []
        for line in text.split(separator: "\n") {
            guard let i = line.firstIndex(of: "=") else { continue }
            let name = String(line[..<i]), value = String(line[line.index(after: i)...])
            if name == "note" { notes.append(value) } else { values[name] = value }
        }
        guard let build = values["mac.build"].flatMap(Int.init), let version = values["mac.version"], !version.isEmpty,
              let link = values["mac.url"], link.hasPrefix(host), let url = URL(string: link),
              let sha = values["mac.sha256"]?.lowercased(), sha.count == 64,
              let size = values["mac.size"].flatMap(Int.init), (1...200_000_000).contains(size)
        else { return nil }
        return UpdateInfo(build: build, version: version, url: url, sha256: sha, size: size, notes: Array(notes.prefix(8)))
    }
}

enum UpdateState: Equatable {
    case idle, checking, upToDate
    case ready(UpdateInfo)
    case downloading(UpdateInfo)
    case installing(UpdateInfo)
    /// `info` is nil when the check itself failed.
    case failed(UpdateInfo?, String)
}

/// Pocket updating itself from the `updates` branch of its own repository. The update file is
/// signed with Pocket's key, the download must match its SHA-256, and the new app must be Pocket
/// with an intact code signature; only then is this app replaced and opened again.
/// Checks at launch and when the panel opens, at most every six hours.
@MainActor
@Observable
final class PocketUpdater {
    private(set) var state: UpdateState = .idle
    /// "Install updates by itself" in Settings (default off).
    var automatic: Bool = UserDefaults.standard.bool(forKey: automaticKey) {
        didSet { UserDefaults.standard.set(automatic, forKey: Self.automaticKey) }
    }

    @ObservationIgnored private var lastCheck: Date?
    nonisolated private static let automaticKey = "installUpdatesAutomatically"
    private static let every: TimeInterval = 6 * 3600
    nonisolated private static let log = Logger(subsystem: "io.github.kaynine.pocket", category: "update")

    static var build: Int { Int(Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "") ?? 0 }
    static var version: String { Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "" }

    func start() {
        Task {
            await check(quiet: true)
            if automatic, case let .ready(info) = state { install(info) }
        }
    }

    /// The panel opened.
    func opened() {
        if let lastCheck, Date.now.timeIntervalSince(lastCheck) < Self.every { return }
        Task { await check(quiet: true) }
    }

    /// `quiet`: a failed check says nothing (no internet is not worth a message at every start).
    func check(quiet: Bool = false) async {
        switch state {
        case .checking, .downloading, .installing: return
        default: break
        }
        lastCheck = .now
        state = .checking
        do {
            let (data, response) = try await Self.session.data(from: UpdateManifest.url)
            guard (response as? HTTPURLResponse)?.statusCode == 200, data.count < 65_536 else { throw URLError(.badServerResponse) }
            guard let info = UpdateManifest.parse(data) else {
                state = quiet ? .idle : .failed(nil, "The update file couldn't be trusted, so nothing was installed.")
                Self.log.error("the update file is not signed by Pocket's key")
                return
            }
            state = info.build > Self.build ? .ready(info) : .upToDate
        } catch {
            Self.log.info("update check failed: \(String(describing: type(of: error)), privacy: .public)")
            state = quiet ? .idle : .failed(nil, "Couldn't check for updates. Is the internet on?")
        }
    }

    func install(_ info: UpdateInfo) {
        switch state {
        case .downloading, .installing: return
        default: break
        }
        let app = Bundle.main.bundleURL
        guard !app.path.contains("/AppTranslocation/"), app.pathExtension == "app" else {
            state = .failed(info, "Move Pocket to the Applications folder first, then open it from there.")
            return
        }
        state = .downloading(info)
        Task {
            do {
                let (file, response) = try await Self.session.download(from: info.url)
                defer { try? FileManager.default.removeItem(at: file) }
                guard (response as? HTTPURLResponse)?.statusCode == 200 else { throw URLError(.badServerResponse) }
                state = .installing(info)
                let id = Bundle.main.bundleIdentifier ?? ""
                try await Task.detached { try Self.swap(app, for: file, info: info, id: id) }.value
                Self.reopen(app)
            } catch let error as UpdateProblem {
                Self.log.error("update refused: \(error.message, privacy: .public)")
                state = .failed(info, error.message)
            } catch is URLError {
                state = .failed(info, "The download stopped. Try again.")
            } catch {
                Self.log.error("update failed: \(String(describing: error), privacy: .public)")
                state = .failed(info, "macOS didn't let Pocket replace itself. Allow Pocket in System Settings › Privacy & Security › App Management, then try again.")
            }
        }
    }

    private struct UpdateProblem: Error { let message: String }

    nonisolated private static let session: URLSession = {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.requestCachePolicy = .reloadIgnoringLocalAndRemoteCacheData
        return URLSession(configuration: configuration)
    }()

    /// Checks the download and puts it in the app's place.
    nonisolated private static func swap(_ app: URL, for file: URL, info: UpdateInfo, id: String) throws {
        let mismatch = UpdateProblem(message: "The download didn't match, so it wasn't installed.")
        let data = try Data(contentsOf: file)
        let hash = SHA256.hash(data: data).map { String(format: "%02x", $0) }.joined()
        guard data.count == info.size, hash == info.sha256 else { throw mismatch }

        let fm = FileManager.default
        let staging = try fm.url(for: .itemReplacementDirectory, in: .userDomainMask, appropriateFor: app, create: true)
        defer { try? fm.removeItem(at: staging) }
        let unzip = Process()
        unzip.executableURL = URL(fileURLWithPath: "/usr/bin/ditto")
        unzip.arguments = ["-x", "-k", file.path, staging.path]
        try unzip.run()
        unzip.waitUntilExit()
        let new = staging.appendingPathComponent("Pocket.app")
        guard unzip.terminationStatus == 0,
              let plist = NSDictionary(contentsOf: new.appendingPathComponent("Contents/Info.plist")),
              plist["CFBundleIdentifier"] as? String == id, plist["CFBundleVersion"] as? String == String(info.build)
        else { throw mismatch }
        var code: SecStaticCode?
        let flags = SecCSFlags(rawValue: kSecCSCheckAllArchitectures | kSecCSStrictValidate | kSecCSCheckNestedCode)
        guard SecStaticCodeCreateWithPath(new as CFURL, [], &code) == errSecSuccess, let code,
              SecStaticCodeCheckValidity(code, flags, nil) == errSecSuccess
        else { throw mismatch }
        _ = try fm.replaceItemAt(app, withItemAt: new)
    }

    /// Opens the new app once this one is gone, then quits.
    private static func reopen(_ app: URL) {
        let shell = Process()
        shell.executableURL = URL(fileURLWithPath: "/bin/sh")
        shell.arguments = ["-c", "while kill -0 \"$1\" 2>/dev/null; do sleep 0.2; done; open \"$2\"", "sh", String(getpid()), app.path]
        try? shell.run()
        NSApp.terminate(nil)
    }
}

/// "An update is ready", its progress, or what went wrong; nothing at all otherwise.
struct UpdateBanner: View {
    let state: UpdateState
    let install: @MainActor (UpdateInfo) -> Void

    var body: some View {
        switch state {
        case .idle, .checking, .upToDate, .failed(nil, _): EmptyView()
        case let .ready(info): banner(info, title: "Update ready", line: nil, button: "Update")
        case let .downloading(info): banner(info, title: "Downloading…", line: nil, button: nil)
        case let .installing(info): banner(info, title: "Installing…", line: "Pocket will reopen by itself.", button: nil)
        case let .failed(info?, message): banner(info, title: "Update didn't install", line: message, button: "Try again")
        }
    }

    private func banner(_ info: UpdateInfo, title: String, line: String?, button: String?) -> some View {
        HStack(spacing: 11) {
            Image(systemName: "arrow.down")
                .font(.system(size: 15, weight: .bold))
                .foregroundStyle(.white)
                .frame(width: 34, height: 34)
                .background(PocketStyle.green, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 1) {
                Text(verbatim: title).font(.system(size: 13, weight: .semibold))
                Text(verbatim: line ?? "Pocket \(info.version)" + (info.notes.first.map { ": " + $0 } ?? ""))
                    .font(.system(size: 12))
                    .foregroundStyle(.secondary)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: 4)
            if let button {
                Button(action: { install(info) }) {
                    Text(verbatim: button)
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 13)
                        .padding(.vertical, 6)
                        .background(PocketStyle.blue, in: Capsule())
                }
                .buttonStyle(.plain)
            } else {
                ProgressView().controlSize(.small)
            }
        }
        .padding(11)
        .background(Color(nsColor: .controlBackgroundColor), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(Color.primary.opacity(0.07)))
    }
}

/// The Settings section: the version, "Check now", and the automatic switch.
struct UpdateSettings: View {
    @Bindable var updater: PocketUpdater

    var body: some View {
        Section("Updates") {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(verbatim: "Pocket \(PocketUpdater.version)")
                    Text(verbatim: line).font(.callout).foregroundStyle(.secondary)
                }
                Spacer()
                if case let .ready(info) = updater.state {
                    Button("Update") { updater.install(info) }
                } else {
                    Button("Check now") { Task { await updater.check() } }.disabled(updater.state == .checking)
                }
            }
            Toggle("Install updates when Pocket opens", isOn: $updater.automatic)
        }
    }

    private var line: String {
        switch updater.state {
        case .idle: "Checks GitHub for new versions"
        case .checking: "Checking…"
        case .upToDate: "You have the latest version"
        case let .ready(info): "Version \(info.version) is ready"
        case .downloading: "Downloading…"
        case .installing: "Installing…"
        case let .failed(_, message): message
        }
    }
}
