package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.IncomingLink
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Duration.Companion.hours

interface IncomingLinkStore {
    /**
     * The link waiting to be opened, kept until consumed so a link arriving before the map exists is not lost.
     */
    val pendingLink: StateFlow<IncomingLink?>

    /**
     * Emits once a link resolved to a location, so the UI can bring the map to the front.
     */
    val linkOpened: SharedFlow<Unit>

    fun push(link: IncomingLink)

    fun consume()

    fun markOpened()

    /**
     * Set when the user leaves for an AI assistant, so HuKi checks the clipboard for a route link on their return
     * for [AI_ROUTE_HANDOFF_WINDOW]; never on other returns.
     */
    fun markAiRouteHandoff()

    fun isAwaitingAiRoute(): Boolean

    fun clearAiRouteHandoff()

    companion object {
        val AI_ROUTE_HANDOFF_WINDOW = 1.hours
    }
}
