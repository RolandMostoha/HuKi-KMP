import Shared
import SwiftUI

extension MainView {
    func handleIncomingUrl(_ url: URL) {
        if url.isFileURL {
            handleIncomingGpx(url)
        } else {
            handleIncomingLink(url)
        }
    }

    /// Universal Links: the route planner import link carries no route, the user copied it to the clipboard first.
    private func handleIncomingLink(_ url: URL) {
        let store = KoinRepositoryProvider.shared.incomingLinkStore
        if url.path.hasPrefix("/route-planner/import") {
            store.push(link: IncomingLinkRoutePlannerImportClipboard(text: AiRouteClipboard.readForImport()))
        } else {
            store.push(link: IncomingLinkText(text: url.absoluteString))
        }
        navigationPath = NavigationPath()
    }
}
