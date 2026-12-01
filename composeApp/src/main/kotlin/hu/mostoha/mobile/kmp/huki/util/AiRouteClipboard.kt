package hu.mostoha.mobile.kmp.huki.util

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.view.textclassifier.TextClassifier
import hu.mostoha.mobile.kmp.huki.model.domain.IncomingLink
import hu.mostoha.mobile.kmp.huki.repository.IncomingLinkStore

/**
 * Back in HuKi after an AI handoff, hands the route link the user copied in the assistant to the planner. Only a clip
 * set since HuKi last looked is read, so neither the prompt nor an older clip is read (Android 12+ toasts each read).
 */
object AiRouteClipboard {
    private var seenClipTimestamp: Long? = null

    fun markSeen(context: Context) {
        seenClipTimestamp = context.clipboard()?.primaryClipDescription?.timestamp
    }

    fun checkOnReturn(context: Context, incomingLinkStore: IncomingLinkStore) {
        if (!incomingLinkStore.isAwaitingAiRoute()) return
        val clipboard = context.clipboard() ?: return
        val description = clipboard.primaryClipDescription
        if (description == null || description.timestamp == seenClipTimestamp) return
        seenClipTimestamp = description.timestamp
        // One look per handoff: a later copy elsewhere is none of HuKi's business
        incomingLinkStore.clearAiRouteHandoff()
        val text = clipboard.primaryClip
            ?.takeIf { description.mayBeLink() && it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(context)
            ?.toString()
        if (!text.isNullOrBlank()) incomingLinkStore.push(IncomingLink.ClipboardOnReturn(text))
    }

    private fun Context.clipboard(): ClipboardManager? = getSystemService(ClipboardManager::class.java)

    /**
     * Android 12+ classifies a clip on its own, so text without a link is skipped without reading it (no toast).
     */
    private fun ClipDescription.mayBeLink(): Boolean {
        if (!hasMimeType(TEXT_MIME_TYPES)) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return classificationStatus != ClipDescription.CLASSIFICATION_COMPLETE ||
            getConfidenceScore(TextClassifier.TYPE_URL) > 0f
    }

    private const val TEXT_MIME_TYPES = "text/*"
}
