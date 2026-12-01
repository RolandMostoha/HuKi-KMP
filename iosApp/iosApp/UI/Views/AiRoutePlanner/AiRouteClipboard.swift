import Shared
import UIKit

/// Hands the prompt to the assistant through the pasteboard, and back in HuKi picks up the route link the user
/// copied there. Checks only after an AI handoff, never on other returns.
@MainActor
enum AiRouteClipboard {
    // The pasteboard as HuKi last wrote or read it, so neither the prompt nor the same text is read again
    private static var seenChangeCount: Int?
    // Bumped by every read, so a return check still waiting drops what the import link already read
    private static var readCount = 0

    static func copyPrompt(_ prompt: String) {
        UIPasteboard.general.string = prompt
        seenChangeCount = UIPasteboard.general.changeCount
    }

    static func readForImport() -> String? {
        KoinRepositoryProvider.shared.incomingLinkStore.clearAiRouteHandoff()
        markRead()
        return UIPasteboard.general.string
    }

    static func checkOnReturn() {
        let store = KoinRepositoryProvider.shared.incomingLinkStore
        let pasteboard = UIPasteboard.general
        guard store.isAwaitingAiRoute(), pasteboard.changeCount != seenChangeCount else { return }
        // One look per handoff: a later copy elsewhere is none of HuKi's business
        store.clearAiRouteHandoff()
        markRead()
        let checkedReadCount = readCount
        let checkedChangeCount = pasteboard.changeCount
        // Looks without reading, so the system paste prompt only shows for a probable link
        pasteboard.detectPatterns(for: [.probableWebURL]) { result in
            guard case .success(let patterns) = result, patterns.contains(.probableWebURL) else { return }
            Task { @MainActor in
                guard checkedReadCount == readCount, pasteboard.changeCount == checkedChangeCount,
                      let text = pasteboard.string else { return }
                store.push(link: IncomingLinkClipboardOnReturn(text: text))
            }
        }
    }

    private static func markRead() {
        seenChangeCount = UIPasteboard.general.changeCount
        readCount += 1
    }
}
