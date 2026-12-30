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
}
