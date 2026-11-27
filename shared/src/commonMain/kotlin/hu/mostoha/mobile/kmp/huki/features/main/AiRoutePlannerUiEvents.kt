package hu.mostoha.mobile.kmp.huki.features.main

import hu.mostoha.mobile.kmp.huki.model.domain.AiAssistant

sealed interface AiRoutePlannerUiEvents : MainUiEvents {
    data object AiRoutePlannerClicked : AiRoutePlannerUiEvents
    data class AiAssistantClicked(
        val assistant: AiAssistant,
        val request: String,
        val isAppInstalled: Boolean,
    ) : AiRoutePlannerUiEvents
    data class CopyPromptClicked(val request: String) : AiRoutePlannerUiEvents
}
