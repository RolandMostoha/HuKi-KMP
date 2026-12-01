import Shared
import SwiftUI

struct AiRoutePlannerSheetView: View {
    let strings: Strings
    let onAssistantClicked: (_ assistant: AiAssistant, _ request: String) -> Void
    let onCopyPromptClicked: (_ request: String) -> Void
    let onDismissRequest: () -> Void

    @State private var description = ""
    @State private var selectedIdeas: Set<AiRouteIdea> = []
    @State private var isIdeasExpanded = false
    @State private var missingDescriptionAttempts = 0
    @State private var isPromptCopied = false
    @State private var isGeminiHintPresented = false
    @FocusState private var isInputFocused: Bool

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    AiRoutePlannerStepsView(strings: strings)
                        .padding(.bottom, 24)
                    AiRoutePlannerInputView(
                        strings: strings,
                        description: $description,
                        isError: missingDescriptionAttempts > 0,
                        isFocused: $isInputFocused
                    )
                    descriptionMissingHint
                    AiRouteIdeasView(
                        strings: strings,
                        selectedIdeas: $selectedIdeas,
                        isExpanded: $isIdeasExpanded
                    )
                    .padding(.top, 8)
                }
                .padding(16)
            }
            .scrollDismissesKeyboard(.interactively)
            .bottomBar { footer }
            .navigationTitle(strings.get(id: SharedRes.strings().ai_route_planner_title))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { toolbarContent }
            .navigationDestination(for: AiRoutePlannerGuideRoute.self) { _ in
                AiRoutePlannerGuideView(strings: strings)
            }
        }
        .onChange(of: description) { _, newValue in
            if !newValue.trimmingCharacters(in: .whitespaces).isEmpty { missingDescriptionAttempts = 0 }
        }
        .onChange(of: selectedIdeas) { _, newValue in
            if !newValue.isEmpty { missingDescriptionAttempts = 0 }
        }
        .alert(
            strings.get(id: SharedRes.strings().ai_route_planner_gemini_paste_hint),
            isPresented: $isGeminiHintPresented
        ) {
            Button(strings.get(id: SharedRes.strings().ai_route_planner_open_gemini)) {
                withRequest { onAssistantClicked(.gemini, $0) }
            }
            Button(strings.get(id: SharedRes.strings().a11y_close), role: .cancel) {}
        }
        .accessibilityIdentifier(TestTags.shared.AI_ROUTE_PLANNER_SHEET)
    }

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        ToolbarItem(placement: .topBarLeading) {
            NavigationLink(value: AiRoutePlannerGuideRoute.guide) {
                Image(systemName: "questionmark")
            }
            .accessibilityLabel(strings.get(id: SharedRes.strings().ai_route_planner_guide_title))
            .accessibilityIdentifier(TestTags.shared.AI_ROUTE_PLANNER_GUIDE_BUTTON)
        }
        ToolbarItem(placement: .topBarTrailing) {
            closeButton
        }
    }

    @ViewBuilder
    private var closeButton: some View {
        if #available(iOS 26, *) {
            Button(role: .close, action: onDismissRequest)
                .accessibilityIdentifier(TestTags.shared.AI_ROUTE_PLANNER_CLOSE_BUTTON)
        } else {
            Button(action: onDismissRequest) { Image(systemName: "xmark") }
                .accessibilityLabel(strings.get(id: SharedRes.strings().a11y_close))
                .accessibilityIdentifier(TestTags.shared.AI_ROUTE_PLANNER_CLOSE_BUTTON)
        }
    }

    @ViewBuilder
    private var descriptionMissingHint: some View {
        if missingDescriptionAttempts > 0 {
            Label(
                strings.get(id: SharedRes.strings().ai_route_planner_description_missing),
                systemImage: "info.circle"
            )
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(.red)
            .padding(.top, 8)
            .padding(.leading, 6)
            .transition(.opacity)
        }
    }

    private var footer: some View {
        AiAssistantButtonsView(
            strings: strings,
            isPromptCopied: isPromptCopied,
            onChatGptClicked: { withRequest { onAssistantClicked(.chatgpt, $0) } },
            onGeminiClicked: { withRequest { _ in isGeminiHintPresented = true } },
            onCopyPromptClicked: { withRequest(copyPrompt) }
        )
        .padding(.horizontal, 16)
        .padding(.top, 12)
    }

    private func copyPrompt(_ request: String) {
        onCopyPromptClicked(request)
        withAnimation { isPromptCopied = true }
        Task {
            try? await Task.sleep(for: .seconds(2))
            withAnimation { isPromptCopied = false }
        }
    }

    private func withRequest(_ onRequest: (String) -> Void) {
        if AiRouteRequest.shared.isEmpty(description: description, ideas: selectedIdeas) {
            withAnimation { missingDescriptionAttempts += 1 }
            isInputFocused = true
        } else {
            onRequest(AiRouteRequest.shared.build(description: description, ideas: selectedIdeas) { id in
                strings.get(id: id)
            })
        }
    }
}

private extension View {
    @ViewBuilder
    func bottomBar<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        if #available(iOS 26, *) {
            safeAreaBar(edge: .bottom, content: content)
        } else {
            safeAreaInset(edge: .bottom) { content().background(Color(.systemGroupedBackground)) }
        }
    }
}

enum AiRoutePlannerGuideRoute: Hashable {
    case guide
}

#Preview {
    Color.green.opacity(0.3)
        .ignoresSafeArea()
        .sheet(isPresented: .constant(true)) {
            AiRoutePlannerSheetView(
                strings: Strings(),
                onAssistantClicked: { _, _ in },
                onCopyPromptClicked: { _ in },
                onDismissRequest: {}
            )
        }
}
