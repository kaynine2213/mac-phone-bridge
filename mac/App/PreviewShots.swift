#if DEBUG
import AppKit
import SwiftUI

/// Debug builds only: with `POCKET_SHOTS=<folder>` the app draws its menu bar panel with made-up
/// notifications into PNG files there and quits, so CI can show what a change looks like.
@MainActor
enum PreviewShots {
    static func runIfAsked() {
        guard let folder = ProcessInfo.processInfo.environment["POCKET_SHOTS"] else { return }
        let connected = PanelState(
            phoneName: "Galaxy S25 Ultra", connected: true, status: "Connected", battery: 82, charging: false,
            alerts: [
                PanelAlert(id: "1", app: "WhatsApp", title: "Maya Chen", text: "7? I'll book a table for four", time: .now, replyIndex: 0),
                PanelAlert(id: "2", app: "Messages", title: "Sign-in code", text: "Your code is 000000", time: .now, code: "000000"),
                PanelAlert(id: "3", app: "Instagram", title: "Dev Patel", text: "Sent you the photos from last night", time: .now, replyIndex: 1),
            ],
            canMirror: true, canSendFiles: true, canRing: true
        )
        var quiet = connected
        quiet.alerts = []
        quiet.canMirror = false
        let offline = PanelState(phoneName: "Galaxy S25 Ultra", status: "Not connected")
        let first = PanelState(status: "No phone paired")
        for (name, state, dark) in [
            ("panel-light", connected, false), ("panel-dark", connected, true),
            ("panel-quiet", quiet, false), ("panel-offline", offline, false), ("panel-first", first, false),
        ] {
            draw(PocketPanel(state: state, actions: PanelActions()) { Text(verbatim: "") }, dark: dark, to: folder + "/\(name).png")
        }
        let info = UpdateInfo(build: 1, version: "0.2.20", url: URL(fileURLWithPath: "/"), sha256: "", size: 1, notes: ["Volume slider for your Mac", "Inbox tab"])
        draw(UpdateBanner(state: .ready(info)) { _ in }.padding(14).frame(width: 372), dark: false, to: folder + "/panel-update.png")
        exit(0)
    }

    private static func draw(_ view: some View, dark: Bool, to path: String) {
        let host = NSHostingView(rootView: view.background(Color(nsColor: .windowBackgroundColor)))
        host.frame = CGRect(origin: .zero, size: host.fittingSize)
        let window = NSWindow(contentRect: host.frame, styleMask: .borderless, backing: .buffered, defer: false)
        window.appearance = NSAppearance(named: dark ? .darkAqua : .aqua)
        window.contentView = host
        host.layoutSubtreeIfNeeded()
        RunLoop.main.run(until: .now + 0.3)
        guard let rep = host.bitmapImageRepForCachingDisplay(in: host.bounds) else { return }
        host.cacheDisplay(in: host.bounds, to: rep)
        try? rep.representation(using: .png, properties: [:])?.write(to: URL(fileURLWithPath: path))
    }
}
#endif
