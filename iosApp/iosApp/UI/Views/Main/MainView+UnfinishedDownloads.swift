import Shared
import SwiftUI

extension MainView {
    func unfinishedDownloadsBanner(uiState: MainUiState) -> some View {
        UnfinishedDownloadsBannerOverlay(
            strings: strings,
            banner: uiState.unfinishedDownloads,
            leadingInset: sidePanelMapInset,
            onEvent: { viewModel.onEvent(event: $0) }
        )
    }
}

struct UnfinishedDownloadsBannerOverlay: View {
    let strings: Strings
    let banner: UnfinishedDownloadsBanner?
    let leadingInset: CGFloat
    let onEvent: (MainUiEvents) -> Void

    private let maxWidth: CGFloat = 480

    var body: some View {
        VStack {
            if let banner {
                UnfinishedDownloadsBannerView(strings: strings, banner: banner, onEvent: onEvent)
                    .frame(maxWidth: maxWidth)
                    .padding(.horizontal, 12)
                    .padding(.top, 8)
                    .transition(.move(edge: .top).combined(with: .opacity))
                    .onAppear {
                        AccessibilityNotification.Announcement(strings.get(desc: banner.title)).post()
                    }
            }
            Spacer()
        }
        .padding(.leading, leadingInset)
        .animation(.spring(duration: 0.4), value: banner)
    }
}

struct UnfinishedDownloadsBannerView: View {
    let strings: Strings
    let banner: UnfinishedDownloadsBanner
    let onEvent: (MainUiEvents) -> Void

    var body: some View {
        StatusBannerView(
            strings: strings,
            systemImage: "arrow.down.circle",
            title: strings.get(desc: banner.title),
            subtitle: strings.get(desc: banner.subtitle),
            closeAccessibilityIdentifier: TestTags.shared.OFFLINE_UNFINISHED_BANNER_CLOSE,
            onClose: { onEvent(OfflineAreaUiEventsUnfinishedDownloadsDismissed.shared) },
            onTap: { onEvent(OfflineAreaUiEventsUnfinishedDownloadsContinueClicked.shared) },
            tapAccessibilityHint: strings.get(id: SharedRes.strings().offline_unfinished_a11y_continue),
            type: banner.type
        )
        .accessibilityIdentifier(TestTags.shared.OFFLINE_UNFINISHED_BANNER)
    }
}

#Preview("One area") {
    ZStack(alignment: .top) {
        Color.green.opacity(0.3).ignoresSafeArea()
        UnfinishedDownloadsBannerView(
            strings: Strings(),
            banner: UnfinishedDownloadsBanner(areaIds: ["1"], isSticky: false),
            onEvent: { _ in }
        )
        .padding()
    }
}

#Preview("Two areas") {
    ZStack(alignment: .top) {
        Color.green.opacity(0.3).ignoresSafeArea()
        UnfinishedDownloadsBannerView(
            strings: Strings(),
            banner: UnfinishedDownloadsBanner(areaIds: ["1", "2"], isSticky: false),
            onEvent: { _ in }
        )
        .padding()
    }
    .preferredColorScheme(.dark)
}
