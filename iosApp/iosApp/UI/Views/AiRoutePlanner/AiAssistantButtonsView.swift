import Shared
import SwiftUI

struct AiAssistantButtonsView: View {
    let strings: Strings
    let isPromptCopied: Bool
    let onChatGptClicked: () -> Void
    let onGeminiClicked: () -> Void
    let onCopyPromptClicked: () -> Void

    private let primary = Color(SharedRes.colors().primary.getUIColor())

    var body: some View {
        VStack(spacing: 6) {
            HStack(spacing: 8) {
                assistantButton(
                    title: strings.get(id: SharedRes.strings().ai_route_planner_chatgpt),
                    testTag: TestTags.shared.AI_ROUTE_PLANNER_CHATGPT_BUTTON,
                    action: onChatGptClicked
                ) {
                    ChatGptLogo(size: 22)
                }
                assistantButton(
                    title: strings.get(id: SharedRes.strings().ai_route_planner_gemini),
                    testTag: TestTags.shared.AI_ROUTE_PLANNER_GEMINI_BUTTON,
                    action: onGeminiClicked
                ) {
                    Image(uiImage: SharedRes.images().ic_logo_gemini.toUIImage()!)
                        .resizable()
                        .frame(width: 22, height: 22)
                }
            }
            copyPromptButton
            Text(strings.get(id: SharedRes.strings().ai_route_planner_app_needed))
                .font(.caption)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 16)
        }
        .padding(.bottom, 8)
    }

    private func assistantButton<Logo: View>(
        title: String,
        testTag: String,
        action: @escaping () -> Void,
        @ViewBuilder logo: () -> Logo
    ) -> some View {
        Button(action: action) {
            HStack(spacing: 8) {
                logo()
                Text(title)
                    .font(.headline)
                    .foregroundStyle(.primary)
            }
            .frame(maxWidth: .infinity, minHeight: 52)
            .background(Color(.secondarySystemGroupedBackground), in: .capsule)
            .overlay { Capsule().strokeBorder(Color(.separator)) }
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier(testTag)
    }

    private var copyPromptButton: some View {
        Button(action: onCopyPromptClicked) {
            Label(
                strings.get(id: isPromptCopied
                    ? SharedRes.strings().ai_route_planner_prompt_copied
                    : SharedRes.strings().ai_route_planner_copy_prompt),
                systemImage: isPromptCopied ? "checkmark" : "doc.on.doc"
            )
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(primary)
            .contentTransition(.symbolEffect(.replace))
            .padding(.vertical, 6)
        }
        .sensoryFeedback(.success, trigger: isPromptCopied) { _, copied in copied }
        .accessibilityIdentifier(TestTags.shared.AI_ROUTE_PLANNER_COPY_PROMPT)
    }
}

/// OpenAI's Blossom exactly as published: its black or white file by color scheme, never tinted. The file keeps clear
/// space around the mark (half of its width), so it is drawn at twice the slot to match the other icons.
struct ChatGptLogo: View {
    let size: CGFloat

    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let logo = colorScheme == .dark
            ? SharedRes.images().ic_logo_chatgpt_white
            : SharedRes.images().ic_logo_chatgpt_black
        Image(uiImage: logo.toUIImage()!)
            .resizable()
            .frame(width: size * 2, height: size * 2)
            .frame(width: size, height: size)
            .accessibilityHidden(true)
    }
}

#Preview {
    AiAssistantButtonsView(
        strings: Strings(),
        isPromptCopied: false,
        onChatGptClicked: {},
        onGeminiClicked: {},
        onCopyPromptClicked: {}
    )
    .padding()
}
