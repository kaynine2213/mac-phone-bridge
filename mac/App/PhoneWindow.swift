import SwiftUI

/// The "Phone" window: a sidebar with one row per thing done with the phone (Notifications, Photos,
/// Files, Send, Now Playing) and the phone itself at its foot; "Show Phone Screen" in the toolbar
/// while the phone can show its screen.
/// Closing it drops the photo thumbnails (they live in memory only, while the window is open).
struct PhoneWindow: View {
    let model: AppModel

    var body: some View {
        NavigationSplitView {
            List(selection: Binding(get: { model.phoneTab }, set: { if let tab = $0 { model.phoneTab = tab } })) {
                row(.notifications, "Notifications", "bell.fill", PocketStyle.blue)
                row(.photos, "Photos", "photo.fill", PocketStyle.rose)
                row(.files, "Files", "folder.fill", PocketStyle.indigo)
                row(.send, "Send", "paperplane.fill", PocketStyle.teal)
                row(.nowPlaying, "Now Playing", "music.note", PocketStyle.coral)
            }
            .navigationSplitViewColumnWidth(min: 190, ideal: 210, max: 260)
            .safeAreaInset(edge: .bottom) { phoneCard }
        } detail: {
            Group {
                switch model.phoneTab {
                case .send: SendTab(model: model)
                case .notifications: NotificationsTab(model: model)
                case .photos: PhotosTab(model: model)
                case .files: FilesTab(model: model)
                case .nowPlaying: NowPlayingTab(model: model)
                }
            }
            .padding(20)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .navigationTitle(Text(verbatim: title))
        }
        .frame(minWidth: 780, minHeight: 500)
        .tint(PocketStyle.blue)
        .toolbar {
            if model.canMirror {
                ToolbarItem {
                    Button("Show Phone Screen", systemImage: "iphone") { model.showMirror() }
                        .accessibilityLabel(Text("Show Phone Screen"))
                }
            }
        }
        .onDisappear { model.photos.clear() }
    }

    private var title: String {
        switch model.phoneTab {
        case .send: "Send"
        case .notifications: "Notifications"
        case .photos: "Photos"
        case .files: "Files"
        case .nowPlaying: "Now Playing"
        }
    }

    private func row(_ tab: PhoneTab, _ name: String, _ symbol: String, _ tint: Color) -> some View {
        HStack(spacing: 10) {
            Image(systemName: symbol)
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(.white)
                .frame(width: 26, height: 26)
                .background(tint, in: RoundedRectangle(cornerRadius: 7, style: .continuous))
                .accessibilityHidden(true)
            Text(verbatim: name).font(.system(size: 14))
        }
        .padding(.vertical, 3)
        .tag(tab)
    }

    private var phoneCard: some View {
        HStack(spacing: 10) {
            PocketMark(pocket: model.isConnected ? PocketStyle.deepBlue : PocketStyle.slate)
                .frame(width: 34, height: 34)
                .padding(5)
                .background(PocketStyle.hero(connected: model.isConnected), in: RoundedRectangle(cornerRadius: 11, style: .continuous))
            VStack(alignment: .leading, spacing: 1) {
                Text(verbatim: model.currentPhone?.name ?? "No phone")
                    .font(.system(size: 13, weight: .semibold))
                    .lineLimit(1)
                HStack(spacing: 4) {
                    Text(model.statusText)
                    if model.isConnected, let status = model.phoneStatus.status { Text(verbatim: "\(status.batteryPercent)%") }
                }
                .font(.system(size: 11))
                .foregroundStyle(.secondary)
            }
            Spacer(minLength: 0)
        }
        .padding(10)
        .background(.quaternary.opacity(0.6), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        .padding(10)
        .accessibilityElement(children: .combine)
    }
}
