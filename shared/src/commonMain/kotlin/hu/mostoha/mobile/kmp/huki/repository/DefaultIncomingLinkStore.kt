package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.IncomingLink
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Clock
import kotlin.time.Instant

class DefaultIncomingLinkStore(private val clock: Clock = Clock.System) : IncomingLinkStore {
    private var aiRouteHandoffAt: Instant? = null

    private val _pendingLink = MutableStateFlow<IncomingLink?>(null)
    override val pendingLink: StateFlow<IncomingLink?> = _pendingLink.asStateFlow()

    private val _linkOpened = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val linkOpened: SharedFlow<Unit> = _linkOpened.asSharedFlow()

    override fun push(link: IncomingLink) {
        _pendingLink.value = link
    }

    override fun consume() {
        _pendingLink.value = null
    }

    override fun markOpened() {
        _linkOpened.tryEmit(Unit)
    }

    override fun markAiRouteHandoff() {
        aiRouteHandoffAt = clock.now()
    }

    override fun isAwaitingAiRoute(): Boolean {
        val handoffAt = aiRouteHandoffAt ?: return false
        return clock.now() - handoffAt < IncomingLinkStore.AI_ROUTE_HANDOFF_WINDOW
    }

    override fun clearAiRouteHandoff() {
        aiRouteHandoffAt = null
    }
}
