import AppKit
import FeatureStatus
import SwiftUI

/// Pocket's colours, the same as the phone app's.
enum PocketStyle {
    static let blue = Color(red: 0x14 / 255, green: 0x63 / 255, blue: 0xD8 / 255)
    static let deepBlue = Color(red: 0x0B / 255, green: 0x3F / 255, blue: 0x94 / 255)
    static let peach = Color(red: 0xFF / 255, green: 0xC9 / 255, blue: 0xA8 / 255)
    static let coral = Color(red: 0xDD / 255, green: 0x55 / 255, blue: 0x30 / 255)
    static let plum = Color(red: 0x7A / 255, green: 0x45 / 255, blue: 0xB0 / 255)
    static let teal = Color(red: 0x0B / 255, green: 0x7F / 255, blue: 0x7A / 255)
    static let rose = Color(red: 0xC7 / 255, green: 0x3A / 255, blue: 0x6C / 255)
    static let indigo = Color(red: 0x4A / 255, green: 0x54 / 255, blue: 0xCF / 255)
    static let green = Color(red: 0x1F / 255, green: 0x87 / 255, blue: 0x48 / 255)
    static let slate = Color(red: 0x59 / 255, green: 0x64 / 255, blue: 0x75 / 255)

    static func hero(connected: Bool) -> LinearGradient {
        let colors = connected
            ? [Color(red: 0x2B / 255, green: 0x7B / 255, blue: 0xF0 / 255), Color(red: 0x0F / 255, green: 0x4B / 255, blue: 0xB0 / 255)]
            : [Color(red: 0x6B / 255, green: 0x76 / 255, blue: 0x88 / 255), Color(red: 0x3E / 255, green: 0x47 / 255, blue: 0x56 / 255)]
        return LinearGradient(colors: colors, startPoint: .topLeading, endPoint: .bottomTrailing)
    }
}

/// The logo: a phone tucked in a pocket, on a 156-unit square.
struct PocketMark: View {
    var pocket = PocketStyle.deepBlue

    var body: some View {
        Canvas { context, size in
            let factor = min(size.width, size.height) / 156
            context.scaleBy(x: factor, y: factor)
            context.translateBy(x: -26, y: -22)
            var phone = context
            phone.translateBy(x: 104, y: 90)
            phone.rotate(by: .degrees(8))
            phone.translateBy(x: -104, y: -90)
            phone.fill(Path(roundedRect: CGRect(x: 72, y: 32, width: 64, height: 118), cornerRadius: 15), with: .color(.white))
            phone.fill(Path(roundedRect: CGRect(x: 80, y: 42, width: 48, height: 98), cornerRadius: 8), with: .color(PocketStyle.peach))
            phone.fill(Path(roundedRect: CGRect(x: 95, y: 48, width: 18, height: 5), cornerRadius: 2.5), with: .color(PocketStyle.blue))
            var cloth = Path()
            cloth.move(to: CGPoint(x: 42, y: 94))
            cloth.addLine(to: CGPoint(x: 166, y: 94))
            cloth.addLine(to: CGPoint(x: 166, y: 136))
            cloth.addCurve(to: CGPoint(x: 104, y: 176), control1: CGPoint(x: 166, y: 162), control2: CGPoint(x: 146, y: 176))
            cloth.addCurve(to: CGPoint(x: 42, y: 136), control1: CGPoint(x: 62, y: 176), control2: CGPoint(x: 42, y: 162))
            cloth.closeSubpath()
            context.fill(cloth, with: .color(pocket))
            var stitches = Path()
            stitches.move(to: CGPoint(x: 56, y: 107))
            stitches.addLine(to: CGPoint(x: 152, y: 107))
            context.stroke(stitches, with: .color(Color(red: 0x8F / 255, green: 0xB9 / 255, blue: 0xF7 / 255)),
                           style: StrokeStyle(lineWidth: 4, lineCap: .round, dash: [9, 9]))
        }
        .accessibilityHidden(true)
    }
}

/// One notification still on the phone, as the panel shows it.
struct PanelAlert: Identifiable {
    let id: String
    let app: String
    let title: String
    let text: String
    let time: Date
    var code: String?
    var replyIndex: UInt32?
    var icon: NSImage?
}

/// What the panel shows. A plain value, so it can be drawn without a phone.
struct PanelState {
    var phoneName: String?
    var connected = false
    var status = ""
    var battery: Int?
    var charging = false
    var alerts: [PanelAlert] = []
    /// Why there are no notifications, when it is not simply that there are none.
    var notice: String?
    var canMirror = false
    var canSendFiles = false
    var canRing = false
    var ringing = false
}

struct PanelActions {
    var pair: @MainActor () -> Void = {}
    var showScreen: @MainActor () -> Void = {}
    var sendFile: @MainActor () -> Void = {}
    var photos: @MainActor () -> Void = {}
    var history: @MainActor () -> Void = {}
    var ring: @MainActor () -> Void = {}
    var settings: @MainActor () -> Void = {}
    var dismiss: @MainActor (PanelAlert) -> Void = { _ in }
    var clearAll: @MainActor () -> Void = {}
    var copy: @MainActor (String) -> Void = { _ in }
    var reply: @MainActor (PanelAlert, String) -> Void = { _, _ in }
}

/// The menu bar panel: the phone and its battery, the notifications on it (with Reply, Copy code
/// and Clear), and the things to do. `more` is the full menu, behind the ellipsis.
struct PocketPanel<More: View>: View {
    let state: PanelState
    let actions: PanelActions
    @ViewBuilder let more: More

    static var width: CGFloat { 372 }
    private static var alertsHeight: CGFloat { 330 }

    var body: some View {
        VStack(spacing: 14) {
            hero
            if state.connected { alerts }
            if state.connected { tiles }
            footer
        }
        .padding(14)
        .frame(width: Self.width)
    }

    private var hero: some View {
        ZStack(alignment: .bottomTrailing) {
            PocketStyle.hero(connected: state.connected)
            PocketMark(pocket: state.connected ? PocketStyle.deepBlue : Color(red: 0x2B / 255, green: 0x32 / 255, blue: 0x3D / 255))
                .frame(width: 104, height: 104)
                .offset(x: 2, y: 12)
            VStack(alignment: .leading, spacing: 8) {
                HStack(spacing: 6) {
                    Circle()
                        .fill(state.connected ? Color(red: 0.49, green: 0.94, blue: 0.65) : Color(red: 1, green: 0.76, blue: 0.48))
                        .frame(width: 7, height: 7)
                    Text(verbatim: state.status)
                }
                .font(.system(size: 11, weight: .semibold))
                .padding(.horizontal, 9)
                .padding(.vertical, 4)
                .background(.white.opacity(0.18), in: Capsule())
                Text(verbatim: state.phoneName ?? "Pocket")
                    .font(.system(size: 21, weight: .bold))
                    .lineLimit(2)
                if let battery = state.battery {
                    HStack(spacing: 6) {
                        Image(systemName: Self.batterySymbol(battery, charging: state.charging))
                        Text(verbatim: "\(battery)%" + (state.charging ? ", charging" : ""))
                    }
                    .font(.system(size: 13, weight: .medium))
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel(Text(verbatim: "Battery \(battery)%" + (state.charging ? ", charging" : "")))
                }
                if !state.connected, state.phoneName == nil {
                    Button("Pair a phone") { actions.pair() }
                        .buttonStyle(.plain)
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(Color(red: 0.17, green: 0.2, blue: 0.24))
                        .padding(.horizontal, 14)
                        .padding(.vertical, 7)
                        .background(.white, in: Capsule())
                }
            }
            .foregroundStyle(.white)
            .padding(16)
            .padding(.trailing, 96)
            .frame(maxWidth: .infinity, minHeight: 118, alignment: .topLeading)
        }
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
        .fixedSize(horizontal: false, vertical: true)
    }

    @ViewBuilder private var alerts: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text(verbatim: state.alerts.isEmpty ? "Notifications" : state.alerts.count == 1 ? "1 notification" : "\(state.alerts.count) notifications")
                    .font(.system(size: 13, weight: .semibold))
                Spacer()
                if !state.alerts.isEmpty {
                    Button("Clear all") { actions.clearAll() }
                        .buttonStyle(.plain)
                        .font(.system(size: 12, weight: .medium))
                        .foregroundStyle(Color.accentColor)
                }
            }
            .padding(.horizontal, 4)
            if state.alerts.isEmpty {
                VStack(spacing: 6) {
                    Image(systemName: state.notice == nil ? "checkmark.circle.fill" : "bell.slash.fill")
                        .font(.system(size: 26))
                        .foregroundStyle(state.notice == nil ? PocketStyle.green : PocketStyle.slate)
                    Text(verbatim: state.notice ?? "You're all caught up")
                        .font(.system(size: 13))
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.center)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 18)
                .padding(.horizontal, 16)
                .background(Color(nsColor: .controlBackgroundColor), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            } else if state.alerts.count <= 3 {
                rows
            } else {
                ScrollView { rows }.frame(height: Self.alertsHeight)
            }
        }
    }

    private var rows: some View {
        VStack(spacing: 8) {
            ForEach(state.alerts) { AlertCard(alert: $0, actions: actions) }
        }
    }

    private var tiles: some View {
        HStack(spacing: 8) {
            PanelTile(title: "Screen", symbol: "iphone", tint: PocketStyle.plum, action: actions.showScreen)
                .disabled(!state.canMirror)
                .help(state.canMirror ? "Show the phone's screen" : "Set up the phone screen in the phone app first")
            PanelTile(title: "Photos", symbol: "photo.on.rectangle", tint: PocketStyle.rose, action: actions.photos)
            PanelTile(title: "Send file", symbol: "arrow.up.doc.fill", tint: PocketStyle.teal, action: actions.sendFile)
                .disabled(!state.canSendFiles)
            PanelTile(title: state.ringing ? "Stop" : "Find", symbol: "bell.and.waves.left.and.right.fill", tint: PocketStyle.coral, action: actions.ring)
                .disabled(!state.canRing)
        }
    }

    private var footer: some View {
        HStack(spacing: 14) {
            if state.connected {
                Button { actions.history() } label: { Label("History", systemImage: "clock") }
            }
            Spacer()
            Button { actions.settings() } label: { Image(systemName: "gearshape") }
                .accessibilityLabel(Text("Settings"))
            Menu { more } label: { Image(systemName: "ellipsis.circle") }
                .menuStyle(.borderlessButton)
                .menuIndicator(.hidden)
                .fixedSize()
                .accessibilityLabel(Text("More"))
        }
        .buttonStyle(.plain)
        .font(.system(size: 13))
        .foregroundStyle(.secondary)
        .padding(.horizontal, 6)
    }

    static func batterySymbol(_ percent: Int, charging: Bool) -> String {
        if charging { return "battery.100percent.bolt" }
        switch percent {
        case ..<13: return "battery.0percent"
        case ..<38: return "battery.25percent"
        case ..<63: return "battery.50percent"
        case ..<88: return "battery.75percent"
        default: return "battery.100percent"
        }
    }
}

private struct AlertCard: View {
    let alert: PanelAlert
    let actions: PanelActions
    @State private var replying = false
    @State private var text = ""
    @State private var hovering = false
    @FocusState private var focused: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(alignment: .top, spacing: 10) {
                icon
                VStack(alignment: .leading, spacing: 2) {
                    HStack(alignment: .firstTextBaseline) {
                        Text(verbatim: alert.title.isEmpty ? alert.app : alert.title)
                            .font(.system(size: 13, weight: .semibold))
                            .lineLimit(1)
                        Spacer(minLength: 6)
                        Text(alert.time, style: .time)
                            .font(.system(size: 11))
                            .foregroundStyle(.secondary)
                    }
                    if !alert.text.isEmpty {
                        Text(verbatim: alert.text)
                            .font(.system(size: 13))
                            .foregroundStyle(.secondary)
                            .lineLimit(3)
                    }
                }
            }
            if replying {
                HStack(spacing: 6) {
                    TextField("Reply", text: $text)
                        .textFieldStyle(.plain)
                        .focused($focused)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 7)
                        .background(.background, in: Capsule())
                        .overlay(Capsule().strokeBorder(Color.accentColor, lineWidth: 1.5))
                        .onSubmit(send)
                    Button(action: send) {
                        Image(systemName: "arrow.up")
                            .font(.system(size: 13, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(width: 30, height: 30)
                            .background(PocketStyle.blue, in: Circle())
                    }
                    .buttonStyle(.plain)
                    .disabled(trimmed.isEmpty)
                    .accessibilityLabel(Text("Send reply"))
                }
            } else {
                HStack(spacing: 6) {
                    if let code = alert.code {
                        pill("Copy \(code)", strong: true) { actions.copy(code) }
                    }
                    if alert.replyIndex != nil {
                        pill("Reply", strong: alert.code == nil) {
                            replying = true
                            focused = true
                        }
                    }
                    pill("Clear", strong: false) { actions.dismiss(alert) }
                }
                .padding(.leading, 42)
            }
        }
        .padding(11)
        .background(Color(nsColor: .controlBackgroundColor), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(Color.primary.opacity(hovering ? 0.16 : 0.07)))
        .onHover { hovering = $0 }
        .accessibilityElement(children: .contain)
    }

    private var trimmed: String { text.trimmingCharacters(in: .whitespacesAndNewlines) }

    private func send() {
        guard !trimmed.isEmpty else { return }
        actions.reply(alert, trimmed)
        text = ""
        replying = false
    }

    private func pill(_ title: String, strong: Bool, action: @escaping @MainActor () -> Void) -> some View {
        Button(action: action) {
            Text(verbatim: title)
                .font(.system(size: 12, weight: .semibold))
                .padding(.horizontal, 11)
                .padding(.vertical, 4)
                .foregroundStyle(strong ? AnyShapeStyle(.white) : AnyShapeStyle(.primary))
                .background(strong ? AnyShapeStyle(PocketStyle.blue) : AnyShapeStyle(.quaternary), in: Capsule())
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder private var icon: some View {
        if let image = alert.icon {
            Image(nsImage: image).resizable().frame(width: 32, height: 32).accessibilityHidden(true)
        } else {
            Text(verbatim: String(alert.app.prefix(1)).uppercased())
                .font(.system(size: 15, weight: .bold))
                .foregroundStyle(.white)
                .frame(width: 32, height: 32)
                .background(Self.tint(alert.app), in: RoundedRectangle(cornerRadius: 9, style: .continuous))
                .accessibilityHidden(true)
        }
    }

    /// The same colour for the same app every time (`hashValue` changes between launches).
    private static func tint(_ app: String) -> Color {
        let tints = [PocketStyle.blue, PocketStyle.green, PocketStyle.plum, PocketStyle.rose, PocketStyle.indigo, PocketStyle.teal]
        return tints[app.unicodeScalars.reduce(0) { ($0 + Int($1.value)) % 997 } % tints.count]
    }
}

private struct PanelTile: View {
    let title: String
    let symbol: String
    let tint: Color
    let action: @MainActor () -> Void
    @Environment(\.isEnabled) private var enabled

    var body: some View {
        Button(action: action) {
            VStack(spacing: 7) {
                Image(systemName: symbol).font(.system(size: 19, weight: .semibold)).frame(height: 22)
                Text(verbatim: title).font(.system(size: 12, weight: .semibold))
            }
            .foregroundStyle(.white)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 12)
            .background(enabled ? tint : PocketStyle.slate.opacity(0.55), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
        .buttonStyle(.plain)
    }
}

/// `PocketPanel` wired to the app.
struct PocketPanelHost: View {
    let model: AppModel
    @Environment(\.openWindow) private var openWindow
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        VStack(spacing: 0) {
            UpdateBanner(state: model.updater.state) { model.updater.install($0) }
                .padding([.horizontal, .top], 14)
                .frame(width: PocketPanel<EmptyView>.width)
                .fixedSize(horizontal: false, vertical: true)
            PocketPanel(state: state, actions: actions) { MenuContent(model: model) }
        }
        .tint(PocketStyle.blue)
        .onAppear { model.updater.opened() }
    }

    private var live: [PanelAlert] {
        guard let phone = model.currentPhone, model.isConnected else { return [] }
        return model.notificationHistory.entries.filter { $0.live && $0.phoneID == phone.id }.map { e in
            PanelAlert(id: e.key, app: e.appName, title: e.title, text: e.text, time: e.postedAt, code: e.code,
                       replyIndex: e.replyIndex, icon: model.appIconURL(package: e.package).flatMap { NSImage(contentsOf: $0) })
        }
    }

    private var state: PanelState {
        let status = model.isConnected ? model.phoneStatus.status : nil
        var notice: String?
        if let a = model.notifications.phoneAvailability, !a.enabled {
            notice = "Turn on notifications in Pocket on your phone."
        } else if model.notificationHistory.retentionDays == 0 {
            notice = "Turn on notification history in Settings to see them here."
        }
        return PanelState(
            phoneName: model.currentPhone?.name, connected: model.isConnected, status: String(localized: model.statusText),
            battery: status?.batteryPercent, charging: status?.charging ?? false, alerts: live, notice: notice,
            canMirror: model.canMirror, canSendFiles: model.canSendFiles, canRing: model.canRing, ringing: model.ring.ringing
        )
    }

    private var actions: PanelActions {
        PanelActions(
            pair: {
                _ = model.startPairing()
                show(WindowID.pairing)
            },
            showScreen: {
                model.showMirror()
                dismiss()
            },
            sendFile: {
                dismiss()
                model.chooseFilesToSend()
            },
            photos: {
                model.phoneTab = .photos
                show(WindowID.phone)
            },
            history: {
                model.phoneTab = .notifications
                show(WindowID.phone)
            },
            ring: { Task { await model.ring.toggle(using: model.server) } },
            settings: { show(WindowID.settings) },
            dismiss: { alert in Task { await model.notifications.dismiss(key: alert.id) } },
            clearAll: {
                let keys = live.map(\.id)
                Task { for key in keys { await model.notifications.dismiss(key: key) } }
            },
            copy: { code in
                NSPasteboard.general.clearContents()
                NSPasteboard.general.setString(code, forType: .string)
            },
            reply: { alert, text in
                guard let index = alert.replyIndex else { return }
                Task { await model.notifications.reply(key: alert.id, actionIndex: index, text: text) }
            }
        )
    }

    private func show(_ id: String) {
        openWindow(id: id)
        NSApp.activate(ignoringOtherApps: true)
        dismiss()
    }
}
