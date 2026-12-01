package hu.mostoha.mobile.kmp.huki.util

import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.kmp.huki.model.domain.AiRouteIdea
import hu.mostoha.mobile.kmp.huki.model.domain.byGroup

/**
 * The `[User Request]` part of the AI route prompt: the user's description, then one line per idea group in the app
 * language, e.g. "Nehézség: Könnyű".
 */
object AiRouteRequest {
    fun build(description: String, ideas: Set<AiRouteIdea>, resolve: (StringResource) -> String): String {
        val ideaLines = ideas.byGroup().map { (group, groupIdeas) ->
            "${resolve(group.title)}: ${groupIdeas.joinToString { resolve(it.label) }}"
        }
        return listOf(description.trim(), ideaLines.joinToString("\n"))
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
    }

    fun isEmpty(description: String, ideas: Set<AiRouteIdea>): Boolean = description.isBlank() && ideas.isEmpty()
}
