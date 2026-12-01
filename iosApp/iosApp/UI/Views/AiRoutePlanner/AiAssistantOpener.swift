import Shared
import UIKit

/// Opens the assistant's website link, which iOS hands to ChatGPT's app when installed. The prompt also goes to the
/// pasteboard: Gemini's link can't take it, ChatGPT's may cut a prompt this long.
@MainActor
enum AiAssistantOpener {
    private static let chatGptWebUrl = "https://chatgpt.com/?prompt="
    // Gemini's site association claims no plain chat link, so this always opens Safari
    private static let geminiWebUrl = "https://gemini.google.com/app"

    static func open(assistant: AiAssistant, prompt: String) {
        AiRouteClipboard.copyPrompt(prompt)
        guard let url = url(for: assistant, prompt: prompt) else { return }
        UIApplication.shared.open(url)
    }

    private static func url(for assistant: AiAssistant, prompt: String) -> URL? {
        switch assistant {
        case .chatgpt:
            let encoded = prompt.addingPercentEncoding(withAllowedCharacters: .alphanumerics) ?? ""
            return URL(string: chatGptWebUrl + encoded)
        case .gemini:
            return URL(string: geminiWebUrl)
        }
    }
}
