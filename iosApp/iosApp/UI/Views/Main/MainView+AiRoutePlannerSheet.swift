import Shared
import SwiftUI

extension MainView {
    func aiRoutePlannerSheet() -> some View {
        AiRoutePlannerSheetView(
            strings: strings,
            onAssistantClicked: { assistant, request in
                // ChatGPT's link opens its app when installed, iOS can't tell in advance; Gemini's always opens Safari
                viewModel.onEvent(
                    event: AiRoutePlannerUiEventsAiAssistantClicked(
                        assistant: assistant,
                        request: request,
                        isAppInstalled: assistant != .gemini
                    )
                )
            },
            onCopyPromptClicked: { request in
                viewModel.onEvent(event: AiRoutePlannerUiEventsCopyPromptClicked(request: request))
            },
            onDismissRequest: {
                viewModel.onEvent(event: MainUiEventsSheetDismissed())
            }
        )
        .presentationDetents([.large])
        .presentationBackground(Color(.systemGroupedBackground))
        .presentationDragIndicator(.visible)
    }
}
