import Shared
import SwiftUI

extension MainView {
    func handleIncomingGpx(_ url: URL) {
        let needsAccess = url.startAccessingSecurityScopedResource()
        defer { if needsAccess { url.stopAccessingSecurityScopedResource() } }
        let tempDir = FileManager.default
            .temporaryDirectory
            .appendingPathComponent(UUID().uuidString, isDirectory: true)
        let destination = tempDir.appendingPathComponent(url.lastPathComponent)
        do {
            try FileManager.default.createDirectory(at: tempDir, withIntermediateDirectories: true)
            try FileManager.default.copyItem(at: url, to: destination)
            viewModel.onEvent(event: GpxUiEventsGpxFileSelected(uri: destination.absoluteString, source: .files))
            navigationPath = NavigationPath()
        } catch {
            logError(message: "Failed to copy incoming GPX file: \(error)")
        }
    }

    /// Universal Links: the route planner import link carries no route, the user copied it to the clipboard first.
    func handleIncomingLink(_ url: URL) {
        let store = KoinRepositoryProvider.shared.incomingLinkStore
        if url.path.hasPrefix("/route-planner/import") {
            store.push(link: IncomingLinkRoutePlannerImportClipboard(text: AiRouteClipboard.readForImport()))
        } else {
            store.push(link: IncomingLinkText(text: url.absoluteString))
        }
        navigationPath = NavigationPath()
    }
}
